package com.kfp.aams.domain.codemanagement.controller;

import com.kfp.aams.domain.codemanagement.dto.WdddwctlManageDto;
import com.kfp.aams.domain.codemanagement.service.WdddwctlManageService;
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
public class WdddwctlManageController {
    private final WdddwctlManageService service;
    private final MenuService menuService;

    @GetMapping({
        "/views/w_wdddwctl_manage",
        "/views/codemanagement/w_wdddwctl_manage",
        "/views/systemmanagement/w_wdddwctl_manage"
    })
    public String view(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        var menu = menuService.getMenuByPgmId("W_WDDDWCTL_MANAGE");
        model.addAttribute("fullpgm2", menu == null ? "DDDW SQL 관리" : menu.getFullpgm2());
        return "views/codemanagement/w_wdddwctl_manage";
    }

    @GetMapping("/api/codemanagement/wdddwctl/list")
    @ResponseBody
    public List<WdddwctlManageDto> list(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return service.getList();
    }

    @PostMapping("/api/codemanagement/wdddwctl/save")
    @ResponseBody
    public Map<String, Object> save(@AuthenticationPrincipal UserPrincipal principal,
                                    @RequestBody List<WdddwctlManageDto> rows) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        int count = service.save(rows);
        return Map.of("success", true, "count", count, "message", "저장되었습니다.");
    }

    @PostMapping("/api/codemanagement/wdddwctl/validate-sql")
    @ResponseBody
    public Map<String, Object> validateSql(@AuthenticationPrincipal UserPrincipal principal,
                                           @RequestBody Map<String, String> body) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        String sqlColumns = body != null ? body.get("sqlColumns") : null;
        String sqlTables = body != null ? body.get("sqlTables") : null;
        String sqlWhere = body != null ? body.get("sqlWhere") : null;
        String builtSql = service.buildDddwSql(sqlColumns, sqlTables, sqlWhere);
        String err = service.validateDddwSql(sqlColumns, sqlTables, sqlWhere);
        if (err == null) {
            return Map.of("valid", true, "message", "유효한 SELECT SQL입니다.", "sql", builtSql);
        }
        return Map.of("valid", false, "message", err, "sql", builtSql);
    }
}
