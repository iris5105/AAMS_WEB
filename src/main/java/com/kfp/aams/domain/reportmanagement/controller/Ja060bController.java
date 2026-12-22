package com.kfp.aams.domain.reportmanagement.controller;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.reportmanagement.service.Ja060bService;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * W_JA060B 운용보고서 생성 컨트롤러
 */
@Controller
@RequiredArgsConstructor
public class Ja060bController {

    private final Ja060bService service;
    private final MenuService menuService;
    private final com.kfp.aams.domain.usportfoliomodel.controller.PortfolioActions actions;
    private final WorkDateService workDateService;

    @GetMapping({"/views/w_ja060b", "/views/reportmanagement/w_ja060b"})
    public String view(@AuthenticationPrincipal UserPrincipal principal,
                       @RequestParam(required = false) String corpGr,
                       @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr,
                       Model model) {
        String resolvedCorpGr = resolveCorpGr(principal, corpGr, savedCorpGr);
        String workDate = workDateService.getWorkDateOrDefault(resolvedCorpGr);
        String maxYmd = service.getMaxSicsFundYmd(resolvedCorpGr);
        String baseYmd = (maxYmd != null && !maxYmd.isBlank()) ? maxYmd : workDate;
        String ym = (baseYmd != null && baseYmd.length() >= 7) ? baseYmd.substring(0, 7) : "";
        var menu = menuService.getMenuByPgmId("W_JA060B");

        model.addAttribute("corpGr", resolvedCorpGr);
        model.addAttribute("workDate", workDate);
        model.addAttribute("ym", ym);
        model.addAttribute("fullpgm2", menu != null ? menu.getFullpgm2() : "보고서 > 운용보고서 생성");
        return "views/reportmanagement/w_ja060b";
    }

    @GetMapping("/api/reportmanagement/ja060b/list")
    @ResponseBody
    public Map<String, Object> list(@AuthenticationPrincipal UserPrincipal principal,
                                    @RequestParam(required = false) String corpGr,
                                    @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr,
                                    @RequestParam String ym,
                                    @RequestParam(required = false, defaultValue = "%") String mgCd) {
        String resolvedCorpGr = resolveCorpGr(principal, corpGr, savedCorpGr);
        return service.retrieveData(resolvedCorpGr, ym, mgCd);
    }

    @PostMapping("/api/reportmanagement/ja060b/generate")
    @ResponseBody
    @SuppressWarnings("unchecked")
    public ResponseEntity<Map<String, Object>> generate(@AuthenticationPrincipal UserPrincipal principal,
                                                        @RequestParam(required = false) String corpGr,
                                                        @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr,
                                                        @RequestBody Map<String, Object> payload) {
        if (!actions.allowed(principal, "W_JA060B")) return ResponseEntity.status(403)
                .body(Map.of("success", false, "message", "개별버튼 권한이 없습니다."));
        String resolvedCorpGr = resolveCorpGr(principal, corpGr, savedCorpGr);
        Map<String, Object> result = new HashMap<>();
        try {
            String ym = payload != null ? String.valueOf(payload.getOrDefault("ym", "")) : "";
            String mode = payload != null ? String.valueOf(payload.getOrDefault("mode", "all")) : "all";
            List<String> fundCds = payload != null ? (List<String>) payload.get("fundCds") : null;
            String userNm = principal != null ? principal.getUserNm() : "SYSTEM";

            List<Map<String, Object>> items = service.generateReports(resolvedCorpGr, ym, mode, fundCds, userNm);
            result.put("success", true);
            result.put("results", items);
            result.put("message", "운용보고서 생성을 완료 했습니다.");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("success", false);
            result.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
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
