package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.domain.systemmanagement.dto.Plan4uItemDto;
import com.kfp.aams.domain.systemmanagement.dto.Plan4uWeekDto;
import com.kfp.aams.domain.systemmanagement.service.Plan4uService;
import com.kfp.aams.menu.dto.MenuDto;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 회사일정 화면 (W_PLAN4U / 9551)
 */
@Controller
@RequiredArgsConstructor
public class Plan4uController {

    private final Plan4uService plan4uService;
    private final MenuService menuService;

    @GetMapping({ "/views/w_plan4u", "/views/systemmanagement/w_plan4u" })
    public String view(@AuthenticationPrincipal Object principalObj, Model model) {
        MenuDto menu = menuService.getMenuByPgmId("W_PLAN4U");
        if (menu != null) {
            model.addAttribute("fullpgm2", menu.getFullpgm2());
        } else {
            model.addAttribute("fullpgm2", "사무관리 > 시스템관리 > 일정 및 공지관리 > 9551 회사일정 [W_PLAN4U]");
        }
        UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
        model.addAttribute("defaultYm", YearMonth.now().toString());
        model.addAttribute("canEditPlan4u", plan4uService.isAdmin(principal));
        return "views/systemmanagement/w_plan4u";
    }

    @GetMapping("/api/systemmanagement/w-plan4u/list")
    @ResponseBody
    public ResponseEntity<?> list(
            @RequestParam(name = "ym", required = false) String ym,
            @AuthenticationPrincipal Object principalObj) {
        try {
            UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
            List<Plan4uWeekDto> rows = plan4uService.getMonthlyPlan(ym, principal);
            return ResponseEntity.ok(rows);
        } catch (AccessDeniedException ade) {
            return errorResponse(HttpStatus.FORBIDDEN, ade.getMessage());
        }
    }

    @PostMapping("/api/systemmanagement/w-plan4u/save")
    @ResponseBody
    public ResponseEntity<?> save(
            @RequestBody Plan4uItemDto dto,
            @AuthenticationPrincipal Object principalObj) {
        try {
            UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
            return ResponseEntity.ok(plan4uService.savePlanItem(dto, principal));
        } catch (AccessDeniedException ade) {
            return errorResponse(HttpStatus.FORBIDDEN, ade.getMessage());
        } catch (IllegalArgumentException iae) {
            return errorResponse(HttpStatus.BAD_REQUEST, iae.getMessage());
        }
    }

    @PostMapping("/api/systemmanagement/w-plan4u/delete")
    @ResponseBody
    public ResponseEntity<?> delete(
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal Object principalObj) {
        try {
            UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
            return ResponseEntity.ok(plan4uService.deletePlanItem(body.get("ymd"), principal));
        } catch (AccessDeniedException ade) {
            return errorResponse(HttpStatus.FORBIDDEN, ade.getMessage());
        } catch (IllegalArgumentException iae) {
            return errorResponse(HttpStatus.BAD_REQUEST, iae.getMessage());
        }
    }

    private ResponseEntity<Map<String, Object>> errorResponse(HttpStatus status, String message) {
        Map<String, Object> err = new LinkedHashMap<>();
        err.put("success", false);
        err.put("message", message != null ? message : "요청 처리 중 오류가 발생했습니다.");
        return ResponseEntity.status(status).body(err);
    }
}
