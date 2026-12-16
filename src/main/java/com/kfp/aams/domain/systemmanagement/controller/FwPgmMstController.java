package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.domain.systemmanagement.dto.FwPgmMstDto;
import com.kfp.aams.domain.systemmanagement.service.FwPgmMstService;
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
public class FwPgmMstController {
    private final FwPgmMstService service;
    private final MenuService menuService;

    @GetMapping({
        "/views/fw_w_pgm_mst",
        "/views/systemmanagement/fw_w_pgm_mst"
    })
    public String view(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        var menu = menuService.getMenuByPgmId("FW_W_PGM_MST");
        model.addAttribute("fullpgm2", menu == null ? "프로그램 기본정보" : menu.getFullpgm2());
        return "views/systemmanagement/fw_w_pgm_mst";
    }

    @GetMapping("/api/systemmanagement/fw-pgm-mst/tree")
    @ResponseBody
    public List<FwPgmMstDto> tree(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return service.getTreeList();
    }

    @GetMapping("/api/systemmanagement/fw-pgm-mst/detail")
    @ResponseBody
    public FwPgmMstDto detail(@AuthenticationPrincipal UserPrincipal principal,
                              @RequestParam("sysId") String sysId,
                              @RequestParam("pgmNo") String pgmNo) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return service.getDetail(sysId, pgmNo);
    }

    @PostMapping("/api/systemmanagement/fw-pgm-mst/save")
    @ResponseBody
    public Map<String, Object> save(@AuthenticationPrincipal UserPrincipal principal,
                                    @RequestBody FwPgmMstDto dto) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        FwPgmMstDto saved = service.save(dto, principal.getUserId());
        return Map.of("success", true, "data", saved, "message", "저장되었습니다.");
    }

    @PostMapping("/api/systemmanagement/fw-pgm-mst/delete")
    @ResponseBody
    public Map<String, Object> delete(@AuthenticationPrincipal UserPrincipal principal,
                                      @RequestBody Map<String, String> payload) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        String sysId = payload != null ? payload.get("sysId") : "";
        String pgmNo = payload != null ? payload.get("pgmNo") : "";
        service.delete(sysId, pgmNo);
        return Map.of("success", true, "message", "삭제되었습니다.");
    }

    @PostMapping("/api/systemmanagement/fw-pgm-mst/reorder")
    @ResponseBody
    public Map<String, Object> reorder(@AuthenticationPrincipal UserPrincipal principal,
                                       @RequestBody List<Map<String, Object>> orders) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        service.reorderSiblings(orders);
        return Map.of("success", true, "message", "정렬순서가 변경되었습니다.");
    }
}
