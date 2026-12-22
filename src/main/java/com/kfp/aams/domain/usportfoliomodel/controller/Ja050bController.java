package com.kfp.aams.domain.usportfoliomodel.controller;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.usportfoliomodel.dto.Ja050bDto;
import com.kfp.aams.domain.usportfoliomodel.service.Ja050bService;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;
import java.util.Map;

/**
 * 수기분개입력 (w_ja050b) Controller
 */
@Controller
@RequiredArgsConstructor
public class Ja050bController {

    private final Ja050bService ja050bService;
    private final WorkDateService workDateService;
    private final MenuService menuService;

    @GetMapping({"/views/w_ja050b", "/views/usportfoliomodel/w_ja050b", "/views/ledgerinquiry/w_ja050b", "/views/systemmanagement/w_ja050b"})
    public String view(
            @RequestParam(required = false) String corpGr,
            @RequestParam(required = false) String pgmId,
            @CookieValue(value = "corpGr", required = false) String cookieCorpGr,
            @AuthenticationPrincipal UserPrincipal principal,
            Model model) {

        String resolvedCorpGr = resolveCorpGr(corpGr, cookieCorpGr, principal);
        String workDate = workDateService.getWorkDateOrDefault(resolvedCorpGr);

        String resolvedPgmId = (pgmId != null && !pgmId.isBlank()) ? pgmId : "W_JA050B";
        String fullpgm2 = "US Portfolio Model > 수기분개입력";
        try {
            var menu = menuService.getMenuByPgmId(resolvedPgmId);
            if (menu != null && menu.getFullpgm2() != null && !menu.getFullpgm2().isBlank()) {
                fullpgm2 = menu.getFullpgm2();
            }
        } catch (Exception ignored) {
        }

        model.addAttribute("corpGr", resolvedCorpGr);
        model.addAttribute("initialYmd", workDate);
        model.addAttribute("workDate", workDate);
        model.addAttribute("ymd", workDate);
        model.addAttribute("pgmId", resolvedPgmId);
        model.addAttribute("fullpgm2", fullpgm2);
        return "views/ledgerinquiry/w_ja050b";
    }

    @GetMapping("/api/usportfoliomodel/ja050b/list")
    @ResponseBody
    public ResponseEntity<?> list(
            @RequestParam(required = false) String corpGr,
            @RequestParam String trYmd,
            @RequestParam String workGb,
            @RequestParam String fundCd,
            @RequestParam String upmuGb,
            @RequestParam String trCd,
            @RequestParam(required = false, defaultValue = "0") Long seqNo,
            @CookieValue(value = "corpGr", required = false) String cookieCorpGr,
            @AuthenticationPrincipal UserPrincipal principal) {
        try {
            String resolvedCorpGr = resolveCorpGr(corpGr, cookieCorpGr, principal);
            Map<String, Object> result = ja050bService.retrieve(
                    resolvedCorpGr, trYmd, workGb, fundCd, upmuGb, trCd, seqNo);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", "조회 중 오류가 발생했습니다: " + e.getMessage()));
        }
    }

    @GetMapping("/api/usportfoliomodel/ja050b/highlight-dates")
    @ResponseBody
    public List<String> highlightDates(
            @RequestParam(required = false) String corpGr,
            @CookieValue(value = "corpGr", required = false) String cookieCorpGr,
            @AuthenticationPrincipal UserPrincipal principal) {
        String resolvedCorpGr = resolveCorpGr(corpGr, cookieCorpGr, principal);
        return ja050bService.getHighlightDates(resolvedCorpGr);
    }

    @GetMapping("/api/usportfoliomodel/ja050b/fund-currency")
    @ResponseBody
    public Map<String, String> fundCurrency(
            @RequestParam(required = false) String corpGr,
            @RequestParam String fundCd,
            @CookieValue(value = "corpGr", required = false) String cookieCorpGr,
            @AuthenticationPrincipal UserPrincipal principal) {
        String resolvedCorpGr = resolveCorpGr(corpGr, cookieCorpGr, principal);
        String currency = ja050bService.getFundCurrency(resolvedCorpGr, fundCd);
        return Map.of("fundCurrency", currency != null ? currency : "");
    }

    @PostMapping("/api/usportfoliomodel/ja050b/save")
    @ResponseBody
    public ResponseEntity<?> save(
            @RequestBody SaveRequest request,
            @CookieValue(value = "corpGr", required = false) String cookieCorpGr,
            @AuthenticationPrincipal UserPrincipal principal) {
        try {
            String resolvedCorpGr = resolveCorpGr(request.getCorpGr(), cookieCorpGr, principal);
            workDateService.requireInputDate(resolvedCorpGr, request.getTrYmd());
            int savedCount = ja050bService.save(
                    resolvedCorpGr,
                    request.getTrYmd(),
                    request.getWorkGb(),
                    request.getFundCd(),
                    request.getUpmuGb(),
                    request.getTrCd(),
                    request.getSeqNo(),
                    request.getFundCurrency(),
                    request.getRows()
            );
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "savedCount", savedCount,
                    "message", "저장되었습니다."
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("success", false, "error", "저장 중 오류가 발생했습니다: " + e.getMessage()));
        }
    }

    private String resolveCorpGr(String corpGr, String cookieCorpGr, UserPrincipal principal) {
        if (corpGr != null && !corpGr.isBlank()) {
            return corpGr.trim();
        }
        if (cookieCorpGr != null && !cookieCorpGr.isBlank()) {
            return cookieCorpGr.trim();
        }
        if (principal != null && principal.getCorpGr() != null && !principal.getCorpGr().isBlank()) {
            return principal.getCorpGr().trim();
        }
        return null;
    }

    @Data
    public static class SaveRequest {
        private String corpGr;
        private String trYmd;
        private String workGb;
        private String fundCd;
        private String upmuGb;
        private String trCd;
        private Long seqNo;
        private String fundCurrency;
        private List<Ja050bDto> rows;
    }
}
