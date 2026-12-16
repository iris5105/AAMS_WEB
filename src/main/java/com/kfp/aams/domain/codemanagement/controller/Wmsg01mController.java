package com.kfp.aams.domain.codemanagement.controller;

import com.kfp.aams.domain.codemanagement.dto.Wmsg01mDto;
import com.kfp.aams.domain.codemanagement.service.Wmsg01mService;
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
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequiredArgsConstructor
public class Wmsg01mController {
    private final Wmsg01mService service;
    private final MenuService menuService;

    @GetMapping({
        "/views/w_wmsg01m_manage",
        "/views/codemanagement/w_wmsg01m_manage",
        "/views/systemmanagement/w_wmsg01m_manage"
    })
    public String view(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        var menu = menuService.getMenuByPgmId("W_WMSG01M_MANAGE");
        model.addAttribute("fullpgm2", menu == null ? "에러메세지 관리" : menu.getFullpgm2());
        return "views/codemanagement/w_wmsg01m_manage";
    }

    @GetMapping("/api/codemanagement/wmsg01m/list")
    @ResponseBody
    public List<Wmsg01mDto> list(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return service.getList();
    }

    @PostMapping("/api/codemanagement/wmsg01m/save")
    @ResponseBody
    public Map<String, Object> save(@AuthenticationPrincipal UserPrincipal principal,
                                    @RequestBody List<Wmsg01mDto> rows) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        int count = service.save(rows);
        return Map.of("success", true, "count", count, "message", "저장되었습니다.");
    }
}
