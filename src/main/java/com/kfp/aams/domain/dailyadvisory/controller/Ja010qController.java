package com.kfp.aams.domain.dailyadvisory.controller;

import com.kfp.aams.domain.dailyadvisory.dto.Ja010qDto;
import com.kfp.aams.domain.dailyadvisory.service.Ja010qService;
import com.kfp.aams.common.service.RdReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;

@Slf4j
@Controller
@RequiredArgsConstructor
public class Ja010qController {

    private final Ja010qService ja010qService;
    private final com.kfp.aams.menu.service.MenuService menuService;

    @GetMapping({"/views/w_ja010q", "/views/dailyadvisory/w_ja010q"})
    public String ja010qView(@org.springframework.security.core.annotation.AuthenticationPrincipal Object principalObj,
                             @RequestParam(name = "corpGr", required = false) String paramCorpGr,
                             @RequestParam(name = "ymd", required = false) String paramYmd,
                             @org.springframework.web.bind.annotation.CookieValue(name = "savedCorpGr", required = false) String cookieCorpGr1,
                             @org.springframework.web.bind.annotation.CookieValue(name = "corpGr", required = false) String cookieCorpGr2,
                             Model model) {
        com.kfp.aams.security.UserPrincipal principal = (principalObj instanceof com.kfp.aams.security.UserPrincipal p) ? p : null;
        String cookieCorpGr = (cookieCorpGr1 != null && !cookieCorpGr1.isBlank()) ? cookieCorpGr1 : cookieCorpGr2;
        String corpGr = resolveCorpGr(paramCorpGr, cookieCorpGr, principal);

        var menuDto = menuService.getMenuByPgmId("W_JA010Q");
        if (menuDto == null) {
            menuDto = menuService.getMenuByPgmId("w_ja010q");
        }
        String fullpgm2 = (menuDto != null) ? menuDto.getFullpgm2() : "사무관리 > 자문일일 > 일일작업";

        // 파워빌더 w_ja010q.srw (wue_lastopen) 명세: SZX0AA.JUNYONG_YMD(2402) 또는 HYUN_YMD(기타)
        String workDate = (paramYmd != null && !paramYmd.isBlank()) ? paramYmd : ja010qService.getWorkDate(corpGr);
        if (workDate == null || workDate.isBlank()) {
            workDate = java.time.LocalDate.now().toString();
        }

        model.addAttribute("fullpgm2", fullpgm2);
        model.addAttribute("corpGr", corpGr);
        model.addAttribute("ymd", workDate);
        model.addAttribute("initialYmd", workDate);

        return "views/dailyadvisory/w_ja010q";
    }

    /**
     * API: 기준 작업일자 조회 (회사그룹 변경 시)
     */
    @GetMapping("/api/daily/ja010q/workdate")
    @ResponseBody
    public java.util.Map<String, String> getWorkDate(@RequestParam(name = "corpGr", required = false) String corpGr) {
        String workDate = ja010qService.getWorkDate(corpGr);
        if (workDate == null || workDate.isBlank()) {
            workDate = java.time.LocalDate.now().toString();
        }
        return java.util.Map.of("workDate", workDate);
    }

    private String resolveCorpGr(String paramCorpGr, String cookieCorpGr, com.kfp.aams.security.UserPrincipal principal) {
        if (paramCorpGr != null && !paramCorpGr.isBlank()) return paramCorpGr.trim();
        if (cookieCorpGr != null && !cookieCorpGr.isBlank()) return cookieCorpGr.trim();
        if (principal != null && principal.getCorpGr() != null && !principal.getCorpGr().isBlank()) {
            return principal.getCorpGr().trim();
        }
        return null;
    }

    @GetMapping("/api/daily/ja010q/funds")
    @ResponseBody
    public ResponseEntity<List<Ja010qDto>> getFunds(
            @RequestParam("corpGr") String corpGr,
            @RequestParam("ymd") @org.springframework.format.annotation.DateTimeFormat(pattern = "yyyy-MM-dd", fallbackPatterns = {"yyyyMMdd", "yyyy.MM.dd"}) java.time.LocalDate ymd) {
        List<Ja010qDto> list = ja010qService.selectJa010qList(corpGr, ymd);
        return ResponseEntity.ok(list);
    }

    @GetMapping("/api/daily/ja010q/preview")
    public ResponseEntity<byte[]> previewReport(
            @RequestParam("corpGr") String corpGr,
            @RequestParam("fundCd") String fundCd,
            @RequestParam("ymd") String ymd,
            @RequestParam(value = "haejiYmd", required = false) String haejiYmd,
            @RequestParam(value = "afGyulYmd", required = false) String afGyulYmd,
            @RequestParam(value = "bfStart", required = false) String bfStart,
            @RequestParam(value = "af", required = false) String af,
            @RequestParam(value = "format", defaultValue = "pdf") String format,
            @RequestHeader(value = "User-Agent", required = false) String userAgent) {
        try {
            boolean isMobile = (format != null && format.toLowerCase().contains("htm"))
                    || (userAgent != null && (userAgent.toLowerCase().contains("mobile") || userAgent.toLowerCase().contains("android") || userAgent.toLowerCase().contains("iphone") || userAgent.toLowerCase().contains("ipad")));
            String effectiveFormat = isMobile ? "html" : "pdf";

            RdReportService.ExportResult exportResult = ja010qService.generateReport(
                    corpGr, fundCd, ymd, haejiYmd, afGyulYmd, bfStart, af, effectiveFormat);

            if (isMobile) {
                return ResponseEntity.ok()
                        .contentType(MediaType.valueOf("text/html; charset=UTF-8"))
                        .body(exportResult.getData());
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION, com.kfp.aams.common.controller.RdReportController.buildContentDisposition("inline", exportResult.getFilename()))
                    .body(exportResult.getData());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("성과보수 상세내역 (w_ja010q) 미리보기 오류: ", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/api/daily/ja010q/export")
    public ResponseEntity<byte[]> exportReport(
            @RequestParam("corpGr") String corpGr,
            @RequestParam("fundCd") String fundCd,
            @RequestParam("ymd") String ymd,
            @RequestParam(value = "haejiYmd", required = false) String haejiYmd,
            @RequestParam(value = "afGyulYmd", required = false) String afGyulYmd,
            @RequestParam(value = "bfStart", required = false) String bfStart,
            @RequestParam(value = "af", required = false) String af,
            @RequestParam(value = "format", defaultValue = "pdf") String format) {
        try {
            RdReportService.ExportResult exportResult = ja010qService.generateReport(
                    corpGr, fundCd, ymd, haejiYmd, afGyulYmd, bfStart, af, format);

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(exportResult.getContentType()))
                    .header(HttpHeaders.CONTENT_DISPOSITION, com.kfp.aams.common.controller.RdReportController.buildContentDisposition("attachment", exportResult.getFilename()))
                    .body(exportResult.getData());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("성과보수 상세내역 (w_ja010q) 내보내기 오류: ", e);
            return ResponseEntity.internalServerError().build();
        }
    }
}
