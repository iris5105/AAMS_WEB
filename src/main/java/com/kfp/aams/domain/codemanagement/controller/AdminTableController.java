package com.kfp.aams.domain.codemanagement.controller;

import com.kfp.aams.common.controller.RdReportController;
import com.kfp.aams.domain.codemanagement.dto.AdminTableColumnDto;
import com.kfp.aams.domain.codemanagement.dto.AdminTableDto;
import com.kfp.aams.domain.codemanagement.service.AdminTableJasperReportService;
import com.kfp.aams.domain.codemanagement.service.AdminTableService;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
public class AdminTableController {
    private final AdminTableService service;
    private final AdminTableJasperReportService reportService;
    private final MenuService menuService;

    @GetMapping({
        "/views/w_admin_table",
        "/views/codemanagement/w_admin_table",
        "/views/systemmanagement/w_admin_table",
        "/views/dba/w_admin_table"
    })
    public String view(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        var menu = menuService.getMenuByPgmId("W_ADMIN_TABLE");
        model.addAttribute("fullpgm2", menu == null ? "TABLE LAYOUT 관리" : menu.getFullpgm2());
        model.addAttribute("defaultOwner", service.getCurrentUser());
        return "views/codemanagement/w_admin_table";
    }

    @GetMapping("/api/codemanagement/admin-table/tables")
    @ResponseBody
    public List<AdminTableDto> tables(@AuthenticationPrincipal UserPrincipal principal,
                                      @RequestParam(required = false) String tableName,
                                      @RequestParam(required = false) String columnName,
                                      @RequestParam(required = false) String columnComments) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return service.getTableList(tableName, columnName, columnComments);
    }

    @GetMapping("/api/codemanagement/admin-table/columns")
    @ResponseBody
    public List<AdminTableColumnDto> columns(@AuthenticationPrincipal UserPrincipal principal,
                                             @RequestParam String tableName) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return service.getColumnList(tableName);
    }

    @GetMapping("/api/codemanagement/admin-table/pk-columns")
    @ResponseBody
    public List<String> pkColumns(@AuthenticationPrincipal UserPrincipal principal,
                                  @RequestParam String tableName) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return service.getPkColumns(tableName);
    }

    @GetMapping("/api/codemanagement/admin-table/sample-comment")
    @ResponseBody
    public Map<String, String> sampleComment(@AuthenticationPrincipal UserPrincipal principal,
                                             @RequestParam String columnName) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return Map.of("comments", service.getSampleColumnComment(columnName));
    }

    @GetMapping("/api/codemanagement/admin-table/report")
    public ResponseEntity<byte[]> report(@AuthenticationPrincipal UserPrincipal principal,
                                         @RequestParam("tableName") List<String> tableNames,
                                         @RequestParam AdminTableJasperReportService.Layout layout,
                                         @RequestParam(defaultValue = "html") String format) throws Exception {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        if (!"Y".equalsIgnoreCase(principal.getAdminYn())) {
            var programs = menuService.getPermittedPgmSet(principal.getUserId(), principal.getUserNm());
            if (programs == null || programs.stream().noneMatch("W_ADMIN_TABLE"::equalsIgnoreCase)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "TABLE LAYOUT 관리 권한이 필요합니다.");
            }
        }

        try {
            var result = reportService.generateReport(tableNames, format, layout);
            String disposition = "html".equalsIgnoreCase(format) ? "inline" : "attachment";
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(result.getContentType()))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            RdReportController.buildContentDisposition(disposition, result.getFilename()))
                    .body(result.getData());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }
    }

    @PostMapping("/api/codemanagement/admin-table/save")
    @ResponseBody
    public Map<String, Object> save(@AuthenticationPrincipal UserPrincipal principal,
                                    @RequestBody AdminTableSaveRequest request) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        int count = service.saveAll(
            request != null ? request.getOwner() : null,
            request != null ? request.getTables() : null,
            request != null ? request.getColumns() : null
        );
        return Map.of("success", true, "count", count, "message", "저장되었습니다.");
    }

    @Data
    public static class AdminTableSaveRequest {
        private String owner;
        private List<AdminTableDto> tables;
        private List<AdminTableColumnDto> columns;
    }
}
