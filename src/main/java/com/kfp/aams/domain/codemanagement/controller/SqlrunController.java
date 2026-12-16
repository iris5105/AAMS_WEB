package com.kfp.aams.domain.codemanagement.controller;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.codemanagement.dto.SqlrunDto;
import com.kfp.aams.domain.codemanagement.service.SqlrunService;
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
public class SqlrunController {
    private final SqlrunService service;
    private final MenuService menuService;
    private final WorkDateService workDateService;

    @GetMapping({
        "/views/w_sqlrun",
        "/views/codemanagement/w_sqlrun",
        "/views/systemmanagement/w_sqlrun",
        "/views/dba/w_sqlrun"
    })
    public String view(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        var menu = menuService.getMenuByPgmId("W_SQLRUN");
        model.addAttribute("fullpgm2", menu == null ? "SQL문 실행" : menu.getFullpgm2());
        String workDate = workDateService.getWorkDateOrDefault(principal.getCorpGr());
        model.addAttribute("workDate", workDate != null ? workDate : "");
        return "views/codemanagement/w_sqlrun";
    }

    @GetMapping("/api/codemanagement/sqlrun/list")
    @ResponseBody
    public List<SqlrunDto> list(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return service.getList();
    }

    @GetMapping("/api/codemanagement/sqlrun/new-key")
    @ResponseBody
    public Map<String, String> newKey(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return Map.of("sqlKey", service.generateSqlKey());
    }

    @GetMapping("/api/codemanagement/sqlrun/pk-columns")
    @ResponseBody
    public Map<String, String> pkColumns(@AuthenticationPrincipal UserPrincipal principal,
                                         @RequestParam("tableName") String tableName) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return Map.of("keyColumn", service.getPkColumns(tableName));
    }

    @PostMapping("/api/codemanagement/sqlrun/save")
    @ResponseBody
    public Map<String, Object> save(@AuthenticationPrincipal UserPrincipal principal,
                                    @RequestBody List<SqlrunDto> rows) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        int count = service.save(rows);
        return Map.of("success", true, "count", count, "message", "저장되었습니다.");
    }

    @PostMapping("/api/codemanagement/sqlrun/execute")
    @ResponseBody
    public Map<String, Object> execute(@AuthenticationPrincipal UserPrincipal principal,
                                       @RequestBody Map<String, String> payload) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        String sql = payload != null ? payload.get("sql") : "";
        String titleTable = payload != null ? payload.get("titleTable") : "";
        String ddlSyntax = payload != null ? payload.get("ddlSyntax") : "";
        String corpGr = payload != null && payload.get("corpGr") != null && !payload.get("corpGr").isBlank()
                ? payload.get("corpGr")
                : principal.getCorpGr();
        String workDate = payload != null && payload.get("workDate") != null && !payload.get("workDate").isBlank()
                ? payload.get("workDate")
                : workDateService.getWorkDateOrDefault(corpGr);
        return service.executeSql(sql, titleTable, ddlSyntax, corpGr, workDate);
    }
}
