package com.kfp.aams.domain.codemanagement.controller;

import com.kfp.aams.domain.codemanagement.dto.ManualDto;
import com.kfp.aams.domain.codemanagement.dto.ManualDetailDto;
import com.kfp.aams.domain.codemanagement.dto.ManualSaveRequest;
import com.kfp.aams.domain.codemanagement.service.ManualService;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequiredArgsConstructor
public class ManualController {
    private final ManualService service;
    private final MenuService menuService;
    @GetMapping({"/views/w_manual", "/views/codemanagement/w_manual"})
    public String view(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        requireUser(principal);
        var menu = menuService.getMenuByPgmId("W_MANUAL");
        boolean canDelete = hasManageAllRole(principal);
        String userNm = (principal.getUserNm() != null && !principal.getUserNm().isBlank()) ? principal.getUserNm() : principal.getUserId();
        model.addAttribute("fullpgm2", menu == null ? "업무 매뉴얼" : menu.getFullpgm2());
        model.addAttribute("manualCorpGr", principal.getCorpGr());
        model.addAttribute("manualUserId", principal.getUserId());
        model.addAttribute("manualUserNm", userNm);
        model.addAttribute("manualCanDelete", canDelete);
        return "views/codemanagement/w_manual";
    }
    @GetMapping({"/views/w_manual_report", "/views/codemanagement/w_manual_report"})
    public String viewReport(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        requireUser(principal);
        var menu = menuService.getMenuByPgmId("W_MANUAL_REPORT");
        model.addAttribute("fullpgm2", menu == null ? "업무 매뉴얼 출력" : menu.getFullpgm2());
        model.addAttribute("manualCorpGr", principal.getCorpGr());
        return "views/codemanagement/w_manual_report";
    }
    @GetMapping("/api/codemanagement/manual/master") @ResponseBody
    public List<ManualDto> master(@AuthenticationPrincipal UserPrincipal principal, @RequestParam String bun,
                                  @RequestParam(required = false) String keyword) {
        requireUser(principal); requireText(bun);
        if (keyword != null && keyword.length() > 200) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return service.master(bun, principal.getUserId(), keyword);
    }
    @GetMapping("/api/codemanagement/manual/detail") @ResponseBody
    public List<ManualDetailDto> detail(@AuthenticationPrincipal UserPrincipal principal, @RequestParam String bun,
                                        @RequestParam String bfname) {
        requireUser(principal); requireText(bun); requireText(bfname);
        return service.detail(bun, bfname);
    }
    @PostMapping("/api/codemanagement/manual/save") @ResponseBody
    public Map<String, Object> save(@AuthenticationPrincipal UserPrincipal principal, @RequestBody ManualSaveRequest request) {
        requireUser(principal);
        int count = service.save(principal.getUserId(), principal.getUserNm(), hasManageAllRole(principal), request);
        return Map.of("success", true, "count", count, "message", "저장되었습니다.");
    }
    @PostMapping("/api/codemanagement/manual/report-key") @ResponseBody
    public Map<String, Object> prepareReportKey(@AuthenticationPrincipal UserPrincipal principal,
                                                @RequestBody Map<String, Object> body) {
        requireUser(principal);
        String prevRtKey = body != null && body.get("prevRtKey") != null ? String.valueOf(body.get("prevRtKey")) : null;
        @SuppressWarnings("unchecked")
        List<String> bfnames = body != null && body.get("bfnames") instanceof List<?> list
                ? list.stream().map(v -> v == null ? "" : String.valueOf(v)).toList()
                : List.of();
        if (bfnames.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "출력할 업무를 선택하세요.");
        }
        String rtKey = service.prepareReportKey(principal.getCorpGr(), principal.getUserId(), prevRtKey, bfnames);
        return Map.of("success", true, "rtKey", rtKey);
    }
    private boolean hasManageAllRole(UserPrincipal principal) {
        if ("Y".equalsIgnoreCase(principal.getAdminYn()) || "Y".equalsIgnoreCase(principal.getManagerYn())) {
            return true;
        }
        if (principal.getAuthorities() != null) {
            return principal.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_ADMIN".equalsIgnoreCase(a.getAuthority())
                            || "ADMIN".equalsIgnoreCase(a.getAuthority())
                            || "AAMS".equalsIgnoreCase(a.getAuthority())
                            || "ROLE_AAMS".equalsIgnoreCase(a.getAuthority()));
        }
        return false;
    }
    private void requireUser(UserPrincipal principal) {
        if (principal == null || principal.getUserId() == null || principal.getCorpGr() == null)
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
    private void requireText(String value) {
        if (value == null || value.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }
}
