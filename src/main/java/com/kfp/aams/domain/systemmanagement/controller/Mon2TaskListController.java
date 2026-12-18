package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.domain.systemmanagement.dto.Mon2TaskWeekDto;
import com.kfp.aams.domain.systemmanagement.service.Mon2TaskListService;
import com.kfp.aams.menu.dto.MenuDto;
import com.kfp.aams.menu.service.MenuService;
import java.time.YearMonth;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 월별업무공지 화면 (W_MON2TASKLIIST / 9511)
 */
@Controller
@RequiredArgsConstructor
public class Mon2TaskListController {

    private final Mon2TaskListService mon2TaskListService;
    private final MenuService menuService;

    @GetMapping({
        "/views/w_mon2taskliist",
        "/views/systemmanagement/w_mon2taskliist",
        "/views/w_mon2tasklist",
        "/views/systemmanagement/w_mon2tasklist"
    })
    public String view(Model model) {
        MenuDto menu = menuService.getMenuByPgmId("W_MON2TASKLIIST");
        if (menu != null) {
            model.addAttribute("fullpgm2", menu.getFullpgm2());
        } else {
            model.addAttribute("fullpgm2", "사무관리 > 시스템관리 > 일정 및 공지관리 > 9511 월별업무공지 [W_MON2TASKLIIST]");
        }
        model.addAttribute("defaultYm", YearMonth.now().toString()); // YYYY-MM
        return "views/systemmanagement/w_mon2taskliist";
    }

    @GetMapping("/api/systemmanagement/w-mon2taskliist/list")
    @ResponseBody
    public ResponseEntity<List<Mon2TaskWeekDto>> list(@RequestParam(name = "ym", required = false) String ym) {
        return ResponseEntity.ok(mon2TaskListService.getMonthlyCalendar(ym));
    }
}
