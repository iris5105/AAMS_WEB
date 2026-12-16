package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.domain.systemmanagement.dto.PgmMstAllDto;
import com.kfp.aams.domain.systemmanagement.service.PgmMstAllService;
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
public class PgmMstAllController {
    private final PgmMstAllService service;
    private final MenuService menuService;

    @GetMapping({
        "/views/w_pgm_mst_all",
        "/views/systemmanagement/w_pgm_mst_all"
    })
    public String view(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        var menu = menuService.getMenuByPgmId("W_PGM_MST_ALL");
        model.addAttribute("fullpgm2", menu == null ? "등록 프로그램 현황" : menu.getFullpgm2());
        return "views/systemmanagement/w_pgm_mst_all";
    }

    @GetMapping("/api/systemmanagement/pgm-mst-all/list")
    @ResponseBody
    public List<PgmMstAllDto> list(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return service.getList();
    }

    @GetMapping("/api/systemmanagement/pgm-mst-all/folders")
    @ResponseBody
    public List<Map<String, String>> folders(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return service.getParentFolders();
    }

    @PostMapping("/api/systemmanagement/pgm-mst-all/save")
    @ResponseBody
    public Map<String, Object> save(@AuthenticationPrincipal UserPrincipal principal,
                                    @RequestBody List<PgmMstAllDto> rows) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        int count = service.save(rows);
        return Map.of("success", true, "count", count, "message", "저장되었습니다.");
    }
}
