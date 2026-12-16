package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.domain.systemmanagement.dto.FwBtnRoleAssignMenuDto;
import com.kfp.aams.domain.systemmanagement.dto.FwRoleInfoRetRoleDto;
import com.kfp.aams.domain.systemmanagement.dto.FwRoleInfoRetUserDto;
import com.kfp.aams.domain.systemmanagement.dto.FwRoleMembDto;
import com.kfp.aams.domain.systemmanagement.service.FwRoleInfoRetService;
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
public class FwRoleInfoRetController {

    private final FwRoleInfoRetService fwRoleInfoRetService;
    private final MenuService menuService;

    @GetMapping({ "/views/fw_w_role_info_ret", "/views/systemmanagement/fw_w_role_info_ret" })
    public String view(Model model) {
        MenuDto menu = menuService.getMenuByPgmId("FW_W_ROLE_INFO_RET");
        if (menu != null) {
            model.addAttribute("fullpgm2", menu.getFullpgm2());
        } else {
            model.addAttribute("fullpgm2", "사무관리 > 시스템관리 > Role 조회 [FW_W_ROLE_INFO_RET]");
        }
        return "views/systemmanagement/fw_w_role_info_ret";
    }

    @GetMapping("/api/systemmanagement/fw-role-info-ret/init")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> init(@RequestParam(required = false) String sysId) {
        return ResponseEntity.ok(fwRoleInfoRetService.getInitMeta(sysId));
    }

    @GetMapping("/api/systemmanagement/fw-role-info-ret/users")
    @ResponseBody
    public ResponseEntity<List<FwRoleInfoRetUserDto>> users(
            @RequestParam(required = false) String sysId,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String userNm) {
        return ResponseEntity.ok(fwRoleInfoRetService.getUserList(sysId, userId, userNm));
    }

    @GetMapping("/api/systemmanagement/fw-role-info-ret/user-detail")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> userDetail(
            @RequestParam(required = false) String sysId,
            @RequestParam(required = false) String corpGr,
            @RequestParam(required = false) String userId) {
        return ResponseEntity.ok(fwRoleInfoRetService.getUserRoleDetail(sysId, corpGr, userId));
    }

    @PostMapping("/api/systemmanagement/fw-role-info-ret/personal-role")
    @ResponseBody
    public ResponseEntity<Void> addPersonalRole(
            @RequestParam(required = false) String sysId,
            @RequestBody FwRoleInfoRetService.PersonalRoleRequest request) {
        fwRoleInfoRetService.addPersonalRole(sysId, request);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/api/systemmanagement/fw-role-info-ret/personal-role")
    @ResponseBody
    public ResponseEntity<Void> deletePersonalRole(
            @RequestParam(required = false) String sysId,
            @RequestParam String roleNo,
            @RequestParam String userId) {
        fwRoleInfoRetService.deletePersonalRole(sysId, roleNo, userId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/api/systemmanagement/fw-role-info-ret/full-menus")
    @ResponseBody
    public ResponseEntity<List<FwBtnRoleAssignMenuDto>> fullMenus(@RequestParam(required = false) String sysId) {
        return ResponseEntity.ok(fwRoleInfoRetService.getFullMenuTree(sysId));
    }

    @GetMapping("/api/systemmanagement/fw-role-info-ret/pgm-roles")
    @ResponseBody
    public ResponseEntity<List<FwRoleInfoRetRoleDto>> pgmRoles(
            @RequestParam(required = false) String sysId,
            @RequestParam(required = false) String pgmNo) {
        return ResponseEntity.ok(fwRoleInfoRetService.getPgmRoles(sysId, pgmNo));
    }

    @GetMapping("/api/systemmanagement/fw-role-info-ret/role-members")
    @ResponseBody
    public ResponseEntity<List<FwRoleMembDto>> roleMembers(
            @RequestParam(required = false) String sysId,
            @RequestParam(required = false) String roleNo) {
        return ResponseEntity.ok(fwRoleInfoRetService.getRoleMembers(sysId, roleNo));
    }
}
