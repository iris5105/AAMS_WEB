package com.kfp.aams.domain.codemanagement.controller;

import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequiredArgsConstructor
public class WeeklyReportController {
    private final MenuService menuService;

    @GetMapping({"/views/w_weekly_report", "/views/codemanagement/w_weekly_report"})
    public String view(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        if (principal == null || !StringUtils.hasText(principal.getUserId())
                || !StringUtils.hasText(principal.getCorpGr())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "사용자 정보가 없습니다.");
        }

        var menu = menuService.getMenuByPgmId("W_WEEKLY_REPORT");
        model.addAttribute("fullpgm2", menu != null && StringUtils.hasText(menu.getFullpgm2())
                ? menu.getFullpgm2() : "주간업무일지 출력");
        model.addAttribute("corpGr", principal.getCorpGr());
        model.addAttribute("weeklyReportUserId", principal.getUserId());
        return "views/codemanagement/w_weekly_report";
    }
}
