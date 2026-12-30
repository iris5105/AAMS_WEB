package com.kfp.aams.common.jasper;

import com.kfp.aams.common.controller.RdReportController;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.CompanyGroupAuthorizationService;
import com.kfp.aams.security.UserPrincipal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * 공통 JasperReports 미리보기/내보내기 API 컨트롤러.
 * 각 화면에서는 reportKey(구분자)와 필요 파라미터만 전달하여 원하는 JasperReports를 조회·다운로드한다.
 *
 * - GET/POST /api/common/jasper/preview?reportKey={key}&...
 * - GET/POST /api/common/jasper/export?reportKey={key}&format={pdf|excel|word|ppt}&...
 */
@Slf4j
@RestController
@RequestMapping("/api/common/jasper")
@RequiredArgsConstructor
public class CommonJasperReportController {

    private static final Set<String> RESERVED_KEYS = Set.of(
            "reportkey", "corpgr", "corp_gr", "format", "t", "_");

    private final CommonJasperReportService commonJasperReportService;
    private final MenuService menuService;
    private final CompanyGroupAuthorizationService companyGroupAuthorizationService;

    @GetMapping("/preview")
    public ResponseEntity<byte[]> preview(
            @AuthenticationPrincipal Object principalObj,
            @RequestParam("reportKey") String reportKey,
            @RequestParam(value = "corpGr", required = false) String paramCorpGr,
            @RequestParam(value = "format", defaultValue = "html") String format,
            @RequestParam Map<String, String> allParams,
            @CookieValue(name = "savedCorpGr", required = false) String cookieCorpGr1,
            @CookieValue(name = "corpGr", required = false) String cookieCorpGr2) {
        try {
            String corpGr = resolveCorpGr(paramCorpGr, cookieCorpGr1, cookieCorpGr2, principalObj);
            authorizeReport(reportKey, corpGr, principalObj);
            boolean isHtml = format != null && format.toLowerCase(Locale.ROOT).contains("htm");
            String effectiveFormat = isHtml ? "html" : "pdf";

            JasperReportRequest req = new JasperReportRequest(
                    reportKey, corpGr, effectiveFormat, extractBusinessParams(allParams));
            RdReportService.ExportResult result = commonJasperReportService.generate(req);

            if (isHtml) {
                return ResponseEntity.ok()
                        .contentType(MediaType.valueOf("text/html; charset=UTF-8"))
                        .body(result.getData());
            }
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            RdReportController.buildContentDisposition("inline", result.getFilename()))
                    .body(result.getData());
        } catch (ResponseStatusException e) {
            return ResponseEntity.status(e.getStatusCode()).build();
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        } catch (IllegalArgumentException e) {
            log.warn("[COMMON-JASPER] 잘못된 미리보기 요청 (reportKey={}): {}", reportKey, e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("[COMMON-JASPER] 미리보기 오류 (reportKey={}): ", reportKey, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(
            @AuthenticationPrincipal Object principalObj,
            @RequestParam("reportKey") String reportKey,
            @RequestParam(value = "corpGr", required = false) String paramCorpGr,
            @RequestParam(value = "format", defaultValue = "pdf") String format,
            @RequestParam Map<String, String> allParams,
            @CookieValue(name = "savedCorpGr", required = false) String cookieCorpGr1,
            @CookieValue(name = "corpGr", required = false) String cookieCorpGr2) {
        try {
            String corpGr = resolveCorpGr(paramCorpGr, cookieCorpGr1, cookieCorpGr2, principalObj);
            authorizeReport(reportKey, corpGr, principalObj);
            JasperReportRequest req = new JasperReportRequest(
                    reportKey, corpGr, format, extractBusinessParams(allParams));
            RdReportService.ExportResult result = commonJasperReportService.generate(req);

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(result.getContentType()))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            RdReportController.buildContentDisposition("attachment", result.getFilename()))
                    .body(result.getData());
        } catch (ResponseStatusException e) {
            return ResponseEntity.status(e.getStatusCode()).build();
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        } catch (IllegalArgumentException e) {
            log.warn("[COMMON-JASPER] 잘못된 내보내기 요청 (reportKey={}): {}", reportKey, e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("[COMMON-JASPER] 내보내기 오류 (reportKey={}): ", reportKey, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping("/preview")
    public ResponseEntity<byte[]> previewPost(
            @AuthenticationPrincipal Object principalObj,
            @RequestBody Map<String, Object> body,
            @CookieValue(name = "savedCorpGr", required = false) String cookieCorpGr1,
            @CookieValue(name = "corpGr", required = false) String cookieCorpGr2) {
        Map<String, String> flat = flattenBody(body);
        String reportKey = flat.getOrDefault("reportKey", "");
        String format = flat.getOrDefault("format", "html");
        String paramCorpGr = flat.get("corpGr");
        return preview(principalObj, reportKey, paramCorpGr, format, flat, cookieCorpGr1, cookieCorpGr2);
    }

    @PostMapping("/export")
    public ResponseEntity<byte[]> exportPost(
            @AuthenticationPrincipal Object principalObj,
            @RequestBody Map<String, Object> body,
            @CookieValue(name = "savedCorpGr", required = false) String cookieCorpGr1,
            @CookieValue(name = "corpGr", required = false) String cookieCorpGr2) {
        Map<String, String> flat = flattenBody(body);
        String reportKey = flat.getOrDefault("reportKey", "");
        String format = flat.getOrDefault("format", "pdf");
        String paramCorpGr = flat.get("corpGr");
        return export(principalObj, reportKey, paramCorpGr, format, flat, cookieCorpGr1, cookieCorpGr2);
    }

    private void authorizeReport(String reportKey, String corpGr, Object principalObj) {
        String programId = commonJasperReportService.getRequiredProgramId(reportKey);
        if (programId == null) {
            return;
        }
        if (!(principalObj instanceof UserPrincipal principal) || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (!corpGr.isBlank()) {
            companyGroupAuthorizationService.assertAuthorized(principal, List.of(corpGr));
        }
        if (!"Y".equalsIgnoreCase(principal.getAdminYn())) {
            var programs = menuService.getPermittedPgmSet(principal.getUserId(), principal.getUserNm());
            if (programs == null || programs.stream().noneMatch(programId::equalsIgnoreCase)) {
                throw new AccessDeniedException("보고서 조회 권한이 필요합니다.");
            }
        }
    }

    private Map<String, String> extractBusinessParams(Map<String, String> allParams) {
        Map<String, String> filtered = new LinkedHashMap<>();
        if (allParams == null) {
            return filtered;
        }
        for (Map.Entry<String, String> entry : allParams.entrySet()) {
            String key = entry.getKey();
            if (key == null || RESERVED_KEYS.contains(key.toLowerCase(Locale.ROOT))) {
                continue;
            }
            filtered.put(key, entry.getValue());
        }
        return filtered;
    }

    private Map<String, String> flattenBody(Map<String, Object> body) {
        Map<String, String> flat = new LinkedHashMap<>();
        if (body == null) {
            return flat;
        }
        for (Map.Entry<String, Object> entry : body.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) continue;
            if (entry.getValue() instanceof Iterable<?> iterable) {
                StringBuilder sb = new StringBuilder();
                for (Object item : iterable) {
                    if (item == null) continue;
                    if (!sb.isEmpty()) sb.append(",");
                    sb.append(item);
                }
                flat.put(entry.getKey(), sb.toString());
            } else {
                flat.put(entry.getKey(), String.valueOf(entry.getValue()));
            }
        }
        return flat;
    }

    private String resolveCorpGr(String paramCorpGr, String cookieCorpGr1, String cookieCorpGr2, Object principalObj) {
        if (paramCorpGr != null && !paramCorpGr.isBlank()) {
            return cleanCorpGr(paramCorpGr);
        }
        String cookieCorpGr = (cookieCorpGr1 != null && !cookieCorpGr1.isBlank()) ? cookieCorpGr1 : cookieCorpGr2;
        if (cookieCorpGr != null && !cookieCorpGr.isBlank()) {
            return cleanCorpGr(cookieCorpGr);
        }
        if (principalObj instanceof UserPrincipal p && p.getCorpGr() != null && !p.getCorpGr().isBlank()) {
            return cleanCorpGr(p.getCorpGr());
        }
        return "";
    }

    private String cleanCorpGr(String raw) {
        String trimmed = raw.trim();
        if (trimmed.contains(",")) {
            trimmed = trimmed.split(",")[0].trim();
        }
        return trimmed;
    }
}
