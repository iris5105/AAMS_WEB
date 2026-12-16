package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.domain.systemmanagement.dto.FwRoleMstDto;
import com.kfp.aams.domain.systemmanagement.service.FwBtnAssignService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequiredArgsConstructor
public class FwBtnAssignController {

    private final FwBtnAssignService fwBtnAssignService;
    private final MenuService menuService;

    @GetMapping({ "/views/fw_w_btn_assign", "/views/systemmanagement/fw_w_btn_assign" })
    public String view(Model model) {
        MenuDto menu = menuService.getMenuByPgmId("FW_W_BTN_ASSIGN");
        if (menu != null) {
            model.addAttribute("fullpgm2", menu.getFullpgm2());
        } else {
            model.addAttribute("fullpgm2", "사무관리 > 시스템관리 > 9308 공통버튼권한등록 [FW_W_BTN_ASSIGN]");
        }
        return "views/systemmanagement/fw_w_btn_assign";
    }

    @GetMapping("/api/systemmanagement/fw-btn-assign/init")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> init(@RequestParam(required = false) String sysId) {
        return ResponseEntity.ok(fwBtnAssignService.getInitMeta(sysId));
    }

    @GetMapping("/api/systemmanagement/fw-btn-assign/roles")
    @ResponseBody
    public ResponseEntity<List<FwRoleMstDto>> roles(
            @RequestParam(required = false) String sysId,
            @RequestParam(required = false) String pgmLv2) {
        return ResponseEntity.ok(fwBtnAssignService.getRoleMstList(sysId, pgmLv2));
    }

    @GetMapping("/api/systemmanagement/fw-btn-assign/detail")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> detail(
            @RequestParam(required = false) String sysId,
            @RequestParam(required = false) String roleNo) {
        return ResponseEntity.ok(fwBtnAssignService.getRoleDetail(sysId, roleNo));
    }

    @PostMapping("/api/systemmanagement/fw-btn-assign/save")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> save(
            @RequestParam(required = false) String sysId,
            @RequestBody FwBtnAssignService.SaveRequest request) {
        return ResponseEntity.ok(fwBtnAssignService.saveBtnAuth(sysId, request));
    }
}
