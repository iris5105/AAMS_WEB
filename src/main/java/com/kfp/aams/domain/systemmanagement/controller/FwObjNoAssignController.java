package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.domain.systemmanagement.dto.FwObjNoDto;
import com.kfp.aams.domain.systemmanagement.dto.FwPgmMstDto;
import com.kfp.aams.domain.systemmanagement.service.FwObjNoAssignService;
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
public class FwObjNoAssignController {
    private final FwObjNoAssignService service;
    private final MenuService menuService;

    @GetMapping({
        "/views/w_fw_obj_no_assign",
        "/views/systemmanagement/w_fw_obj_no_assign"
    })
    public String view(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        var menu = menuService.getMenuByPgmId("W_FW_OBJ_NO_ASSIGN");
        model.addAttribute("fullpgm2", menu == null ? "화면번호 등록" : menu.getFullpgm2());
        return "views/systemmanagement/w_fw_obj_no_assign";
    }

    @GetMapping("/api/systemmanagement/fw-obj-no/tree")
    @ResponseBody
    public List<FwPgmMstDto> tree(@AuthenticationPrincipal UserPrincipal principal,
                                  @RequestParam(value = "sysId", defaultValue = "SY") String sysId) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return service.getMenuTree(sysId);
    }

    @GetMapping("/api/systemmanagement/fw-obj-no/list")
    @ResponseBody
    public List<FwObjNoDto> list(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return service.getObjNoList();
    }

    @PostMapping("/api/systemmanagement/fw-obj-no/assign")
    @ResponseBody
    public Map<String, Object> assign(@AuthenticationPrincipal UserPrincipal principal,
                                      @RequestBody Map<String, Object> payload) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        String sysId = payload.get("sysId") != null ? payload.get("sysId").toString() : "SY";
        String pgmGo = payload.get("pgmGo") != null ? payload.get("pgmGo").toString() : "";
        String pgmId = payload.get("pgmId") != null ? payload.get("pgmId").toString() : "";
        String pgmNo = payload.get("pgmNo") != null ? payload.get("pgmNo").toString() : "";
        boolean assign = Boolean.TRUE.equals(payload.get("assign"))
                || "true".equalsIgnoreCase(String.valueOf(payload.get("assign")));

        service.assignObjNo(sysId, pgmGo, pgmId, pgmNo, assign);
        return Map.of("success", true, "message", assign ? "화면번호가 지정되었습니다." : "화면번호 지정이 해제되었습니다.");
    }
}
