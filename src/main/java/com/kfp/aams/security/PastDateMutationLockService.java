package com.kfp.aams.security;

import com.kfp.aams.common.dto.ButtonAuthDto;
import com.kfp.aams.common.service.ButtonAuthService;
import com.kfp.aams.config.WebConfig;
import com.kfp.aams.menu.dto.MenuDto;
import com.kfp.aams.menu.service.MenuService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.kfp.aams.common.service.WorkDateService;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 과거 일자(오늘 이전) 데이터 변조 차단 서버 사이드 검증 서비스.
 *
 * [적용 조건]
 * 1. 요청 화면의 공통버튼 권한에 입력(insert: inputAuthYn)이 활성화되어 있는 경우
 * 2. 요청 화면 필터에 일자/기간(ymd, fYmd/fymd, tYmd/tymd 등) 조건이 존재하는 경우
 *
 * 위 두 조건을 모두 충족하고 필터 일자가 현재 일자보다 과거(date < today)이면
 * 변조(POST/PUT/PATCH/DELETE) 요청을 HTTP 403(AccessDeniedException)으로 차단합니다.
 */
@Slf4j
@Service
public class PastDateMutationLockService {

    public static final long LOCK_DAYS = 0L;

    public static final String HEADER_FILTER_YMD = "X-AAMS-Filter-Ymd";
    public static final String HEADER_FILTER_FYMD = "X-AAMS-Filter-FYmd";
    public static final String HEADER_FILTER_TYMD = "X-AAMS-Filter-TYmd";
    public static final String HEADER_FILTER_DATES = "X-AAMS-Filter-Dates";
    public static final String HEADER_PGM_NO = "X-Pgm-No";
    public static final String HEADER_PGM_ID = "X-Pgm-Id";

    private static final Pattern API_SCREEN_ID_PATTERN = Pattern.compile(
            "^/api/[^/]+/([^/]+)/", Pattern.CASE_INSENSITIVE);

    private static final Set<String> EXEMPT_PGM_IDS = Set.of(
            "W_HISTORY",
            "FW_W_NOTICE"
    );

    private static final List<String> EXEMPT_URI_PREFIXES = List.of(
            "/api/systemmanagement/w-history/",
            "/api/systemmanagement/fw-notice/"
    );

    private final ButtonAuthService buttonAuthService;
    private final MenuService menuService;
    private final Clock clock;
    private final WorkDateService workDates;

    @Autowired
    public PastDateMutationLockService(ButtonAuthService buttonAuthService, MenuService menuService, WorkDateService workDates) {
        this(buttonAuthService, menuService, Clock.systemDefaultZone(), workDates);
    }

    PastDateMutationLockService(ButtonAuthService buttonAuthService, MenuService menuService, Clock clock) {
        this(buttonAuthService, menuService, clock, null);
    }

    PastDateMutationLockService(ButtonAuthService buttonAuthService, MenuService menuService,
                                Clock clock, WorkDateService workDates) {
        this.workDates = workDates;
        this.buttonAuthService = buttonAuthService;
        this.menuService = menuService;
        this.clock = clock == null ? Clock.systemDefaultZone() : clock;
    }

    public void assertMutationAllowed(UserPrincipal principal, HttpServletRequest request) {
        if (principal == null || principal.getUserId() == null || principal.getUserId().isBlank() || request == null) {
            return;
        }
        if (isExemptRequest(request)) {
            return;
        }

        // 조건 2: 필터 일자(ymd, fYmd, tYmd 등) 존재 여부 확인
        List<LocalDate> filterDates = extractFilterDates(request);
        if (filterDates.isEmpty()) {
            return;
        }

        // 조건 1: 요청 프로그램의 공통버튼 권한에 insert(inputAuthYn) 활성화 여부 확인
        String pgmNo = resolvePgmNo(request);
        if (pgmNo == null || pgmNo.isBlank()) {
            return;
        }

        ButtonAuthDto buttonAuth = buttonAuthService.getButtonAuth(
                principal.getUserId(),
                principal.getCorpGr(),
                principal.getAdminYn(),
                principal.getUserNm(),
                pgmNo
        );
        if (buttonAuth == null || !buttonAuth.isCommBtnAuthYn() || !buttonAuth.isInputAuthYn()) {
            return;
        }

        String workDate = workDates == null ? null : workDates.getWorkDate(principal.getCorpGr());
        LocalDate cutoffDate = (workDate == null || workDate.isBlank()
                ? LocalDate.now(clock) : LocalDate.parse(workDate)).minusDays(LOCK_DAYS);
        for (LocalDate filterDate : filterDates) {
            if (filterDate.isBefore(cutoffDate)) {
                log.warn("Blocked mutation request for past filter date. userId={}, pgmNo={}, uri={}, filterDate={}, cutoffDate={}",
                        principal.getUserId(), pgmNo, request.getRequestURI(), filterDate, cutoffDate);
                throw new AccessDeniedException(
                        "과거 일자(" + filterDate + ") 데이터는 입력/수정/삭제할 수 없습니다.");
            }
        }
    }

