package com.kfp.aams.domain.differentialprofit.controller;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.differentialprofit.dto.Szze370Dto;
import com.kfp.aams.domain.differentialprofit.dto.Szze370SaveRequestDto;
import com.kfp.aams.domain.differentialprofit.service.Szze370Service;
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
 * W_SZZE370 분개장 등록 컨트롤러
 */
@Controller
@RequiredArgsConstructor
public class Szze370Controller {

    private final Szze370Service service;
    private final MenuService menuService;
    private final WorkDateService workDateService;

    @GetMapping({"/views/w_szze370", "/views/differentialprofit/w_szze370"})
    public String view(@AuthenticationPrincipal UserPrincipal principal,
                       @RequestParam(required = false) String corpGr,
                       @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr,
                       Model model) {
        String resolvedCorpGr = resolveCorpGr(principal, corpGr, savedCorpGr);
        String workDate = workDateService.getWorkDateOrDefault(resolvedCorpGr);
        var menu = menuService.getMenuByPgmId("W_SZZE370");

        model.addAttribute("corpGr", resolvedCorpGr);
        model.addAttribute("workDate", workDate);
        model.addAttribute("ymd", workDate);
        model.addAttribute("fullpgm2", menu != null ? menu.getFullpgm2() : "손익차등 > 분개장 등록");
        return "views/differentialprofit/w_szze370";
    }

    @GetMapping("/api/differentialprofit/szze370/dates")
    @ResponseBody
    public List<String> dates(@AuthenticationPrincipal UserPrincipal principal,
                              @RequestParam(required = false) String corpGr,
                              @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr) {
        return service.getHighlightDates(resolveCorpGr(principal, corpGr, savedCorpGr));
    }

    @GetMapping("/api/differentialprofit/szze370/next-seq")
    @ResponseBody
    public Map<String, Object> nextSeq(@AuthenticationPrincipal UserPrincipal principal,
                                       @RequestParam(required = false) String corpGr,
                                       @RequestParam String trYmd,
                                       @RequestParam String workGb,
                                       @RequestParam String fundCd,
                                       @RequestParam String upmuGb,
                                       @RequestParam String trCd,
                                       @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr) {
        Long seqNo = service.getNextSeqNo(resolveCorpGr(principal, corpGr, savedCorpGr), trYmd, workGb, fundCd, upmuGb, trCd);
        return Map.of("seqNo", seqNo != null ? seqNo : 1L);
    }

    @GetMapping("/api/differentialprofit/szze370/list")
    @ResponseBody
    public List<Szze370Dto> list(@AuthenticationPrincipal UserPrincipal principal,
                                 @RequestParam(required = false) String corpGr,
                                 @RequestParam String trYmd,
                                 @RequestParam String workGb,
                                 @RequestParam String fundCd,
                                 @RequestParam String upmuGb,
                                 @RequestParam String trCd,
                                 @RequestParam Long seqNo,
                                 @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr) {
        return service.getList(resolveCorpGr(principal, corpGr, savedCorpGr), trYmd, workGb, fundCd, upmuGb, trCd, seqNo);
    }

    @PostMapping("/api/differentialprofit/szze370/save")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> save(@AuthenticationPrincipal UserPrincipal principal,
                                                    @RequestBody Szze370SaveRequestDto req,
                                                    @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr) {
        String resolvedCorpGr = resolveCorpGr(principal, req.getCorpGr(), savedCorpGr);
        workDateService.requireInputDate(resolvedCorpGr, req.getTrYmd());
        service.save(req, resolvedCorpGr);
        return ResponseEntity.ok(Map.of("success", true, "message", "저장되었습니다."));
    }

    @PostMapping("/api/differentialprofit/szze370/import-ledger")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> importLedger(@AuthenticationPrincipal UserPrincipal principal,
                                                            @RequestBody Map<String, Object> payload,
                                                            @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr) {
        String resolvedCorpGr = resolveCorpGr(principal, String.valueOf(payload.getOrDefault("corpGr", "")), savedCorpGr);
        workDateService.requireInputDate(resolvedCorpGr, String.valueOf(payload.get("trYmd")));
        int count = service.importLedger(resolvedCorpGr, payload);
        return ResponseEntity.ok(Map.of("success", true, "message", "총계정원장 IMPORT를 완료 했습니다. (" + count + "건)"));
    }

    @PostMapping("/api/differentialprofit/szze370/import-mofund")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> importMoFund(@AuthenticationPrincipal UserPrincipal principal,
                                                            @RequestBody Map<String, Object> payload,
                                                            @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr) {
        String resolvedCorpGr = resolveCorpGr(principal, String.valueOf(payload.getOrDefault("corpGr", "")), savedCorpGr);
        workDateService.requireInputDate(resolvedCorpGr, String.valueOf(payload.get("trYmd")));
        int count = service.importMoFund(resolvedCorpGr, payload);
        return ResponseEntity.ok(Map.of("success", true, "message", "수익증권 보유현황 IMPORT를 완료 했습니다. (" + count + "건)"));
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
