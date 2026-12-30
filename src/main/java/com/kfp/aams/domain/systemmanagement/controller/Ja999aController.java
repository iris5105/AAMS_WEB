package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.common.controller.RdReportController;
import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.systemmanagement.service.Ja999aJasperReportService;
import com.kfp.aams.menu.dto.MenuDto;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import java.time.LocalDate;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;

/**
 * 원장생성 작업내역 화면 (W_JA999A / 9399)
 * - PB w_ja999a.srw (wt_listole + dc_ymd_dddw2 + rd_ja999a.mrd) 대응
 */
@Controller
@RequiredArgsConstructor
public class Ja999aController {

    private final MenuService menuService;
    private final WorkDateService workDateService;
    private final Ja999aJasperReportService reportService;

    @GetMapping({ "/views/w_ja999a", "/views/systemmanagement/w_ja999a", "/views/ja999/w_ja999a" })
    public String view(
            @AuthenticationPrincipal Object principalObj,
            @RequestParam(name = "corpGr", required = false) String paramCorpGr,
            @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr,
            @CookieValue(name = "corpGr", required = false) String cookieCorpGr,
            Model model) {
        String corpGr = resolveCorpGr(paramCorpGr, savedCorpGr, cookieCorpGr, principalObj);
        boolean isAdmin = (principalObj instanceof UserPrincipal up) && "Y".equalsIgnoreCase(up.getAdminYn());
        // PB w_ja999a.wue_lastopen: dw_c.object.ymd[1] = f_gijunga_ymd('')
        String gijungaYmd = (corpGr != null && !corpGr.isBlank())
                ? workDateService.getGijungaDateOrDefault(corpGr)
                : "";

        MenuDto menu = menuService.getMenuByPgmId("W_JA999A");
        if (menu != null) {
            model.addAttribute("fullpgm2", menu.getFullpgm2());
        } else {
            model.addAttribute("fullpgm2", "사무관리 > 시스템관리 > 프로그램(권한) 관리 및 시스템정보 > 9399 원장생성 작업내역 [W_JA999A]");
        }

        model.addAttribute("corpGr", corpGr);
        model.addAttribute("isAdmin", isAdmin);
        model.addAttribute("ymd", gijungaYmd);
        return "views/systemmanagement/w_ja999a";
    }

    @GetMapping("/api/systemmanagement/ja999a/gijunga-ymd")
    @ResponseBody
    public ResponseEntity<Map<String, String>> getGijungaYmd(@RequestParam("corpGr") String corpGr) {
        String ymd = (corpGr != null && !corpGr.isBlank())
                ? workDateService.getGijungaDateOrDefault(corpGr)
                : "";
        return ResponseEntity.ok(Map.of("corpGr", corpGr == null ? "" : corpGr.trim(), "ymd", ymd));
    }

    @GetMapping("/api/systemmanagement/ja999a/report")
    public ResponseEntity<byte[]> report(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam String corpGr,
            @RequestParam @DateTimeFormat(pattern = "yyyyMMdd") LocalDate ymd,
            @RequestParam String mgCd,
            @RequestParam(defaultValue = "html") String format) throws Exception {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        if (!"Y".equalsIgnoreCase(principal.getAdminYn())) {
            var programs = menuService.getPermittedPgmSet(principal.getUserId(), principal.getUserNm());
            if (programs == null || programs.stream().noneMatch("W_JA999A"::equalsIgnoreCase)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "원장생성 작업내역 조회 권한이 필요합니다.");
            }
        }
        try {
            var result = reportService.generate(corpGr, ymd, mgCd, format);
            String disposition = "html".equalsIgnoreCase(format) ? "inline" : "attachment";
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(result.getContentType()))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            RdReportController.buildContentDisposition(disposition, result.getFilename()))
                    .body(result.getData());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }
    }

    private String resolveCorpGr(String paramCorpGr, String savedCorpGr, String cookieCorpGr, Object principalObj) {
        if (paramCorpGr != null && !paramCorpGr.isBlank()) {
            return paramCorpGr.trim();
        }
        if (savedCorpGr != null && !savedCorpGr.isBlank()) {
            return savedCorpGr.trim();
        }
        if (cookieCorpGr != null && !cookieCorpGr.isBlank()) {
            return cookieCorpGr.trim();
        }
        if (principalObj instanceof UserPrincipal up && up.getCorpGr() != null && !up.getCorpGr().isBlank()) {
            return up.getCorpGr().trim();
        }
        return "";
    }
}
