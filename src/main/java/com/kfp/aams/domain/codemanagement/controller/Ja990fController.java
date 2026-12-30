package com.kfp.aams.domain.codemanagement.controller;

import com.kfp.aams.domain.codemanagement.dto.Ja990fEntryDto;
import com.kfp.aams.domain.codemanagement.dto.Ja990fJeokyoDto;
import com.kfp.aams.domain.codemanagement.dto.Ja990fMarketDto;
import com.kfp.aams.domain.codemanagement.dto.Ja990fSaveRequestDto;
import com.kfp.aams.domain.codemanagement.dto.Ja990fTrDto;
import com.kfp.aams.domain.codemanagement.service.Ja990fJasperReportService;
import com.kfp.aams.domain.codemanagement.service.Ja990fService;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * W_JA990F (거래코드별 분개유형과 시장구분) 컨트롤러
 */
@Slf4j
@Controller
@RequiredArgsConstructor
public class Ja990fController {

    private final Ja990fService ja990fService;
    private final Ja990fJasperReportService reportService;
    private final MenuService menuService;

    @GetMapping({"/views/w_ja990f", "/views/codemanagement/w_ja990f"})
    public String view(@AuthenticationPrincipal Object principalObj,
                       @RequestParam(name = "corpGr", required = false) String paramCorpGr,
                       @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr,
                       @CookieValue(name = "corpGr", required = false) String cookieCorpGr,
                       Model model) {
        var menu = menuService.getMenuByPgmId("W_JA990F");
        model.addAttribute("fullpgm2", menu == null ? "거래코드별 분개유형과 시장구분" : menu.getFullpgm2());

        String resolvedCorpGr = resolveCorpGr(principalObj, paramCorpGr, savedCorpGr, cookieCorpGr);
        if (StringUtils.hasText(resolvedCorpGr)) {
            model.addAttribute("corpGr", resolvedCorpGr);
        }
        return "views/codemanagement/w_ja990f";
    }

    @GetMapping("/api/codemanagement/ja990f/transactions")
    @ResponseBody
    public List<Ja990fTrDto> transactions() {
        return ja990fService.getTransactions();
    }

    @GetMapping("/api/codemanagement/ja990f/descriptions")
    @ResponseBody
    public List<Ja990fJeokyoDto> descriptions() {
        return ja990fService.getDescriptions();
    }

    @GetMapping("/api/codemanagement/ja990f/entries")
    @ResponseBody
    public List<Ja990fEntryDto> entries(@RequestParam("trCd") String trCd) {
        return ja990fService.getEntries(trCd);
    }

    @GetMapping("/api/codemanagement/ja990f/markets")
    @ResponseBody
    public List<Ja990fMarketDto> markets(@RequestParam("trCd") String trCd) {
        return ja990fService.getMarkets(trCd);
    }

    @GetMapping("/api/codemanagement/ja990f/report")
    public ResponseEntity<byte[]> report(@AuthenticationPrincipal UserPrincipal principal,
                                         @RequestParam String corpGr,
                                         @RequestParam String trCd) throws Exception {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        if (!"Y".equalsIgnoreCase(principal.getAdminYn())) {
            var programs = menuService.getPermittedPgmSet(principal.getUserId(), principal.getUserNm());
            if (programs == null || programs.stream().noneMatch("W_JA990F"::equalsIgnoreCase)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "거래코드별 분개유형 조회 권한이 필요합니다.");
            }
        }
        try {
            return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/html; charset=UTF-8"))
                    .body(reportService.preview(corpGr, trCd));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }
    }

    @PostMapping("/api/codemanagement/ja990f/save")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> save(@RequestBody Ja990fSaveRequestDto request) {
        Map<String, Object> result = new HashMap<>();
        try {
            int savedCount = ja990fService.save(request);
            result.put("success", true);
            result.put("savedCount", savedCount);
            result.put("message", "저장되었습니다. (" + savedCount + "건)");
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        } catch (Exception e) {
            log.error("W_JA990F 저장 오류", e);
            result.put("success", false);
            result.put("message", "저장 중 오류가 발생했습니다: " + e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    private String resolveCorpGr(Object principalObj, String paramCorpGr, String savedCorpGr, String cookieCorpGr) {
        if (StringUtils.hasText(paramCorpGr)) return paramCorpGr.trim();
        if (principalObj instanceof UserPrincipal up && StringUtils.hasText(up.getCorpGr())) {
            return up.getCorpGr().trim();
        }
        if (StringUtils.hasText(savedCorpGr)) return savedCorpGr.trim();
        if (StringUtils.hasText(cookieCorpGr)) return cookieCorpGr.trim();
        return null;
    }
}
