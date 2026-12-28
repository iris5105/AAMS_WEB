package com.kfp.aams.common.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kfp.aams.security.UserPrincipal;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.*;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Crownix Report (MRD) 기반 자체 파일 변환 및 내보내기 공통 서비스
 * - 가변 Key-Value(Map 또는 JSON) 파라미터를 받아 RD 규격 파라미터(/rv key[val] ...)로 동적 변환
 * - 클래스패스 내장 리소스(classpath:/rd/*.mrd) 기반으로 동작
 * - lib 폴더의 독립형 URLClassLoader를 통해 어떤 런타임 환경에서도 안정적으로 구동
 * - 지원 포맷: PDF, Excel(XLSX), MS Word(DOC), PowerPoint(PPTX), 한글(HWP)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RdReportService {

    private final ObjectMapper objectMapper;
    private final org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;
    private static final Map<String, Path> TEMPLATE_CACHE = new ConcurrentHashMap<>();
    private static volatile URLClassLoader rdClassLoader = null;

    public static class ExportResult {
        private final byte[] data;
        private final String filename;
        private final String contentType;

        public ExportResult(byte[] data, String filename, String contentType) {
            this.data = data;
            this.filename = filename;
            this.contentType = contentType;
        }

        public byte[] getData() {
            return data;
        }

        public String getFilename() {
            return filename;
        }

        public String getContentType() {
            return contentType;
        }

        public static ExportResultBuilder builder() {
            return new ExportResultBuilder();
        }

        public static class ExportResultBuilder {
            private byte[] data;
            private String filename;
            private String contentType;

            public ExportResultBuilder data(byte[] data) {
                this.data = data;
                return this;
            }

            public ExportResultBuilder filename(String filename) {
                this.filename = filename;
                return this;
            }

            public ExportResultBuilder contentType(String contentType) {
                this.contentType = contentType;
                return this;
            }

            public ExportResult build() {
                return new ExportResult(data, filename, contentType);
            }
        }
    }

    /**
     * 회사그룹 코드 단일값 정제 (콤마 구분 중복 전달 방어: "2402,2402" -> "2402")
     */
    public String cleanCorpGr(String corp) {
        if (corp == null || corp.isBlank()) return "";
        corp = corp.trim();
        if (corp.contains(",")) {
            corp = corp.split(",")[0].trim();
        }
        return corp;
    }

    /**
     * corpGr 파라미터가 없거나 비어있는 경우 현재 요청의 쿠키(savedCorpGr, corpGr) 및 SecurityContext에서 추출
     */
    public String resolveCorpGr(String corpGr) {
        if (corpGr != null && !corpGr.isBlank()) {
            return cleanCorpGr(corpGr);
        }

        // 1. 현재 HTTP 요청의 쿠키에서 조회
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest request = attrs.getRequest();
                if (request != null && request.getCookies() != null) {
                    for (Cookie c : request.getCookies()) {
                        if ("savedCorpGr".equals(c.getName()) && c.getValue() != null && !c.getValue().isBlank()) {
                            String val = URLDecoder.decode(c.getValue(), StandardCharsets.UTF_8).trim();
                            val = cleanCorpGr(val);
                            if (!val.isBlank()) return val;
                        }
                    }
                    for (Cookie c : request.getCookies()) {
                        if ("corpGr".equals(c.getName()) && c.getValue() != null && !c.getValue().isBlank()) {
                            String val = URLDecoder.decode(c.getValue(), StandardCharsets.UTF_8).trim();
                            val = cleanCorpGr(val);
                            if (!val.isBlank()) return val;
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.debug("쿠키에서 corpGr 추출 중 예외: {}", e.getMessage());
        }

        // 2. Spring SecurityContextHolder의 UserPrincipal에서 조회
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof UserPrincipal p) {
                if (p.getCorpGr() != null && !p.getCorpGr().isBlank()) {
                    return cleanCorpGr(p.getCorpGr());
                }
            }
        } catch (Exception e) {
            log.debug("SecurityContext에서 corpGr 추출 중 예외: {}", e.getMessage());
        }

        return "";
    }

    /**
     * 현재 로그인 사용자 ID 추출 (SecurityContextHolder -> Cookie 순서)
     */
    public String resolveUserId() {
        // 1. Spring SecurityContextHolder의 UserPrincipal에서 조회
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof UserPrincipal p) {
                if (p.getUserId() != null && !p.getUserId().isBlank()) {
                    return p.getUserId().trim();
                }
            }
        } catch (Exception e) {
            log.debug("SecurityContext에서 userId 추출 중 예외: {}", e.getMessage());
        }

        // 2. 현재 HTTP 요청의 쿠키에서 조회
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest request = attrs.getRequest();
                if (request != null && request.getCookies() != null) {
                    for (Cookie c : request.getCookies()) {
                        if ("userId".equalsIgnoreCase(c.getName()) && c.getValue() != null && !c.getValue().isBlank()) {
                            return URLDecoder.decode(c.getValue(), StandardCharsets.UTF_8).trim();
                        }
                    }
                }
            }
        } catch (Exception ignored) {}

        return "";
    }

    /**
     * 오라클 f_systimestamp 함수 호출하여 현재 시스템 타임스탬프 문자열 조회
     * (파워빌더 u_rd.sru 표준: SELECT f_systimestamp INTO :is_rt_key FROM DUAL)
     */
    public String getSystimestamp() {
        if (jdbcTemplate != null) {
            try {
                String ts = jdbcTemplate.queryForObject("SELECT f_systimestamp FROM DUAL", String.class);
                if (ts != null && !ts.isBlank()) {
                    return ts.trim();
                }
            } catch (Exception e) {
                log.warn("SELECT f_systimestamp FROM DUAL 실행 실패, fallback 시도: {}", e.getMessage());
                try {
                    String ts = jdbcTemplate.queryForObject("SELECT TO_CHAR(SYSTIMESTAMP, 'hh24:mi:ss.ff6') FROM DUAL", String.class);
                    if (ts != null && !ts.isBlank()) {
                        return ts.trim();
                    }
                } catch (Exception ex) {
                    log.warn("TO_CHAR(SYSTIMESTAMP) 실행 실패: {}", ex.getMessage());
                }
            }
        }
        // 최종 fallback: Java 로컬 타임스탬프 (HH:mm:ss.SSSSSS)
        return java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss.SSSSSS"));
    }

    static {
        // 리눅스/컨테이너 및 무두(Headless) 서버 환경에서 X11 디스플레이 연결 시도 차단
        System.setProperty("java.awt.headless", "true");
        System.setProperty("file.encoding", "UTF-8");
    }

    /**
     * lib 폴더의 JAR들을 독립적으로 로드하는 격리된 URLClassLoader 반환
     */
    private static synchronized URLClassLoader getRdClassLoader() {
        if (rdClassLoader != null) {
            return rdClassLoader;
        }

        try {
            // 다양한 배포 환경을 고려한 lib 디렉터리 후보 탐색
            Path[] candidatePaths = new Path[] {
                Paths.get(System.getProperty("user.dir", "."), "lib"),
                Paths.get("lib"),
                Paths.get("/app/lib"),
                Paths.get("d:/work/java_aams_html_ver/lib")
            };

            File[] jarFiles = null;
            for (Path candidate : candidatePaths) {
                if (Files.exists(candidate) && Files.isDirectory(candidate)) {
                    File[] files = candidate.toFile().listFiles((dir, name) -> name.toLowerCase().endsWith(".jar"));
                    if (files != null && files.length > 0) {
                        jarFiles = files;
                        log.info("Crownix RD lib 디렉터리 발견: {} (JAR 개수: {})", candidate.toAbsolutePath(), files.length);
                        break;
                    }
                }
            }

            if (jarFiles == null || jarFiles.length == 0) {
                log.warn("어떠한 후보 경로에서도 RD lib 폴더의 JAR 파일을 찾을 수 없습니다. (애플리케이션 클래스로더 위임 생성)");
                // Spring Boot의 LaunchedClassLoader 캐스팅 에러 방지를 위해 빈 URL 배열의 독립 URLClassLoader 생성
                rdClassLoader = new URLClassLoader(new URL[0], RdReportService.class.getClassLoader());
                return rdClassLoader;
            }

            URL[] urls = new URL[jarFiles.length];
            for (int i = 0; i < jarFiles.length; i++) {
                urls[i] = jarFiles[i].toURI().toURL();
            }

            rdClassLoader = new URLClassLoader(urls, RdReportService.class.getClassLoader());
            log.info("Crownix RD 전용 독립 ClassLoader 생성 완료 (JAR 개수: {})", urls.length);

            // 리눅스 및 무두(Headless) 환경에서 맑은 고딕 등 한글 폰트 강제 주입
            initCustomFonts(rdClassLoader);

            return rdClassLoader;
        } catch (Exception e) {
            log.error("RD ClassLoader 생성 실패: {}", e.getMessage(), e);
            throw new RuntimeException("RD ClassLoader 생성 실패", e);
        }
    }

    private static volatile boolean fontsInitialized = false;

    /**
     * 리눅스 및 무두(Headless) 서버 환경에서 Crownix RD 엔진, iText, JVM AWT에 맑은 고딕 등 한글 폰트를 강제 등록
     */
    private static synchronized void initCustomFonts(ClassLoader classLoader) {
        if (fontsInitialized) {
            return;
        }
        fontsInitialized = true;

        List<String> fontDirs = List.of(
            "/usr/share/fonts",
            "/usr/share/fonts/windows",
            "/usr/share/fonts/google-noto-cjk",
            "/home/aams/aams_web/fonts",
            "/home/aams/.fonts",
            Paths.get(System.getProperty("user.dir", "."), "fonts").toAbsolutePath().toString(),
            "C:/Windows/Fonts"
        );

        // 1. sun.java2d.fontpath 시스템 프로퍼티 설정
        String existingFontPath = System.getProperty("sun.java2d.fontpath", "");
        StringBuilder fontPathSb = new StringBuilder(existingFontPath);
        for (String d : fontDirs) {
            try {
                if (Files.isDirectory(Paths.get(d))) {
                    if (!fontPathSb.isEmpty()) fontPathSb.append(File.pathSeparator);
                    fontPathSb.append(d);
                }
            } catch (Exception ignored) {}
        }
        if (!fontPathSb.isEmpty()) {
            System.setProperty("sun.java2d.fontpath", fontPathSb.toString());
        }

        // 2. Crownix RD FontGenerator.registerDirectory 호출 (핵심: Crownix 내부 폰트 매퍼에 디렉터리 바인딩)
        try {
            Class<?> fontGenClass = classLoader.loadClass("m2soft.javard.gui.FontGenerator");
            Method regDirMethod = fontGenClass.getMethod("registerDirectory", String.class, String.class);
            for (String d : fontDirs) {
                try {
                    Path p = Paths.get(d);
                    if (Files.isDirectory(p)) {
                        regDirMethod.invoke(null, p.toAbsolutePath().toString(), "UTF-8");
                    }
                } catch (Exception ignored) {
                }
            }
        } catch (Exception ignored) {
        }

        // 3. iText FontFactory.registerDirectory 호출 (iText 기반 PDF 생성기 호환)
        try {
            Class<?> fontFactoryClass = classLoader.loadClass("com.lowagie.text.FontFactory");
            Method regDirMethod = fontFactoryClass.getMethod("registerDirectory", String.class);
            for (String d : fontDirs) {
                try {
                    Path p = Paths.get(d);
                    if (Files.isDirectory(p)) {
                        regDirMethod.invoke(null, p.toAbsolutePath().toString());
                    }
                } catch (Exception ignored) {
                }
            }
        } catch (Exception ignored) {
        }

        // 4. JVM AWT GraphicsEnvironment 폰트 직접 등록
        try {
            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            int fontCount = 0;
            for (String d : fontDirs) {
                try {
                    Path p = Paths.get(d);
                    if (Files.isDirectory(p)) {
                        try (var stream = Files.walk(p, 1)) {
                            var list = stream.filter(Files::isRegularFile)
                                  .filter(f -> {
                                      String fn = f.getFileName().toString().toLowerCase();
                                      return fn.endsWith(".ttf") || fn.endsWith(".ttc") || fn.endsWith(".otf");
                                  })
                                  .toList();
                            for (Path f : list) {
                                try {
                                    Font font = Font.createFont(Font.TRUETYPE_FONT, f.toFile());
                                    ge.registerFont(font);
                                    fontCount++;
                                } catch (Exception ignored) {}
                            }
                        }
                    }
                } catch (Exception ignored) {
                }
            }
            if (fontCount > 0) {
                log.info("리포트 엔진 폰트 등록 완료 (총 {}개)", fontCount);
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * 클래스패스(rd/) 및 소스 디렉터리(src/main/resources/rd)의 MRD 템플릿 파일을
     * 대소문자 무관(case-insensitive)하게 탐색하여 안전하게 파일 경로 반환
     */
    public synchronized Path getTemplatePath(String mrdFileName) throws IOException {
        if (mrdFileName == null || mrdFileName.isBlank()) {
            throw new IllegalArgumentException("MRD 템플릿 파일명이 유효하지 않습니다.");
        }
        String cleanName = mrdFileName.trim();

        Path cached = TEMPLATE_CACHE.get(cleanName);
        if (cached != null && Files.exists(cached) && Files.size(cached) > 0) {
            return cached;
        }

        Path tempDir = Path.of(System.getProperty("java.io.tmpdir"), "aams_rd_templates");
        if (!Files.exists(tempDir)) {
            Files.createDirectories(tempDir);
        }
        Path target = tempDir.resolve(cleanName);

        // 1. 클래스패스 리소스 탐색 (원형 -> 소문자 -> 대문자 순)
        ClassPathResource resource = new ClassPathResource("rd/" + cleanName);
        if (!resource.exists()) {
            resource = new ClassPathResource("rd/" + cleanName.toLowerCase());
        }
        if (!resource.exists()) {
            resource = new ClassPathResource("rd/" + cleanName.toUpperCase());
        }

        if (resource.exists()) {
            try (InputStream in = resource.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
                TEMPLATE_CACHE.put(cleanName, target);
                log.info("RD 템플릿 클래스패스 로드 완료: {} -> {}", cleanName, target.toAbsolutePath());
                return target;
            }
        }

        // 2. JAR 패키징 배포 환경(리눅스 등) 대비: 클래스패스 상의 모든 rd/* 리소스를 대소문자 무관(case-insensitive) 탐색
        try {
            org.springframework.core.io.support.PathMatchingResourcePatternResolver resolver = new org.springframework.core.io.support.PathMatchingResourcePatternResolver();
            org.springframework.core.io.Resource[] resources = resolver.getResources("classpath*:rd/*");
            for (org.springframework.core.io.Resource r : resources) {
                if (r.isReadable() && r.getFilename() != null && r.getFilename().equalsIgnoreCase(cleanName)) {
                    try (InputStream in = r.getInputStream()) {
                        Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
                        TEMPLATE_CACHE.put(cleanName, target);
                        log.info("RD 템플릿 클래스패스 대소문자 무시 패턴 매칭 완료: {} (실제: {}) -> {}", cleanName, r.getFilename(), target.toAbsolutePath());
                        return target;
                    }
                }
            }
        } catch (Exception ignored) {}

        // 3. src/main/resources/rd 및 target/classes/rd 디렉터리 직접 탐색 (로컬 소스 환경 지원)
        Path[] candidateDirs = new Path[] {
            Paths.get("src", "main", "resources", "rd"),
            Paths.get(System.getProperty("user.dir", "."), "src", "main", "resources", "rd"),
            Paths.get("target", "classes", "rd"),
            Paths.get(System.getProperty("user.dir", "."), "target", "classes", "rd")
        };

        for (Path dir : candidateDirs) {
            if (dir != null && Files.exists(dir) && Files.isDirectory(dir)) {
                // 2-1. 직접 매칭 또는 소문자 파일 매칭
                Path exact = dir.resolve(cleanName);
                if (Files.exists(exact) && Files.isRegularFile(exact)) {
                    Files.copy(exact, target, StandardCopyOption.REPLACE_EXISTING);
                    TEMPLATE_CACHE.put(cleanName, target);
                    log.info("RD 템플릿 소스 폴더 로드 완료: {} -> {}", cleanName, target.toAbsolutePath());
                    return target;
                }
                Path lower = dir.resolve(cleanName.toLowerCase());
                if (Files.exists(lower) && Files.isRegularFile(lower)) {
                    Files.copy(lower, target, StandardCopyOption.REPLACE_EXISTING);
                    TEMPLATE_CACHE.put(cleanName, target);
                    log.info("RD 템플릿 소스 폴더 로드 완료 (소문자 매칭): {} -> {}", cleanName, target.toAbsolutePath());
                    return target;
                }

                // 2-2. 디렉터리 내 파일 전체 대소문자 무시(case-insensitive) 매칭
                try (var stream = Files.list(dir)) {
                    for (Path file : stream.toList()) {
                        if (Files.isRegularFile(file) && file.getFileName().toString().equalsIgnoreCase(cleanName)) {
                            Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
                            TEMPLATE_CACHE.put(cleanName, target);
                            log.info("RD 템플릿 대소문자 무시 매칭 완료: {} -> {}", cleanName, target.toAbsolutePath());
                            return target;
                        }
                    }
                } catch (Exception ignored) {}
            }
        }

        throw new FileNotFoundException("리포트 템플릿 파일을 찾을 수 없습니다: " + cleanName + " (참조 경로: src/main/resources/rd, classpath:rd/)");
    }

    // =========================================================================
    // 1. 가변 Key-Value 파라미터 기반 범용 RD 리포트 생성 코어 (Universal Engine)
    // =========================================================================

    /**
     * Map 또는 JSON 기반 Key-Value 데이터를 RD 파라미터 문자열(/rv key[val] ...)로 동적 변환
     */
    String buildReportParam(String mrd, String corpGr, Map<String, Object> params) {
        if (!"rd_ibs20e.mrd".equalsIgnoreCase(mrd) && !"rd_ibs21c.mrd".equalsIgnoreCase(mrd)
                && !"rd_ibs21e.mrd".equalsIgnoreCase(mrd) && !"rd_ibs21h.mrd".equalsIgnoreCase(mrd)
                && !"rd_ibs21k.mrd".equalsIgnoreCase(mrd) && !"rd_ibs21n.mrd".equalsIgnoreCase(mrd)
                && !(("rd_ibs22a1.mrd".equalsIgnoreCase(mrd) || "rd_ibs22a2.mrd".equalsIgnoreCase(mrd)
                       || "rd_ibs22a3.mrd".equalsIgnoreCase(mrd))
                     && params!=null && params.containsKey("onePage")))
            return buildRdParam(corpGr, params);
        Map<String, Object> variables = params == null ? new LinkedHashMap<>() : new LinkedHashMap<>(params);
        // u_rd.uf_fileopen의 OnePage 옵션은 /rv 변수와 분리한다.
        boolean onePage = !"N".equals(variables.remove("onePage"));
        return (onePage ? "/ronepgrpt /rremakerpt " : "") + buildRdParam(corpGr, variables);
    }

    public String buildRdParam(String corpGr, Map<String, Object> params) {
        corpGr = resolveCorpGr(corpGr);
        StringBuilder sb = new StringBuilder();

        // 파워빌더 u_rd.sru 표준: Crownix Data Server(rdagent.jsp) 데이터소스 연결 파라미터
        corpGr = cleanCorpGr(corpGr);
        sb.append("/rcontype [Data Server] /rf [http://app.aams.kr:8080/DataServer/rdagent.jsp] /rsn [KFP] /rv ");

        boolean hasCorpGr = false;
        boolean hasRtKey = false;
        boolean hasZoom = false;
        boolean hasMessageBoxShow = false;

        if (params != null) {
            for (Map.Entry<String, Object> entry : params.entrySet()) {
                String key = entry.getKey();
                Object valObj = entry.getValue();
                if (key == null || key.isBlank() || valObj == null) continue;

                String k = key.trim();
                String v = String.valueOf(valObj).trim();

                // 예약어 및 시스템 제어 옵션 처리
                if ("corp_gr".equalsIgnoreCase(k) || "corpgr".equalsIgnoreCase(k)) {
                    hasCorpGr = true;
                    String targetCorp = (!corpGr.isBlank()) ? corpGr : cleanCorpGr(v);
                    sb.append("corp_gr[").append(targetCorp).append("] ");
                    continue;
                }
                if ("rt_key".equalsIgnoreCase(k)) {
                    hasRtKey = true;
                    sb.append("rt_key[").append(v).append("] ");
                    continue;
                }
                if ("/rzoom".equalsIgnoreCase(k) || "rzoom".equalsIgnoreCase(k)) {
                    hasZoom = true;
                    sb.append("/rzoom [").append(v).append("] ");
                    continue;
                }
                if ("/rmessageboxshow".equalsIgnoreCase(k) || "rmessageboxshow".equalsIgnoreCase(k)) {
                    hasMessageBoxShow = true;
                    sb.append("/rmessageboxshow [").append(v).append("] ");
                    continue;
                }

                // 일반 RD 파라미터
                sb.append(k).append("[").append(v).append("] ");
            }
        }

        if (!hasCorpGr && !corpGr.isBlank()) {
            sb.append("corp_gr[").append(corpGr).append("] ");
        }

        // 파워빌더 u_rd.sru 표준: rt_key[CORP_GR + user_id + f_systimestamp]
        if (!hasRtKey) {
            String targetCorp = cleanCorpGr(corpGr);
            String userId = resolveUserId();
            String timestamp = getSystimestamp();
            sb.append("rt_key[").append(targetCorp).append(userId).append(timestamp).append("] ");
        }

        if (!hasZoom) {
            sb.append("/rzoom [120] ");
        }
        if (!hasMessageBoxShow) {
            sb.append("/rmessageboxshow [0]");
        }

        return sb.toString().trim();
    }

    /**
     * 가변 파라미터(Map) 기반 범용 RD 리포트 생성
     * @param corpGr 회사 그룹 코드 (null이면 자동 해석)
     * @param mrdName 대상 MRD 파일명 (예: "rd_ja010q.mrd")
     * @param params 가변 Key-Value 파라미터 맵
     * @param format 변환 포맷 (pdf, excel/xlsx, word/doc, ppt/pptx, hwp)
     * @param downloadFilename 저장/다운로드 파일명
     */
    public ExportResult generateReport(String corpGr, String mrdName, Map<String, Object> params,
                                       String format, String downloadFilename) throws Exception {
        if (mrdName == null || mrdName.isBlank()) {
            throw new IllegalArgumentException("MRD 파일명이 지정되지 않았습니다.");
        }
        corpGr = resolveCorpGr(corpGr);
        String targetMrd = mrdName.trim();

        // rd_ja010j.mrd 요청 시 fund_cd 및 corp_gr에 따라 실제 존재하는 MRD 파일로 매핑
        if ("rd_ja010j.mrd".equalsIgnoreCase(targetMrd)) {
            String fundCd = "0";
            if (params != null) {
                if (params.containsKey("fund_cd")) fundCd = String.valueOf(params.get("fund_cd"));
                else if (params.containsKey("fundCd")) fundCd = String.valueOf(params.get("fundCd"));
            }
            if ("0".equals(fundCd)) {
                targetMrd = "rd_ja010j_0.mrd";
            } else if ("1".equals(fundCd)) {
                targetMrd = "2202".equals(corpGr) ? "rd_ja010j_2202.mrd" : "rd_ja010j_1.mrd";
            } else if ("2".equals(fundCd)) {
                targetMrd = "rd_ja010j_2.mrd";
            } else {
                targetMrd = "rd_ja010j_6.mrd";
            }
        }

        Path mrdPath = getTemplatePath(targetMrd);
        String paramStr = buildReportParam(targetMrd, corpGr, params);

        log.info("RD 범용 리포트 생성 - MRD: {} (요청: {}), Param: {}, Format: {}", targetMrd, mrdName, paramStr, format);
        return executeRdEngine(mrdPath, paramStr, format, downloadFilename);
    }

    /**
     * 가변 파라미터(JSON 문자열) 기반 범용 RD 리포트 생성
     */
    @SuppressWarnings("unchecked")
    public ExportResult generateReportFromJson(String corpGr, String mrdName, String jsonParams,
                                               String format, String downloadFilename) throws Exception {
        Map<String, Object> params = new LinkedHashMap<>();
        if (jsonParams != null && !jsonParams.isBlank()) {
            params = objectMapper.readValue(jsonParams, LinkedHashMap.class);
        }
        return generateReport(corpGr, mrdName, params, format, downloadFilename);
    }

    /**
     * Crownix RD 엔진 구동 및 멀티 포맷 파일 변환 공통 실행 메소드
     */
    private ExportResult executeRdEngine(Path mrdPath, String paramStr, String format, String downloadFilename) throws Exception {
        String normalizedFormat = (format != null) ? format.trim().toLowerCase() : "pdf";
        String ext;
        String contentType;
        String saveMethodName;

        switch (normalizedFormat) {
            case "excel":
            case "xlsx":
            case "xls":
                ext = ".xlsx";
                contentType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
                saveMethodName = "SaveAsXlsxFile";
                break;
            case "word":
            case "doc":
            case "docx":
                ext = ".doc";
                contentType = "application/msword";
                saveMethodName = "SaveAsWordFile";
                break;
            case "ppt":
            case "pptx":
                ext = ".pptx";
                contentType = "application/vnd.openxmlformats-officedocument.presentationml.presentation";
                saveMethodName = "SaveAsPptxFile";
                break;
            case "hwp":
                ext = ".hwp";
                contentType = "application/x-hwp";
                saveMethodName = "SaveAsHwpFile";
                break;
            case "html":
            case "htm":
            case "html5":
                ext = ".html";
                contentType = "text/html; charset=UTF-8";
                saveMethodName = "SaveAsHtmlFile";
                break;
            case "pdf":
            default:
                ext = ".pdf";
                contentType = "application/pdf";
                saveMethodName = "SaveAsPdfFile";
                break;
        }

        Path tempOut = Files.createTempFile("rd_export_", ext);
        ClassLoader originalClassLoader = Thread.currentThread().getContextClassLoader();
        long totalStart = System.currentTimeMillis();
        try {
            long t1 = System.currentTimeMillis();
            URLClassLoader classLoader = getRdClassLoader();
            Thread.currentThread().setContextClassLoader(classLoader);

            Class<?> ssrdClass = classLoader.loadClass("m2soft.javard.gui.ServerSideRD");
            Object ssrd = ssrdClass.getDeclaredConstructor().newInstance();

            Method getRdCtrlMethod = ssrdClass.getMethod("getRdControl");
            Object rdCtrl = getRdCtrlMethod.invoke(ssrd);

            Method applyLicMethod = rdCtrl.getClass().getMethod("ApplyLicense", String.class);
            try {
                applyLicMethod.invoke(rdCtrl, "http://app.aams.kr:8080/DataServer/rdagent.jsp");
            } catch (Exception e) {
                applyLicMethod.invoke(rdCtrl, "0.0.0.0");
            }
            long licTime = System.currentTimeMillis() - t1;

            log.info("RD 리포트 FileOpen 호출 시작 - MRD: {}, Param: {} (엔진준비: {}ms)", mrdPath.getFileName(), paramStr, licTime);
            long t2 = System.currentTimeMillis();
            Method fileOpenMethod = rdCtrl.getClass().getMethod("FileOpen", String.class, String.class);
            Object openedObj = fileOpenMethod.invoke(rdCtrl, mrdPath.toAbsolutePath().toString(), paramStr);
            long openTime = System.currentTimeMillis() - t2;

            if (!Boolean.TRUE.equals(openedObj)) {
                Method getErrMsgMethod = rdCtrl.getClass().getMethod("GetLastErrorMessage");
                String errMsg = (String) getErrMsgMethod.invoke(rdCtrl);
                log.error("RD FileOpen 실패 (MRD: {}, 소요시간: {}ms): {}", mrdPath.getFileName(), openTime, errMsg);
                throw new RuntimeException("RD FileOpen 실패 (" + mrdPath.getFileName() + "): " + errMsg);
            }
            log.info("RD FileOpen 성공 (MRD: {}, 소요시간: {}ms)", mrdPath.getFileName(), openTime);

            String outFilePath = tempOut.toAbsolutePath().toString();
            log.info("RD 파일 변환 저장 시작 - 메소드: {}, 파일: {}", saveMethodName, outFilePath);
            long t3 = System.currentTimeMillis();
            Method saveMethod = rdCtrl.getClass().getMethod(saveMethodName, String.class);
            Object savedObj = saveMethod.invoke(rdCtrl, outFilePath);
            long saveTime = System.currentTimeMillis() - t3;

            if (!Boolean.TRUE.equals(savedObj) || !Files.exists(tempOut) || Files.size(tempOut) == 0) {
                Method getErrMsgMethod = rdCtrl.getClass().getMethod("GetLastErrorMessage");
                String errMsg = (String) getErrMsgMethod.invoke(rdCtrl);
                log.error("리포트 파일 변환 저장 실패 ({}, MRD: {}, 소요시간: {}ms): {}", normalizedFormat, mrdPath.getFileName(), saveTime, errMsg);
                throw new RuntimeException("리포트 파일 변환 실패 (" + normalizedFormat + "): " + errMsg);
            }

            byte[] fileBytes = Files.readAllBytes(tempOut);

            // HTML 포맷인 경우 모바일 반응형 뷰포트 메타태그 및 중앙 정렬 스타일 주입
            if ("html".equals(normalizedFormat) || "htm".equals(normalizedFormat) || "html5".equals(normalizedFormat)) {
                fileBytes = injectMobileFriendlyHtmlStyles(fileBytes);
            }

            String finalName = (downloadFilename != null && !downloadFilename.isBlank())
                    ? (downloadFilename.endsWith(ext) ? downloadFilename : downloadFilename + ext)
                    : ("report_" + System.currentTimeMillis() + ext);

            long totalTime = System.currentTimeMillis() - totalStart;
            log.info("RD 리포트 생성 완료: {} (크기: {} bytes, 엔진준비: {}ms, FileOpen: {}ms, 변환저장: {}ms, 총소요: {}ms)",
                    finalName, fileBytes.length, licTime, openTime, saveTime, totalTime);

            return ExportResult.builder()
                    .data(fileBytes)
                    .filename(finalName)
                    .contentType(contentType)
                    .build();
        } catch (Throwable t) {
            log.error("Crownix RD 리포트 엔진 실행 중 심각한 오류 발생 (MRD: {}): {}", mrdPath.getFileName(), t.getMessage(), t);
            if (t instanceof Exception e) {
                throw e;
            }
            throw new RuntimeException("Crownix RD 엔진 치명적 오류: " + t.getMessage(), t);
        } finally {
            Thread.currentThread().setContextClassLoader(originalClassLoader);
            try {
                Files.deleteIfExists(tempOut);
            } catch (Exception ignored) {}
        }
    }

    /**
     * M2soft SaveAsHtmlFile로 생성된 HTML 문서에 모바일 친화적 뷰포트 메타태그와 반응형 A4 래퍼 스타일을 주입
     */
    private byte[] injectMobileFriendlyHtmlStyles(byte[] originalBytes) {
        try {
            String html = new String(originalBytes, StandardCharsets.UTF_8);
            String customHead = """
                <meta name="viewport" content="width=device-width, initial-scale=1.0, minimum-scale=0.25, maximum-scale=5.0, user-scalable=yes" />
                <style type="text/css">
                    html {
                        margin: 0 !important;
                        padding: 0 !important;
                        background-color: #525659 !important;
                        -webkit-text-size-adjust: 100%;
                        overflow-x: auto !important;
                        overflow-y: auto !important;
                        -webkit-overflow-scrolling: touch;
                    }
                    body {
                        margin: 0 !important;
                        padding: 12px 8px !important;
                        display: flex !important;
                        flex-direction: column !important;
                        align-items: flex-start !important; /* 모바일 좌측 잘림(음수 좌표 Data Loss) 원천 차단: 항상 x=0부터 시작 */
                        justify-content: flex-start !important;
                        box-sizing: border-box !important;
                        min-width: 100% !important;
                        width: max-content !important; /* 보고서 A4 전체 너비만큼 컨테이너 확장하여 가로 스크롤 보장 */
                        background-color: #525659 !important;
                    }
                    div[style*="position:relative"] {
                        background-color: #ffffff !important;
                        box-shadow: 0 4px 14px rgba(0,0,0,0.25) !important;
                        border-radius: 4px !important;
                        margin-bottom: 24px !important;
                        margin-left: 0 !important;
                        margin-right: auto !important;
                    }
                    @media (min-width: 876px) {
                        body {
                            align-items: center !important;
                        }
                        div[style*="position:relative"] {
                            margin-left: auto !important;
                            margin-right: auto !important;
                        }
                    }
                </style>
                <script type="text/javascript">
                    window.addEventListener('DOMContentLoaded', function() {
                        window.scrollTo(0, 0);
                    });
                </script>
                """;

            if (html.contains("<HEAD>") || html.contains("<head>")) {
                html = html.replaceFirst("(?i)<head>", "<head>\n" + customHead);
            } else if (html.contains("<BODY>") || html.contains("<body>")) {
                html = html.replaceFirst("(?i)<body>", "<head>\n" + customHead + "</head>\n<body>");
            } else {
                html = customHead + "\n" + html;
            }
            return html.getBytes(StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.warn("HTML 모바일 반응형 스타일 주입 실패, 원본 유지: {}", e.getMessage());
            return originalBytes;
        }
    }

    // =========================================================================
    // 2. 기존 화면별 개별 메소드 (하위 호환성 100% 유지 위임 메소드)
    // =========================================================================

    /**
     * 자산명세표 (w_ja010h) 리포트 파일 생성
     */
    public ExportResult generateJa010hReport(boolean isColl, String corpGr, String ymd, String bfYmd,
                                            String fundCd, String fundNm, String format) throws Exception {
        String mrdName = isColl ? "rd_ja010h_coll.mrd" : "rd_ja010h.mrd";
        String ymdDot = (ymd != null) ? ymd.replace("-", ".") : "";
        String bfYmdDot = (bfYmd != null) ? bfYmd.replace("-", ".") : "";
        String ymdClean = (ymd != null) ? ymd.replace("-", "").replace(".", "") : "";

        Map<String, Object> params = new LinkedHashMap<>();
        if (!ymdDot.isBlank()) params.put("ymd", ymdDot);
        if (!bfYmdDot.isBlank()) params.put("bf_ymd", bfYmdDot);
        if (fundCd != null && !fundCd.isBlank()) params.put("fund_cd", fundCd);

        String safeFundNm = (fundNm != null && !fundNm.isBlank()) ? fundNm.trim().replaceAll("[\\\\/:*?\"<>|]", "_") : "자산명세서";
        String downloadName = ymdClean + "_" + safeFundNm + "(" + fundCd + ")";

        return generateReport(corpGr, mrdName, params, format, downloadName);
    }

    /**
     * 자산명세표 (w_ja010h1) 리포트 파일 생성 (rd_ja010h1.mrd)
     */
    public ExportResult generateJa010h1Report(String corpGr, String ymd, String fundCd, String fundNm, String format) throws Exception {
        String ymdDot = (ymd != null) ? ymd.replace("-", ".") : "";
        String ymdClean = (ymd != null) ? ymd.replace("-", "").replace(".", "") : "";

        Map<String, Object> params = new LinkedHashMap<>();
        if (!ymdDot.isBlank()) params.put("ymd", ymdDot);
        if (fundCd != null && !fundCd.isBlank()) params.put("fund_cd", fundCd);

        String safeFundNm = (fundNm != null && !fundNm.isBlank()) ? fundNm.trim().replaceAll("[\\\\/:*?\"<>|]", "_") : "자산명세표";
        String downloadName = ymdClean + "_" + safeFundNm + "(" + fundCd + ")";

        return generateReport(corpGr, "rd_ja010h1.mrd", params, format, downloadName);
    }

    /**
     * 파워빌더 cb_1 보유자산종합엑셀생성 명세
     */
    public ExportResult generateJa010hTotalReport(String corpGr, String ymd, String sunJasan, String format) throws Exception {
        corpGr = resolveCorpGr(corpGr);
        String mrdName = "2402".equals(corpGr) ? "rd_ja010h_00_2402.mrd" : "rd_ja010h_00.mrd";
        String ymdDot = (ymd != null) ? ymd.replace("-", ".") : "";
        String ymdClean = (ymd != null) ? ymd.replace("-", "").replace(".", "") : "";

        Map<String, Object> params = new LinkedHashMap<>();
        if (!ymdDot.isBlank()) params.put("ymd", ymdDot);
        if (sunJasan != null && !sunJasan.isBlank()) params.put("sun_jasan", sunJasan);

        String downloadName = ymdClean + "_보유자산종합";
        return generateReport(corpGr, mrdName, params, format, downloadName);
    }

    /**
     * 주간 운용현황 (w_ja020k) 리포트 파일 생성
     */
    public ExportResult generateJa020kReport(String seriesGb, String ymd, String format) throws Exception {
        return generateJa020kReport(null, seriesGb, ymd, format);
    }

    public ExportResult generateJa020kReport(String corpGr, String seriesGb, String ymd, String format) throws Exception {
        String mrdName;
        if ("1110".equals(seriesGb)) {
            mrdName = "rd_ja020k1.mrd";
        } else if ("1120".equals(seriesGb)) {
            mrdName = "rd_ja020k2.mrd";
        } else {
            mrdName = "rd_ja020k3.mrd";
        }

        String ymdClean = (ymd != null) ? ymd.replace("-", "").replace(".", "") : "";
        String ymdDot = ymdClean;
        if (ymdClean.length() == 8) {
            ymdDot = ymdClean.substring(0, 4) + "." + ymdClean.substring(4, 6) + "." + ymdClean.substring(6, 8);
        }

        Map<String, Object> params = new LinkedHashMap<>();
        if (seriesGb != null && !seriesGb.isBlank()) {
            params.put("series_gb", seriesGb);
            if ("1110".equals(seriesGb)) {
                params.put("gubun", "2");
            } else if ("1120".equals(seriesGb)) {
                params.put("gubun", "1");
            }
        }
        if (!ymdDot.isBlank()) {
            params.put("ymd", ymdDot);
        }

        String reportTitle = "1110".equals(seriesGb) ? "주간운용현황(공모)" : ("1120".equals(seriesGb) ? "주간운용현황(사모)" : "주간운용현황(일임)");
        String downloadName = ymdClean + "_" + reportTitle;

        return generateReport(corpGr, mrdName, params, format, downloadName);
    }

    /**
     * 계좌(종목)별 주간 운용현황 (w_ja020k1) 리포트 파일 생성
     */
    public ExportResult generateJa020k1Report(String mrdName, String fundCd, String fundNm,
                                             String guganText, String fymd, String tymd, String format) throws Exception {
        return generateJa020k1Report(null, mrdName, fundCd, fundNm, guganText, fymd, tymd, format);
    }

    public ExportResult generateJa020k1Report(String corpGr, String mrdName, String fundCd, String fundNm,
                                             String guganText, String fymd, String tymd, String format) throws Exception {
        String fymdClean = (fymd != null) ? fymd.replace("-", "").replace(".", "") : "";
        String tymdClean = (tymd != null) ? tymd.replace("-", "").replace(".", "") : "";

        Map<String, Object> params = new LinkedHashMap<>();
        if (fundCd != null && !fundCd.isBlank()) params.put("fund_cd", fundCd);
        if (fundNm != null && !fundNm.isBlank()) params.put("fund_nm", fundNm);
        if (guganText != null && !guganText.isBlank()) params.put("gugan", guganText);
        if (!fymdClean.isBlank()) params.put("fymd", fymdClean);
        if (!tymdClean.isBlank()) params.put("tymd", tymdClean);

        String safeFundNm = (fundNm != null && !fundNm.isBlank()) ? fundNm.trim().replaceAll("[\\\\/:*?\"<>|]", "_") : "주간운용현황";
        String downloadName = tymdClean + "_" + safeFundNm + "(" + fundCd + ")";

        return generateReport(corpGr, mrdName, params, format, downloadName);
    }

    /**
     * 성과보수 상세내역 (w_ja010q) 리포트 파일 생성 (rd_ja010q.mrd)
     */
    public ExportResult generateJa010qReport(String fundCd, String fundNm, String ymd,
                                            String bf, String af, String format) throws Exception {
        return generateJa010qReport(null, fundCd, fundNm, ymd, bf, af, format);
    }

    public ExportResult generateJa010qReport(String corpGr, String fundCd, String fundNm, String ymd,
                                            String bf, String af, String format) throws Exception {
        String ymdClean = (ymd != null) ? ymd.replace("-", "").replace(".", "") : "";
        String bfDot = (bf != null) ? bf.replace("-", ".") : "";
        String afDot = (af != null) ? af.replace("-", ".") : "";

        Map<String, Object> params = new LinkedHashMap<>();
        if (fundCd != null && !fundCd.isBlank()) params.put("fund_cd", fundCd);
        if (!ymdClean.isBlank()) params.put("ymd", ymdClean);
        if (!bfDot.isBlank()) params.put("bf", bfDot);
        if (!afDot.isBlank()) params.put("af", afDot);

        String safeFundNm = (fundNm != null && !fundNm.isBlank()) ? fundNm.trim().replaceAll("[\\\\/:*?\"<>|]", "_") : "성과보수상세";
        String downloadName = ymdClean + "_" + safeFundNm + "(" + fundCd + ")";

        return generateReport(corpGr, "rd_ja010q.mrd", params, format, downloadName);
    }

    /**
     * 일별수익률현황 (w_ja010p1) 리포트 파일 생성 (rd_ja010p1.mrd)
     */
    public ExportResult generateJa010p1Report(String ymd, String format) throws Exception {
        return generateJa010p1Report(null, ymd, format);
    }

    public ExportResult generateJa010p1Report(String corpGr, String ymd, String format) throws Exception {
        String ymdDot = (ymd != null) ? ymd.replace("-", ".") : "";
        String ymdClean = (ymd != null) ? ymd.replace("-", "").replace(".", "") : "";

        Map<String, Object> params = new LinkedHashMap<>();
        if (!ymdDot.isBlank()) params.put("ymd", ymdDot);

        String downloadName = ymdClean + "_일별수익률";
        return generateReport(corpGr, "rd_ja010p1.mrd", params, format, downloadName);
    }

    /**
     * 일보 (w_ja010j) 리포트 파일 생성
     */
    public ExportResult generateJa010jReport(String corpGr, String fundCd, String title,
                                            String fymd, String tymd, String format) throws Exception {
        corpGr = resolveCorpGr(corpGr);
        String mrdName;
        if ("0".equals(fundCd)) {
            mrdName = "rd_ja010j_0.mrd";
        } else if ("1".equals(fundCd)) {
            mrdName = "2202".equals(corpGr) ? "rd_ja010j_2202.mrd" : "rd_ja010j_1.mrd";
        } else if ("2".equals(fundCd)) {
            mrdName = "rd_ja010j_2.mrd";
        } else {
            mrdName = "rd_ja010j_6.mrd";
        }

        String fymdDot = (fymd != null) ? fymd.replace("-", ".") : "";
        String tymdDot = (tymd != null) ? tymd.replace("-", ".") : "";
        String tymdClean = (tymd != null) ? tymd.replace("-", "").replace(".", "") : "";

        Map<String, Object> params = new LinkedHashMap<>();
        if (fundCd != null && !fundCd.isBlank()) params.put("fund_cd", fundCd);
        if (title != null && !title.isBlank()) params.put("title", title);
        if (!fymdDot.isBlank()) params.put("fymd", fymdDot);
        if (!tymdDot.isBlank()) params.put("tymd", tymdDot);

        String safeTitle = (title != null && !title.isBlank()) ? title.trim().replaceAll("[\\\\/:*?\"<>|]", "_") : "일보";
        String downloadName = tymdClean + "_" + safeTitle;

        return generateReport(corpGr, mrdName, params, format, downloadName);
    }

    /**
     * 주식매매(매도)내역 (w_ja010m3) 리포트 파일 생성
     */
    public ExportResult generateJa010m3Report(String corpGr, String mrdName, String fundCd, String fundNm,
                                             String gyulYmd, String format) throws Exception {
        corpGr = resolveCorpGr(corpGr);
        String targetMrd = (mrdName != null && !mrdName.isBlank()) ? mrdName : ("2402".equals(corpGr) ? "rd_ja010m3_2402.mrd" : "rd_ja010m3_2201.mrd");
        String gyulYmdClean = (gyulYmd != null) ? gyulYmd.replace("-", "").replace(".", "") : "";

        Map<String, Object> params = new LinkedHashMap<>();
        if (fundCd != null && !fundCd.isBlank()) params.put("fund_cd", fundCd);
        if (fundNm != null && !fundNm.isBlank()) params.put("fund_nm", fundNm);
        if (!gyulYmdClean.isBlank()) params.put("gyul_ymd", gyulYmdClean);

        String safeFundNm = (fundNm != null && !fundNm.isBlank()) ? fundNm.trim().replaceAll("[\\\\/:*?\"<>|]", "_") : "체결내역";
        String downloadName = gyulYmdClean + "_" + safeFundNm + "(" + fundCd + ")";

        return generateReport(corpGr, targetMrd, params, format, downloadName);
    }
}
