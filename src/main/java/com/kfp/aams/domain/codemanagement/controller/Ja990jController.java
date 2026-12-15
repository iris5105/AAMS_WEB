package com.kfp.aams.domain.codemanagement.controller;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.codemanagement.dto.Ja990jDto;
import com.kfp.aams.domain.codemanagement.service.Ja990jService;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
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

@Controller
@RequiredArgsConstructor
public class Ja990jController {
    private final Ja990jService service;
    private final MenuService menuService;
    private final WorkDateService workDateService;

    @GetMapping({"/views/w_ja990j", "/views/codemanagement/w_ja990j"})
    public String view(@AuthenticationPrincipal UserPrincipal principal,
                       @RequestParam(required = false) String corpGr,
                       @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr,
                       Model model) {
        String resolvedCorpGr = resolveCorpGr(principal, corpGr, savedCorpGr);
        String workDate = workDateService.getWorkDateOrDefault(resolvedCorpGr);
        String yyyy = (workDate != null && workDate.length() >= 4) ? workDate.substring(0, 4) : String.valueOf(LocalDate.now().getYear());
        var menu = menuService.getMenuByPgmId("W_JA990J");
        model.addAttribute("corpGr", resolvedCorpGr);
        model.addAttribute("workDate", workDate);
        model.addAttribute("yyyy", yyyy);
        model.addAttribute("fullpgm2", menu == null ? "공휴일 관리" : menu.getFullpgm2());
        return "views/codemanagement/w_ja990j";
    }

    @GetMapping("/api/codemanagement/ja990j/list")
    @ResponseBody
    public List<Ja990jDto> list(@AuthenticationPrincipal UserPrincipal principal,
                                @RequestParam(required = false) String corpGr,
                                @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr,
                                @RequestParam(defaultValue = "KR") String nationCd) {
        return service.getList(resolveCorpGr(principal, corpGr, savedCorpGr), nationCd);
    }

    @PostMapping("/api/codemanagement/ja990j/save")
    @ResponseBody
    public Map<String, Object> save(@AuthenticationPrincipal UserPrincipal principal,
                                    @RequestParam(required = false) String corpGr,
                                    @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr,
                                    @RequestParam(defaultValue = "KR") String nationCd,
                                    @RequestBody List<Ja990jDto> rows) {
        resolveCorpGr(principal, corpGr, savedCorpGr);
        int count = service.save(nationCd, rows);
        return Map.of("success", true, "count", count, "message", "저장되었습니다.");
    }

    @GetMapping("/api/codemanagement/ja990j/popup-list")
    @ResponseBody
    public List<Ja990jDto> popupList(@AuthenticationPrincipal UserPrincipal principal,
                                     @RequestParam(required = false) String corpGr,
                                     @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr,
                                     @RequestParam(defaultValue = "KR") String nationCd,
                                     @RequestParam String yyyy) {
        resolveCorpGr(principal, corpGr, savedCorpGr);
        return service.getYearList(nationCd, yyyy);
    }

    @PostMapping("/api/codemanagement/ja990j/generate")
    @ResponseBody
    public Map<String, Object> generate(@AuthenticationPrincipal UserPrincipal principal,
                                        @RequestParam(required = false) String corpGr,
                                        @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr,
                                        @RequestParam(defaultValue = "KR") String nationCd,
                                        @RequestParam String yyyy) {
        resolveCorpGr(principal, corpGr, savedCorpGr);
        return service.generateHolidays(nationCd, yyyy);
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
