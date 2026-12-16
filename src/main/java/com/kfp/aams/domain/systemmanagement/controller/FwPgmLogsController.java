package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.systemmanagement.service.FwPgmLogsService;
import com.kfp.aams.menu.dto.MenuDto;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequiredArgsConstructor
public class FwPgmLogsController {

    private final FwPgmLogsService fwPgmLogsService;
    private final MenuService menuService;
    private final WorkDateService workDateService;

    @GetMapping({ "/views/fw_w_pgm_logs", "/views/systemmanagement/fw_w_pgm_logs" })
    public String view(
            @AuthenticationPrincipal Object principalObj,
            @RequestParam(name = "corpGr", required = false) String paramCorpGr,
            @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr,
            @CookieValue(name = "corpGr", required = false) String cookieCorpGr,
            Model model) {
        String corpGr = resolveCorpGr(paramCorpGr, savedCorpGr, cookieCorpGr, principalObj);
        String workDate = (corpGr != null && !corpGr.isBlank())
                ? workDateService.getWorkDateOrDefault(corpGr)
                : "";
        String fYmd = (workDate != null && workDate.length() >= 6)
                ? workDate.substring(0, 6) + "01"
                : workDate;

        MenuDto menu = menuService.getMenuByPgmId("FW_W_PGM_LOGS");
        if (menu != null) {
            model.addAttribute("fullpgm2", menu.getFullpgm2());
        } else {
            model.addAttribute("fullpgm2", "사무관리 > 시스템관리 > 9311 프로그램사용자로그조회 [FW_W_PGM_LOGS]");
        }
        model.addAttribute("fYmd", fYmd);
        model.addAttribute("tYmd", workDate);
        return "views/systemmanagement/fw_w_pgm_logs";
    }

    @GetMapping("/api/systemmanagement/fw-pgm-logs/search")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> search(
            @RequestParam String frDt,
            @RequestParam String toDt,
            @RequestParam(required = false) String siteId) {
        return ResponseEntity.ok(fwPgmLogsService.searchAll(frDt, toDt, siteId));
    }

    private String resolveCorpGr(String paramCorpGr, String savedCorpGr, String cookieCorpGr, Object principalObj) {
        if (paramCorpGr != null && !paramCorpGr.isBlank()) return paramCorpGr.trim();
        if (savedCorpGr != null && !savedCorpGr.isBlank()) return savedCorpGr.trim();
        if (cookieCorpGr != null && !cookieCorpGr.isBlank()) return cookieCorpGr.trim();
        if (principalObj instanceof UserPrincipal p && p.getCorpGr() != null && !p.getCorpGr().isBlank()) {
            return p.getCorpGr().trim();
        }
        return null;
    }
}
