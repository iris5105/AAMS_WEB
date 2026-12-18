package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.systemmanagement.service.Mon2TaskService;
import com.kfp.aams.menu.dto.MenuDto;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 회사별 일정보기 화면 (W_MON2TASK / 9552)
 */
@Controller
@RequiredArgsConstructor
public class Mon2TaskController {

    private final Mon2TaskService mon2TaskService;
    private final WorkDateService workDateService;
    private final MenuService menuService;

    @GetMapping({ "/views/w_mon2task", "/views/systemmanagement/w_mon2task" })
    public String view(@AuthenticationPrincipal Object principalObj, Model model) {
        MenuDto menu = menuService.getMenuByPgmId("W_MON2TASK");
        if (menu != null) {
            model.addAttribute("fullpgm2", menu.getFullpgm2());
        } else {
            model.addAttribute("fullpgm2", "사무관리 > 시스템관리 > 일정 및 공지관리 > 9552 회사별 일정보기 [W_MON2TASK]");
        }

        UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
        String corpGr = principal != null ? principal.getCorpGr() : null;
        String workDate = (corpGr != null && !corpGr.isBlank())
                ? workDateService.getWorkDateOrDefault(corpGr)
                : "";
        String defaultYm = (workDate != null && workDate.length() >= 7)
                ? workDate.substring(0, 7)
                : YearMonth.now().toString();
        model.addAttribute("defaultYm", defaultYm);
        return "views/systemmanagement/w_mon2task";
    }

    @GetMapping("/api/systemmanagement/w-mon2task/data")
    @ResponseBody
    public ResponseEntity<?> data(
            @RequestParam(name = "corpGr", required = false) String corpGr,
            @RequestParam(name = "ym", required = false) String ym,
            @AuthenticationPrincipal Object principalObj) {
        try {
            UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
            return ResponseEntity.ok(mon2TaskService.getMonthlyData(corpGr, ym, principal));
        } catch (AccessDeniedException ade) {
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("success", false);
            err.put("message", ade.getMessage());
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(err);
        }
    }
}
