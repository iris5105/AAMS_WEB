package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.common.controller.RdReportController;
import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.systemmanagement.service.HistoryJasperReportService;
import com.kfp.aams.menu.dto.MenuDto;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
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
import org.springframework.web.server.ResponseStatusException;

/**
 * 시스템 이력관리 출력 화면 (W_HISTORY_PRT / 9313)
 * - PB w_history_prt.srw (wt_listole + dc_ftymd_dddw + rd_history.mrd) 대응
 */
@Controller
@RequiredArgsConstructor
public class HistoryPrtController {

    private static final DateTimeFormatter DOT_YMD_FMT = DateTimeFormatter.ofPattern("yyyy.MM.dd");
    private static final String DEFAULT_FROM_YMD = "2000.01.01";

    private final MenuService menuService;
    private final WorkDateService workDateService;
    private final HistoryJasperReportService reportService;

    @GetMapping({ "/views/w_history_prt", "/views/systemmanagement/w_history_prt", "/views/dba/w_history_prt" })
    public String view(
            @AuthenticationPrincipal Object principalObj,
            @RequestParam(name = "corpGr", required = false) String paramCorpGr,
            @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr,
            @CookieValue(name = "corpGr", required = false) String cookieCorpGr,
            Model model) {
        String corpGr = resolveCorpGr(paramCorpGr, savedCorpGr, cookieCorpGr, principalObj);
        String rawWorkDate = (corpGr != null && !corpGr.isBlank())
                ? workDateService.getWorkDateOrDefault(corpGr)
                : "";

        // PB w_history_prt.wue_lastopen: fymd = 2000.01.01, tymd = idt_workdate
        String toYmd = formatToDotYmd(rawWorkDate);
        if (toYmd.isEmpty()) {
            toYmd = LocalDate.now().format(DOT_YMD_FMT);
        }

        MenuDto menu = menuService.getMenuByPgmId("W_HISTORY_PRT");
        if (menu != null) {
            model.addAttribute("fullpgm2", menu.getFullpgm2());
        } else {
            model.addAttribute("fullpgm2", "사무관리 > 시스템관리 > 프로그램(권한) 관리 및 시스템정보 > 9313 시스템 이력관리 출력 [W_HISTORY_PRT]");
        }

        model.addAttribute("corpGr", corpGr);
        model.addAttribute("workDate", toYmd);
        model.addAttribute("fYmd", DEFAULT_FROM_YMD);
        model.addAttribute("tYmd", toYmd);
        return "views/systemmanagement/w_history_prt";
    }

    @GetMapping("/api/systemmanagement/history-prt/report")
    public ResponseEntity<byte[]> report(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam String corpGr,
            @RequestParam @DateTimeFormat(pattern = "yyyy.MM.dd") LocalDate fromYmd,
            @RequestParam @DateTimeFormat(pattern = "yyyy.MM.dd") LocalDate toYmd,
            @RequestParam String sebuCd,
            @RequestParam(defaultValue = "html") String format) throws Exception {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        if (corpGr.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "회사그룹을 선택하세요.");
        }
        if (!"Y".equalsIgnoreCase(principal.getAdminYn())) {
            var programs = menuService.getPermittedPgmSet(principal.getUserId(), principal.getUserNm());
            if (programs == null || programs.stream().noneMatch("W_HISTORY_PRT"::equalsIgnoreCase)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "시스템 이력관리 출력 권한이 필요합니다.");
            }
        }
        try {
            var result = reportService.generate(fromYmd, toYmd, sebuCd, format);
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

    private String formatToDotYmd(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.length() == 8) {
            return digits.substring(0, 4) + "." + digits.substring(4, 6) + "." + digits.substring(6, 8);
        }
        return raw.trim().replace("-", ".");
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
