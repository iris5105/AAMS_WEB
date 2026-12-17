package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.domain.systemmanagement.dto.Wlog01mLogTableDto;
import com.kfp.aams.domain.systemmanagement.service.Wlog01mLogTableService;
import com.kfp.aams.menu.dto.MenuDto;
import com.kfp.aams.menu.service.MenuService;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * LOG 테이블 관리 화면 (W_WLOG01M_LOG_TABLE / 9315)
 */
@Controller
@RequiredArgsConstructor
public class Wlog01mLogTableController {

    private final Wlog01mLogTableService logTableService;
    private final MenuService menuService;

    @GetMapping({ "/views/w_wlog01m_log_table", "/views/systemmanagement/w_wlog01m_log_table", "/views/sys/w_wlog01m_log_table" })
    public String view(Model model) {
        MenuDto menu = menuService.getMenuByPgmId("W_WLOG01M_LOG_TABLE");
        if (menu != null) {
            model.addAttribute("fullpgm2", menu.getFullpgm2());
        } else {
            model.addAttribute("fullpgm2", "사무관리 > 시스템관리 > 프로그램(권한) 관리 및 시스템정보 > 9315 LOG 테이블 관리 [W_WLOG01M_LOG_TABLE]");
        }
        return "views/systemmanagement/w_wlog01m_log_table";
    }

    @GetMapping("/api/systemmanagement/wlog01m/list")
    @ResponseBody
    public ResponseEntity<List<Wlog01mLogTableDto>> list() {
        return ResponseEntity.ok(logTableService.getList());
    }

    @GetMapping("/api/systemmanagement/wlog01m/user-tables")
    @ResponseBody
    public ResponseEntity<List<Wlog01mLogTableDto>> userTables() {
        return ResponseEntity.ok(logTableService.getUserTables());
    }

    @PostMapping("/api/systemmanagement/wlog01m/save")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> save(@RequestBody List<Wlog01mLogTableDto> rows) {
        return ResponseEntity.ok(logTableService.saveAll(rows));
    }
}
