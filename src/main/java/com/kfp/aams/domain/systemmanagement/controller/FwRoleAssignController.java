package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.domain.systemmanagement.dto.FwRoleMstDto;
import com.kfp.aams.domain.systemmanagement.service.FwRoleAssignService;
import com.kfp.aams.menu.dto.MenuDto;
import com.kfp.aams.menu.service.MenuService;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequiredArgsConstructor
public class FwRoleAssignController {

    private final FwRoleAssignService fwRoleAssignService;
    private final MenuService menuService;

    @GetMapping({ "/views/fw_w_role_assign", "/views/systemmanagement/fw_w_role_assign" })
    public String view(Model model) {
        MenuDto menu = menuService.getMenuByPgmId("FW_W_ROLE_ASSIGN");
        if (menu != null) {
            model.addAttribute("fullpgm2", menu.getFullpgm2());
        } else {
            model.addAttribute("fullpgm2", "사무관리 > 시스템관리 > 9307 권한별 멤버 및 프로그램 등록 [FW_W_ROLE_ASSIGN]");
        }
        return "views/systemmanagement/fw_w_role_assign";
    }

    @GetMapping("/api/systemmanagement/fw-role-assign/init")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> init(@RequestParam(required = false) String sysId) {
        return ResponseEntity.ok(fwRoleAssignService.getInitMeta(sysId));
    }

    @GetMapping("/api/systemmanagement/fw-role-assign/roles")
    @ResponseBody
    public ResponseEntity<List<FwRoleMstDto>> roles(
            @RequestParam(required = false) String sysId,
            @RequestParam(required = false) String pgmLv2) {
        return ResponseEntity.ok(fwRoleAssignService.getRoleMstList(sysId, pgmLv2));
    }

    @GetMapping("/api/systemmanagement/fw-role-assign/detail")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> detail(
            @RequestParam(required = false) String sysId,
            @RequestParam(required = false) String roleNo) {
        return ResponseEntity.ok(fwRoleAssignService.getRoleDetail(sysId, roleNo));
    }

    @PostMapping("/api/systemmanagement/fw-role-assign/save")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> save(
            @RequestParam(required = false) String sysId,
            @RequestBody FwRoleAssignService.SaveRequest request) {
        return ResponseEntity.ok(fwRoleAssignService.saveAll(sysId, request));
    }

    @DeleteMapping("/api/systemmanagement/fw-role-assign/role")
    @ResponseBody
    public ResponseEntity<Void> deleteRole(
            @RequestParam(required = false) String sysId,
            @RequestParam String roleNo) {
        fwRoleAssignService.deleteRole(sysId, roleNo);
        return ResponseEntity.ok().build();
    }
}
