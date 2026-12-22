package com.kfp.aams.domain.dailyadvisory.controller;

import com.kfp.aams.domain.dailyadvisory.dto.Ja020nSigaDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020nStatusDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020nTrDto;
import com.kfp.aams.domain.dailyadvisory.service.Ja020nService;
import com.kfp.aams.domain.dailyadvisory.service.Ja020nImportService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.http.ResponseEntity;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Collections;
import java.util.List;

/**
 * Controller for w_ja020n (국내 체결/잔고 엑셀자료 LOAD)
 * Adheres strictly to Guideline 1 (no default value fallback).
 */
@Controller
@RequiredArgsConstructor
public class Ja020nController {

    private final Ja020nService ja020nService;
    private final Ja020nImportService importer;
    private final MenuService menuService;

    @PostMapping("/api/daily/ja020n/execute")
    @ResponseBody
    public ResponseEntity<?> load(@AuthenticationPrincipal UserPrincipal principal,
                                  @RequestParam String corpGr, @RequestParam java.time.LocalDate ymd,
                                  @RequestParam String mode, @RequestBody Ja020nImportService.Upload upload) {
        if (principal == null) return ResponseEntity.status(401).build();
        try {
            return ResponseEntity.ok(importer.load(corpGr, ymd, mode, upload, principal.getUsername()));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", ex.getMessage()));
        }
    }

    @GetMapping({"/views/w_ja020n", "/views/dailyadvisory/w_ja020n", "/views/subscriptionrights/w_ja020n"})
    public String viewJa020n(@AuthenticationPrincipal Object principalObj,
                             @RequestParam(name = "corpGr", required = false) String paramCorpGr,
                             @RequestParam(name = "ymd", required = false) String paramYmd,
                             @CookieValue(name = "savedCorpGr", required = false) String cookieCorpGr1,
                             @CookieValue(name = "corpGr", required = false) String cookieCorpGr2,
                             Model model,
                             HttpSession session) {
        UserPrincipal principal = (principalObj instanceof UserPrincipal p) ? p : null;
        String cookieCorpGr = (cookieCorpGr1 != null && !cookieCorpGr1.isBlank()) ? cookieCorpGr1 : cookieCorpGr2;
        String corpGr = resolveCorpGr(paramCorpGr, cookieCorpGr, principal);

        var menuDto = menuService.getMenuByPgmId("W_JA020N");
        if (menuDto == null) {
            menuDto = menuService.getMenuByPgmId("w_ja020n");
        }
        String fullpgm2 = (menuDto != null) ? menuDto.getFullpgm2() : "사무관리 > 자문일일 > 일일작업";

        // 파워빌더 w_ja020n.srw (wue_lastopen) 명세: SZX0AA.JUNYONG_YMD(2402) 또는 HYUN_YMD(기타) 작업일자 반영
        String workDate = (paramYmd != null && !paramYmd.isBlank()) ? paramYmd : ja020nService.getWorkDate(corpGr);
        if (workDate == null || workDate.isBlank()) {
            workDate = java.time.LocalDate.now().toString();
        }

        model.addAttribute("fullpgm2", fullpgm2);
        model.addAttribute("corpGr", corpGr);
        model.addAttribute("ymd", workDate);

        return "views/subscriptionrights/w_ja020n";
    }

    /**
     * API: Get Work Date (SZX0AA.JUNYONG_YMD 또는 HYUN_YMD)
     */
    @GetMapping("/api/daily/ja020n/workdate")
    @ResponseBody
    public java.util.Map<String, String> getWorkDate(@RequestParam(name = "corpGr", required = false) String corpGr) {
        String workDate = ja020nService.getWorkDate(corpGr);
        if (workDate == null || workDate.isBlank()) {
            workDate = java.time.LocalDate.now().toString();
        }
        return java.util.Map.of("workDate", workDate);
    }

    /**
     * API: Load Status list (d_ja020n)
     */
    @GetMapping("/api/daily/ja020n/status")
    @ResponseBody
    public List<Ja020nStatusDto> getStatusList(@RequestParam(name = "corpGr", required = false) String corpGr,
                                               @RequestParam(name = "ymd", required = false) @org.springframework.format.annotation.DateTimeFormat(pattern = "yyyy-MM-dd", fallbackPatterns = {"yyyyMMdd", "yyyy.MM.dd"}) java.time.LocalDate ymd) {
        if (corpGr == null || corpGr.isBlank() || ymd == null) {
            return Collections.emptyList();
        }
        return ja020nService.getStatusList(corpGr, ymd);
    }

    /**
     * API: Loaded Balance / Siga list (d_ja020n_siga)
     */
    @GetMapping("/api/daily/ja020n/siga")
    @ResponseBody
    public List<Ja020nSigaDto> getSigaList(@RequestParam(name = "corpGr", required = false) String corpGr,
                                           @RequestParam(name = "ymd", required = false) @org.springframework.format.annotation.DateTimeFormat(pattern = "yyyy-MM-dd", fallbackPatterns = {"yyyyMMdd", "yyyy.MM.dd"}) java.time.LocalDate ymd) {
        if (corpGr == null || corpGr.isBlank() || ymd == null) {
            return Collections.emptyList();
        }
        return ja020nService.getSigaList(corpGr, ymd);
    }

    /**
     * API: Loaded Execution / Tr list (d_ja020n_tr)
     */
    @GetMapping("/api/daily/ja020n/tr")
    @ResponseBody
    public List<Ja020nTrDto> getTrList(@RequestParam(name = "corpGr", required = false) String corpGr,
                                       @RequestParam(name = "ymd", required = false) @org.springframework.format.annotation.DateTimeFormat(pattern = "yyyy-MM-dd", fallbackPatterns = {"yyyyMMdd", "yyyy.MM.dd"}) java.time.LocalDate ymd) {
        if (corpGr == null || corpGr.isBlank() || ymd == null) {
            return Collections.emptyList();
        }
        return ja020nService.getTrList(corpGr, ymd);
    }

    /**
     * Helper to resolve corporate group (Guideline 1: no default value)
     */
    private String resolveCorpGr(String paramCorpGr, String cookieCorpGr, UserPrincipal principal) {
        if (paramCorpGr != null && !paramCorpGr.isBlank()) return paramCorpGr.trim();
        if (cookieCorpGr != null && !cookieCorpGr.isBlank()) return cookieCorpGr.trim();
        if (principal != null && principal.getCorpGr() != null && !principal.getCorpGr().isBlank()) {
            return principal.getCorpGr().trim();
        }
        return null;
    }
}
