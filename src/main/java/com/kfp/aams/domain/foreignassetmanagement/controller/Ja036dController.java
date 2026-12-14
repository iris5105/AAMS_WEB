package com.kfp.aams.domain.foreignassetmanagement.controller;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.foreignassetmanagement.dto.Ja036dDto;
import com.kfp.aams.domain.foreignassetmanagement.service.Ja036dService;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class Ja036dController {
    private final Ja036dService service;
    private final MenuService menuService;
    private final WorkDateService workDateService;

    @GetMapping({"/views/w_ja036d", "/views/foreignassetmanagement/w_ja036d"})
    public String view(@AuthenticationPrincipal UserPrincipal principal, @RequestParam(required = false) String corpGr,
                       @RequestParam(required = false) String ymd, @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr, Model model) {
        String resolvedCorpGr = resolveCorpGr(principal, corpGr, savedCorpGr);
        String workDate = workDateService.getWorkDateOrDefault(resolvedCorpGr);
        String selectedYmd = ymd == null || ymd.isBlank() ? workDate : ymd;
        var menu = menuService.getMenuByPgmId("W_JA036D");
        model.addAttribute("corpGr", resolvedCorpGr);
        model.addAttribute("workDate", workDate);
        model.addAttribute("initialYmd", selectedYmd);
        model.addAttribute("ymd", selectedYmd);
        model.addAttribute("trDates", service.getHighlightDates(resolvedCorpGr));
        model.addAttribute("fullpgm2", menu != null ? menu.getFullpgm2() : "사무관리 > 외화자산운용 > 외화세금관리 > 외화 납부세금 환급");
        return "views/foreignassetmanagement/w_ja036d";
    }

    @GetMapping("/api/foreignassetmanagement/ja036d/dates") @ResponseBody
    public List<String> dates(@AuthenticationPrincipal UserPrincipal principal, @RequestParam(required = false) String corpGr,
                              @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr) {
        return service.getHighlightDates(resolveCorpGr(principal, corpGr, savedCorpGr));
    }

    @GetMapping("/api/foreignassetmanagement/ja036d/list") @ResponseBody
    public List<Ja036dDto> list(@AuthenticationPrincipal UserPrincipal principal, @RequestParam(required = false) String corpGr,
                                 @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr, @RequestParam String ymd) {
        return service.getList(resolveCorpGr(principal, corpGr, savedCorpGr), ymd);
    }

    @PostMapping("/api/foreignassetmanagement/ja036d/save") @ResponseBody
    public Map<String, Object> save(@AuthenticationPrincipal UserPrincipal principal, @RequestParam(required = false) String corpGr,
                                    @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr, @RequestBody List<Ja036dDto> items) {
        int count = service.save(resolveCorpGr(principal, corpGr, savedCorpGr), items);
        return Map.of("success", true, "count", count, "message", "저장되었습니다.");
    }

    private String resolveCorpGr(UserPrincipal principal, String requestCorpGr, String savedCorpGr) {
        if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        if ("Y".equalsIgnoreCase(principal.getAdminYn())) {
            if (requestCorpGr != null && !requestCorpGr.isBlank()) return requestCorpGr.trim();
            if (savedCorpGr != null && !savedCorpGr.isBlank()) return savedCorpGr.trim();
        }
        return principal.getCorpGr() != null ? principal.getCorpGr().trim() : "";
    }
}
