package com.kfp.aams.domain.usportfoliomodel.controller;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.usportfoliomodel.dto.*;
import com.kfp.aams.domain.usportfoliomodel.service.Ja050Service;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

/**
 * W_JA050 자가진단 및 결과조회 컨트롤러
 */
@Controller
@RequiredArgsConstructor
public class Ja050Controller {

    private final Ja050Service service;
    private final MenuService menuService;
    private final com.kfp.aams.domain.usportfoliomodel.controller.PortfolioActions actions;
    private final WorkDateService workDateService;

    @GetMapping({"/views/w_ja050", "/views/usportfoliomodel/w_ja050", "/views/ledgerinquiry/w_ja050", "/views/systemmanagement/w_ja050"})
    public String view(@AuthenticationPrincipal UserPrincipal principal,
                       @RequestParam(required = false) String corpGr,
                       @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr,
                       Model model) {
        String resolvedCorpGr = resolveCorpGr(principal, corpGr, savedCorpGr);
        String workDate = workDateService.getJunyongDateOrDefault(resolvedCorpGr);
        var menu = menuService.getMenuByPgmId("W_JA050");

        model.addAttribute("corpGr", resolvedCorpGr);
        model.addAttribute("workDate", workDate);
        model.addAttribute("ymd", workDate);
        model.addAttribute("fullpgm2", menu != null ? menu.getFullpgm2() : "US Portfolio Model > 자가진단");
        return "views/ledgerinquiry/w_ja050";
    }

    @GetMapping("/api/usportfoliomodel/ja050/master")
    @ResponseBody
    public List<Ja050MasterDto> master(@RequestParam String ymd) {
        return service.getMasterList(ymd);
    }

    @GetMapping("/api/usportfoliomodel/ja050/errors")
    @ResponseBody
    public List<Map<String, Object>> errors(@RequestParam String corpGr) {
        return service.getErrList(corpGr);
    }

    @GetMapping("/api/usportfoliomodel/ja050/gwamoks")
    @ResponseBody
    public List<Map<String, Object>> gwamoks(@RequestParam String corpGr) {
        return service.getGwamokList(corpGr);
    }

    @GetMapping("/api/usportfoliomodel/ja050/detail")
    @ResponseBody
    public List<Ja050DetailDto> detail(@RequestParam String corpGr,
                                       @RequestParam(required = false, defaultValue = "") String fundCd) {
        return service.getDetailList(corpGr, fundCd);
    }

    @GetMapping("/api/usportfoliomodel/ja050/detail-sub")
    @ResponseBody
    public List<Ja050DetailSubDto> detailSub(@RequestParam String corpGr,
                                             @RequestParam String fundCd,
                                             @RequestParam String gwamok) {
        return service.getDetailSubList(corpGr, fundCd, gwamok);
    }

    @GetMapping("/api/usportfoliomodel/ja050/summary")
    @ResponseBody
    public List<Ja050SummaryDto> summary(@RequestParam String ymd) {
        return service.getSummaryList(ymd);
    }

    @GetMapping("/api/usportfoliomodel/ja050/popup-ledger")
    @ResponseBody
    public List<Ja050PopupLedgerDto> popupLedger(@RequestParam String corpGr,
                                                 @RequestParam(required = false, defaultValue = "") String ymd,
                                                 @RequestParam String fundCd,
                                                 @RequestParam String gwamok) {
        return service.getPopupLedgerList(corpGr, ymd, fundCd, gwamok);
    }

    @GetMapping("/api/usportfoliomodel/ja050/popup-journal")
    @ResponseBody
    public List<Ja050PopupJournalDto> popupJournal(@AuthenticationPrincipal UserPrincipal principal,
                                                   @RequestParam String corpGr,
                                                   @RequestParam String ymd,
                                                   @RequestParam String fundCd,
                                                   @RequestParam String gwamok,
                                                   @RequestParam(required = false, defaultValue = "false") boolean manualOnly) {
        String userId = principal != null ? principal.getUsername() : "USR";
        return service.getPopupJournalList(corpGr, ymd, fundCd, gwamok, manualOnly, userId);
    }

    @PostMapping("/api/usportfoliomodel/ja050/diagnose")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> diagnose(@AuthenticationPrincipal UserPrincipal principal,
                                                        @RequestBody Map<String, Object> payload,
                                                        @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr) {
        if (!actions.allowed(principal, "W_JA050")) return ResponseEntity.status(403)
                .body(Map.of("success", false, "message", "개별버튼 권한이 없습니다."));
        String resolvedCorpGr = principal.getCorpGr();
        String ymd = payload != null ? String.valueOf(payload.getOrDefault("ymd", "")) : "";
        boolean adjustYn = payload != null && Boolean.TRUE.equals(payload.get("adjustYn"));
        return ResponseEntity.ok(service.diagnose(resolvedCorpGr, ymd, adjustYn));
    }

    private String resolveCorpGr(UserPrincipal principal, String paramCorpGr, String savedCorpGr) {
        if (paramCorpGr != null && !paramCorpGr.isBlank()) return paramCorpGr.trim();
        if (savedCorpGr != null && !savedCorpGr.isBlank()) return savedCorpGr.trim();
        if (principal != null && principal.getCorpGr() != null && !principal.getCorpGr().isBlank()) {
            return principal.getCorpGr().trim();
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "회사그룹(corpGr) 정보가 필요합니다.");
    }
}
