package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.domain.systemmanagement.dto.FwUserMstCorpDto;
import com.kfp.aams.domain.systemmanagement.dto.FwUserMstManageDto;
import com.kfp.aams.domain.systemmanagement.service.FwUserMstManageService;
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
public class FwUserMstManageController {
    private final FwUserMstManageService service;
    private final MenuService menuService;

    @GetMapping({
        "/views/w_fw_user_mst",
        "/views/systemmanagement/w_fw_user_mst"
    })
    public String view(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        var menu = menuService.getMenuByPgmId("W_FW_USER_MST");
        model.addAttribute("fullpgm2", menu == null ? "사용자 관리" : menu.getFullpgm2());
        return "views/systemmanagement/w_fw_user_mst";
    }

    @GetMapping("/api/systemmanagement/fw-user-mst/corps")
    @ResponseBody
    public List<FwUserMstCorpDto> corps(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        boolean isAamsAdmin = "2200".equals(principal.getCorpGr());
        return service.getCorpList(principal.getCorpGr(), isAamsAdmin);
    }

    @GetMapping("/api/systemmanagement/fw-user-mst/users")
    @ResponseBody
    public List<FwUserMstManageDto> users(@AuthenticationPrincipal UserPrincipal principal,
                                           @RequestParam("corpGr") String corpGr) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return service.getUserList(corpGr);
    }

    @PostMapping("/api/systemmanagement/fw-user-mst/save")
    @ResponseBody
    public Map<String, Object> save(@AuthenticationPrincipal UserPrincipal principal,
                                    @RequestBody List<FwUserMstManageDto> rows) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        int count = service.save(rows);
        return Map.of("success", true, "count", count, "message", "저장되었습니다.");
    }
}
