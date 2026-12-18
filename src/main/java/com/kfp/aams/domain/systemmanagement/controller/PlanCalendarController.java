package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.domain.systemmanagement.dto.PlanCalendarDto;
import com.kfp.aams.domain.systemmanagement.service.PlanCalendarService;
import com.kfp.aams.menu.dto.MenuDto;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import java.time.Year;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 달력관리 화면 (W_PLAN4CALENDAR / 9531)
 */
@Controller
@RequiredArgsConstructor
public class PlanCalendarController {

    private final PlanCalendarService planCalendarService;
    private final MenuService menuService;

    @GetMapping({ "/views/w_plan4calendar", "/views/systemmanagement/w_plan4calendar" })
    public String view(Model model) {
        MenuDto menu = menuService.getMenuByPgmId("W_PLAN4CALENDAR");
        if (menu != null) {
            model.addAttribute("fullpgm2", menu.getFullpgm2());
        } else {
            model.addAttribute("fullpgm2", "사무관리 > 시스템관리 > 일정 및 공지관리 > 9531 달력관리 [W_PLAN4CALENDAR]");
        }
        model.addAttribute("defaultYyyy", String.valueOf(Year.now().getValue()));
        return "views/systemmanagement/w_plan4calendar";
    }

    @GetMapping("/api/systemmanagement/w-plan4calendar/list")
    @ResponseBody
    public ResponseEntity<List<PlanCalendarDto>> list(@RequestParam(name = "yyyy", required = false) String yyyy) {
        return ResponseEntity.ok(planCalendarService.getCalendarList(yyyy));
    }

    @PostMapping("/api/systemmanagement/w-plan4calendar/generate")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> generate(
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal Object principalObj) {
        String userId = (principalObj instanceof UserPrincipal up && up.getUserId() != null)
                ? up.getUserId()
                : "SYSTEM";
        return ResponseEntity.ok(planCalendarService.generateYearDraft(body.get("yyyy"), userId));
    }

    @PostMapping("/api/systemmanagement/w-plan4calendar/save")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> save(
            @RequestBody List<PlanCalendarDto> rows,
            @AuthenticationPrincipal Object principalObj) {
        String userId = (principalObj instanceof UserPrincipal up && up.getUserId() != null)
                ? up.getUserId()
                : "SYSTEM";
        return ResponseEntity.ok(planCalendarService.saveCalendarRows(rows, userId));
    }

    @PostMapping("/api/systemmanagement/w-plan4calendar/sync-szx0hl")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> syncSzx0hl(
            @RequestParam(name = "yyyy") String yyyy,
            @RequestBody(required = false) List<PlanCalendarDto> rows) {
        return ResponseEntity.ok(planCalendarService.syncToSzx0hl(yyyy, rows));
    }
}
