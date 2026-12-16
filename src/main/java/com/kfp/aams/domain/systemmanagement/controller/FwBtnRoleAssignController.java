package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.domain.systemmanagement.dto.FwBtnRoleAssignMenuDto;
import com.kfp.aams.domain.systemmanagement.dto.FwBtnRoleAssignRoleDto;
import com.kfp.aams.domain.systemmanagement.service.FwBtnRoleAssignService;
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
public class FwBtnRoleAssignController {

    private final FwBtnRoleAssignService fwBtnRoleAssignService;
    private final MenuService menuService;

    @GetMapping({ "/views/fw_w_btn_role_assign", "/views/systemmanagement/fw_w_btn_role_assign" })
    public String view(Model model) {
        MenuDto menu = menuService.getMenuByPgmId("FW_W_BTN_ROLE_ASSIGN");
        if (menu != null) {
            model.addAttribute("fullpgm2", menu.getFullpgm2());
        } else {
            model.addAttribute("fullpgm2", "사무관리 > 시스템관리 > 프로그램별 버튼권한등록 [FW_W_BTN_ROLE_ASSIGN]");
        }
        return "views/systemmanagement/fw_w_btn_role_assign";
    }

    @GetMapping("/api/systemmanagement/fw-btn-role-assign/menus")
    @ResponseBody
    public ResponseEntity<List<FwBtnRoleAssignMenuDto>> menus(@RequestParam(required = false) String sysId) {
        return ResponseEntity.ok(fwBtnRoleAssignService.getFullMenuTree(sysId));
    }

    @GetMapping("/api/systemmanagement/fw-btn-role-assign/roles")
    @ResponseBody
    public ResponseEntity<List<FwBtnRoleAssignRoleDto>> roles(
            @RequestParam(required = false) String sysId,
            @RequestParam(required = false) String pgmNo) {
        return ResponseEntity.ok(fwBtnRoleAssignService.getRoleBtnAuthList(sysId, pgmNo));
    }

    @PostMapping("/api/systemmanagement/fw-btn-role-assign/save")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> save(
            @RequestParam(required = false) String sysId,
            @RequestBody FwBtnRoleAssignService.SaveRequest request) {
        return ResponseEntity.ok(fwBtnRoleAssignService.saveBtnRoleAuth(sysId, request));
    }
}
