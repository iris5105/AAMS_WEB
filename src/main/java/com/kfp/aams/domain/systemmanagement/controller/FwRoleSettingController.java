package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.domain.systemmanagement.dto.FwRoleSettingDto;
import com.kfp.aams.domain.systemmanagement.service.FwRoleSettingService;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequiredArgsConstructor
public class FwRoleSettingController {
    private final FwRoleSettingService service;
    private final MenuService menuService;

    @GetMapping({
        "/views/fw_w_role_setting",
        "/views/systemmanagement/fw_w_role_setting"
    })
    public String view(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        var menu = menuService.getMenuByPgmId("FW_W_ROLE_SETTING");
        model.addAttribute("fullpgm2", menu == null ? "권한 멤버유형 등록" : menu.getFullpgm2());
        return "views/systemmanagement/fw_w_role_setting";
    }

    @GetMapping("/api/systemmanagement/fw-role-setting/list")
    @ResponseBody
    public List<FwRoleSettingDto> list(@AuthenticationPrincipal UserPrincipal principal,
                                       @RequestParam(value = "sysId", defaultValue = "SY") String sysId) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return service.getList(sysId);
    }

    @PostMapping("/api/systemmanagement/fw-role-setting/save")
    @ResponseBody
    public Map<String, Object> save(@AuthenticationPrincipal UserPrincipal principal,
                                    @RequestBody FwRoleSettingDto dto) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        FwRoleSettingDto saved = service.saveOne(dto);
        return Map.of("success", true, "data", saved, "message", "저장되었습니다.");
    }

    @PostMapping("/api/systemmanagement/fw-role-setting/delete")
    @ResponseBody
    public Map<String, Object> delete(@AuthenticationPrincipal UserPrincipal principal,
                                      @RequestBody Map<String, String> payload) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        String sysId = payload != null ? payload.get("sysId") : "SY";
        String roleCatNo = payload != null ? payload.get("roleCatNo") : "";
        service.delete(sysId, roleCatNo);
        return Map.of("success", true, "message", "삭제되었습니다.");
    }

    @PostMapping("/api/systemmanagement/fw-role-setting/preview-sql")
    @ResponseBody
    public Map<String, Object> previewSql(@AuthenticationPrincipal UserPrincipal principal,
                                          @RequestBody Map<String, String> payload) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        String sql = payload != null ? payload.get("sql") : "";
        return service.previewSql(sql);
    }
}
