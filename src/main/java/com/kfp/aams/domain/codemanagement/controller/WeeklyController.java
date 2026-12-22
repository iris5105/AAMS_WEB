package com.kfp.aams.domain.codemanagement.controller;

import com.kfp.aams.domain.codemanagement.dto.WeeklyDto;
import com.kfp.aams.domain.codemanagement.service.WeeklyService;
import com.kfp.aams.common.service.ButtonAuthService;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;
import jakarta.servlet.http.HttpSession;

@Controller
@RequiredArgsConstructor
public class WeeklyController {
    private final WeeklyService service;
    private final MenuService menuService;
    private final ButtonAuthService buttonAuthService;

    @GetMapping({"/views/w_weekly", "/views/codemanagement/w_weekly"})
    public String view(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        requirePrincipal(principal);
        var menu = menuService.getMenuByPgmId("W_WEEKLY");
        model.addAttribute("fullpgm2", menu == null ? "주간업무" : menu.getFullpgm2());
        model.addAttribute("ymd", service.initialDate());
        model.addAttribute("weeklyUserNm", principal.getUserNm());
        model.addAttribute("weeklyCorpGr", principal.getCorpGr());
        model.addAttribute("corpGr", principal.getCorpGr());
        model.addAttribute("weeklyToday", service.currentDate());
        return "views/codemanagement/w_weekly";
    }

    @GetMapping("/api/codemanagement/weekly/list")
    @ResponseBody
    public List<WeeklyDto> list(@AuthenticationPrincipal UserPrincipal principal,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ymd) {
        requirePrincipal(principal);
        return service.list(principal.getCorpGr(), ymd, principal.getUserNm());
    }

    @GetMapping("/api/codemanagement/weekly/search")
    @ResponseBody
    public List<WeeklyDto> search(@AuthenticationPrincipal UserPrincipal principal, @RequestParam String keyword) {
        requirePrincipal(principal);
        if (keyword == null || keyword.isBlank() || keyword.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "검색어를 확인하세요.");
        }
        return service.search(principal.getCorpGr(), keyword.trim(), principal.getUserNm());
    }

    @PostMapping("/api/codemanagement/weekly/save")
    @ResponseBody
    public Map<String, Object> save(@AuthenticationPrincipal UserPrincipal principal, @RequestBody List<WeeklyDto> rows,
                                    @RequestParam("ymd") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ymd,
                                    HttpSession session) {
        requirePrincipal(principal);
        var menu = menuService.getMenuByPgmId("W_WEEKLY");
        if (!"Y".equalsIgnoreCase(principal.getAdminYn())) {
            if (menu == null || menu.getPgmNo() == null || menu.getPgmNo().isBlank())
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "프로그램 권한을 확인할 수 없습니다.");
            var auth = buttonAuthService.getButtonAuth(principal.getUserId(), principal.getCorpGr(),
                    principal.getAdminYn(), principal.getUserNm(), menu.getPgmNo());
            if (auth == null || !auth.isCommBtnAuthYn() || !auth.isUpdateAuthYn()
                    || (rows != null && rows.stream().anyMatch(r -> "C".equals(r.getRowStatus())) && !auth.isInputAuthYn())
                    || (rows != null && rows.stream().anyMatch(r -> "D".equals(r.getRowStatus())) && !auth.isDeleteAuthYn()))
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "저장 권한이 없습니다.");
        }
        try {
            return Map.of("success", true, "count", service.save(principal.getCorpGr(), principal.getUserNm(), rows, ymd, session));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        }
    }

    private void requirePrincipal(UserPrincipal principal) {
        if (principal == null || principal.getCorpGr() == null || principal.getCorpGr().isBlank()
                || principal.getUserNm() == null || principal.getUserNm().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "사용자 정보가 없습니다.");
        }
    }
}
