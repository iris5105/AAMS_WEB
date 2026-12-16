package com.kfp.aams.domain.codemanagement.controller;

import com.kfp.aams.domain.codemanagement.dto.AdminIndexDto;
import com.kfp.aams.domain.codemanagement.service.AdminIndexService;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequiredArgsConstructor
public class AdminIndexController {
    private final AdminIndexService service;
    private final MenuService menuService;

    @GetMapping({
        "/views/w_admin_index",
        "/views/codemanagement/w_admin_index",
        "/views/systemmanagement/w_admin_index",
        "/views/dba/w_admin_index"
    })
    public String view(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        var menu = menuService.getMenuByPgmId("W_ADMIN_INDEX");
        model.addAttribute("fullpgm2", menu == null ? "INDEX LAYOUT 관리" : menu.getFullpgm2());
        model.addAttribute("defaultOwner", service.getCurrentUser());
        return "views/codemanagement/w_admin_index";
    }

    @GetMapping("/api/codemanagement/admin-index/list")
    @ResponseBody
    public List<AdminIndexDto> list(@AuthenticationPrincipal UserPrincipal principal,
                                    @RequestParam(required = false) String tableName) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return service.getIndexList(tableName);
    }
}
