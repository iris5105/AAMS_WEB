package com.kfp.aams.common.service;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * 리포트 엔진(JasperReports, OpenHTMLtoPDF) 공통 한글 TTF 폰트 탐색 유틸리티.
 * - 클래스패스(fonts/) -> Windows 시스템 폰트(맑은 고딕) -> Linux 시스템 폰트(나눔고딕/Noto) 순으로 탐색합니다.
 */
@Slf4j
@Component
public class KoreanReportFontResolver {

    private static final List<String> CLASSPATH_REGULAR = List.of(
            "fonts/malgun.ttf",
            "fonts/NanumGothic.ttf",
            "fonts/NotoSansKR-Regular.ttf"
    );

    private static final List<String> CLASSPATH_BOLD = List.of(
            "fonts/malgunbd.ttf",
            "fonts/NanumGothicBold.ttf",
            "fonts/NotoSansKR-Bold.ttf"
    );

    private static final List<String> SYSTEM_REGULAR = List.of(
            "C:/Windows/Fonts/malgun.ttf",
            "C:/Windows/Fonts/gulim.ttc",
            "/usr/share/fonts/truetype/nanum/NanumGothic.ttf",
            "/usr/share/fonts/nanum/NanumGothic.ttf",
            "/usr/share/fonts/truetype/noto/NotoSansCJK-Regular.ttc",
            "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc"
    );

    private static final List<String> SYSTEM_BOLD = List.of(
            "C:/Windows/Fonts/malgunbd.ttf",
            "/usr/share/fonts/truetype/nanum/NanumGothicBold.ttf",
            "/usr/share/fonts/nanum/NanumGothicBold.ttf"
    );

    private volatile File cachedRegularFont;
    private volatile File cachedBoldFont;

    public File resolveRegularFont() {
        if (cachedRegularFont != null && cachedRegularFont.isFile()) {
            return cachedRegularFont;
        }
        File found = resolveFromClasspath(CLASSPATH_REGULAR, "aams-report-regular");
        if (found == null) {
            found = resolveFromSystem(SYSTEM_REGULAR);
        }
        if (found != null) {
            cachedRegularFont = found;
            log.info("[REPORT-FONT] 한글 기본 폰트 로드: {}", found.getAbsolutePath());
        } else {
            log.warn("[REPORT-FONT] 한글 기본 TTF 폰트를 찾지 못했습니다. PDF 한글이 깨질 수 있습니다.");
        }
        return found;
    }

    public File resolveBoldFont() {
        if (cachedBoldFont != null && cachedBoldFont.isFile()) {
            return cachedBoldFont;
        }
        File found = resolveFromClasspath(CLASSPATH_BOLD, "aams-report-bold");
        if (found == null) {
            found = resolveFromSystem(SYSTEM_BOLD);
        }
        if (found == null) {
            found = resolveRegularFont();
        }
        if (found != null) {
            cachedBoldFont = found;
        }
        return found;
    }

    private File resolveFromClasspath(List<String> candidates, String tempPrefix) {
        for (String cp : candidates) {
            ClassPathResource resource = new ClassPathResource(cp);
            if (resource.exists()) {
                try (InputStream in = resource.getInputStream()) {
                    String ext = cp.endsWith(".ttc") ? ".ttc" : ".ttf";
                    Path tmp = Files.createTempFile(tempPrefix, ext);
                    Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
                    File file = tmp.toFile();
                    file.deleteOnExit();
                    return file;
                } catch (IOException e) {
                    log.warn("[REPORT-FONT] 클래스패스 폰트 복사 실패 ({}): {}", cp, e.getMessage());
                }
            }
        }
        return null;
    }

    private File resolveFromSystem(List<String> paths) {
        for (String p : paths) {
            File f = new File(p);
            if (f.isFile() && f.canRead()) {
                return f;
            }
        }
        return null;
    }
}