    List<LocalDate> extractFilterDates(HttpServletRequest request) {
        Map<String, LocalDate> collected = new LinkedHashMap<>();

        addParsedDate(collected, "ymd", request.getHeader(HEADER_FILTER_YMD));
        addParsedDate(collected, "fYmd", request.getHeader(HEADER_FILTER_FYMD));
        addParsedDate(collected, "tYmd", request.getHeader(HEADER_FILTER_TYMD));

        String combinedHeader = request.getHeader(HEADER_FILTER_DATES);
        if (combinedHeader != null && !combinedHeader.isBlank()) {
            String[] tokens = combinedHeader.split(",");
            for (int i = 0; i < tokens.length; i++) {
                String token = tokens[i].trim();
                if (token.isEmpty()) {
                    continue;
                }
                int eqIdx = token.indexOf('=');
                if (eqIdx > 0 && eqIdx < token.length() - 1) {
                    String key = token.substring(0, eqIdx).trim();
                    String val = token.substring(eqIdx + 1).trim();
                    addParsedDate(collected, key, val);
                } else {
                    addParsedDate(collected, "date" + i, token);
                }
            }
        }

        // 헤더가 없는 직접 API 호출의 경우 쿼리/폼 파라미터의 ymd/fymd/tymd 값도 점검
        if (collected.isEmpty()) {
            Map<String, String[]> paramMap = request.getParameterMap();
            if (paramMap != null) {
                for (Map.Entry<String, String[]> entry : paramMap.entrySet()) {
                    String key = entry.getKey();
                    if (key == null || !key.toLowerCase(Locale.ROOT).contains("ymd")) {
                        continue;
                    }
                    String[] values = entry.getValue();
                    if (values != null) {
                        for (String value : values) {
                            addParsedDate(collected, key, value);
                        }
                    }
                }
            }
        }

        return new ArrayList<>(collected.values());
    }

    private void addParsedDate(Map<String, LocalDate> target, String key, String raw) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        try {
            LocalDate parsed = WebConfig.parseLocalDate(raw);
            if (parsed != null) {
                target.putIfAbsent(key + ":" + parsed, parsed);
            }
        } catch (Exception ignored) {
            // yyyy-MM 또는 비일자 문자열은 무시
        }
    }

    private String resolvePgmNo(HttpServletRequest request) {
        String headerPgmNo = request.getHeader(HEADER_PGM_NO);
        if (headerPgmNo != null && !headerPgmNo.isBlank()) {
            return headerPgmNo.trim();
        }

        String headerPgmId = request.getHeader(HEADER_PGM_ID);
        if (headerPgmId != null && !headerPgmId.isBlank()) {
            MenuDto menu = menuService.getMenuByPgmId(headerPgmId.trim().toUpperCase(Locale.ROOT));
            if (menu != null && menu.getPgmNo() != null && !menu.getPgmNo().isBlank()) {
                return menu.getPgmNo().trim();
            }
        }

        String uri = request.getRequestURI();
        if (uri == null) {
            return null;
        }
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)) {
            uri = uri.substring(contextPath.length());
        }
        Matcher matcher = API_SCREEN_ID_PATTERN.matcher(uri);
        if (!matcher.find()) {
            return null;
        }

        String screenToken = matcher.group(1).replace("-", "_").toUpperCase(Locale.ROOT);
        String candidate = screenToken.startsWith("W_") || screenToken.startsWith("FW_W_")
                ? screenToken
                : ("W_" + screenToken);
        MenuDto menu = menuService.getMenuByPgmId(candidate);
        if (menu != null && menu.getPgmNo() != null && !menu.getPgmNo().isBlank()) {
            return menu.getPgmNo().trim();
        }
        return null;
    }

    private boolean isExemptRequest(HttpServletRequest request) {
        String headerPgmId = request.getHeader(HEADER_PGM_ID);
        if (headerPgmId != null && EXEMPT_PGM_IDS.contains(headerPgmId.trim().toUpperCase(Locale.ROOT))) {
            return true;
        }

        String uri = request.getRequestURI();
        if (uri != null) {
            String contextPath = request.getContextPath();
            if (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)) {
                uri = uri.substring(contextPath.length());
            }
            String lowerUri = uri.toLowerCase(Locale.ROOT);
            // These handlers validate the actual business date against F_TRADE_YMD, not today's date.
            if (InputDateScreens.appliesToApi(lowerUri)) return true;
            for (String prefix : EXEMPT_URI_PREFIXES) {
                if (lowerUri.startsWith(prefix)) {
                    return true;
                }
            }
        }
        return false;
    }
}
