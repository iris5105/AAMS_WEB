package com.kfp.aams.domain.codemanagement.controller;

import com.kfp.aams.domain.codemanagement.dto.Wdcs01mDto;
import com.kfp.aams.domain.codemanagement.service.Wdcs01mService;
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
public class Wdcs01mController {
    private final Wdcs01mService service;
    private final MenuService menuService;

    @GetMapping({
        "/views/w_wdcs01m_manage",
        "/views/codemanagement/w_wdcs01m_manage",
        "/views/systemmanagement/w_wdcs01m_manage"
    })
    public String view(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        var menu = menuService.getMenuByPgmId("W_WDCS01M_MANAGE");
        model.addAttribute("fullpgm2", menu == null ? "주석/버튼 SQL 관리" : menu.getFullpgm2());
        return "views/codemanagement/w_wdcs01m_manage";
    }

    @GetMapping("/api/codemanagement/wdcs01m/list")
    @ResponseBody
    public List<Wdcs01mDto> list(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return service.getList();
    }

    @PostMapping("/api/codemanagement/wdcs01m/save")
    @ResponseBody
    public Map<String, Object> save(@AuthenticationPrincipal UserPrincipal principal,
                                    @RequestBody List<Wdcs01mDto> rows) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        int count = service.save(rows);
        return Map.of("success", true, "count", count, "message", "저장되었습니다.");
    }

    @PostMapping("/api/codemanagement/wdcs01m/validate-sql")
    @ResponseBody
    public Map<String, Object> validateSql(@AuthenticationPrincipal UserPrincipal principal,
                                           @RequestBody Map<String, String> body) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        String sql = body != null ? body.get("sql") : "";
        String err = service.validateSelectSql(sql);
        if (err == null) {
            return Map.of("valid", true, "message", "유효한 SELECT SQL입니다.", "sql", sql != null ? sql : "");
        }
        return Map.of("valid", false, "message", err, "sql", sql != null ? sql : "");
    }
}
