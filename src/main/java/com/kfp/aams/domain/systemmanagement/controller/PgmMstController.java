package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.domain.systemmanagement.dto.FwPgmMstDto;
import com.kfp.aams.domain.systemmanagement.dto.PgmMstRowDto;
import com.kfp.aams.domain.systemmanagement.service.PgmMstService;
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
public class PgmMstController {
    private final PgmMstService service;
    private final MenuService menuService;

    @GetMapping({
        "/views/w_pgm_mst",
        "/views/systemmanagement/w_pgm_mst"
    })
    public String view(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        var menu = menuService.getMenuByPgmId("W_PGM_MST");
        model.addAttribute("fullpgm2", menu == null ? "시스템별 메뉴설정" : menu.getFullpgm2());
        return "views/systemmanagement/w_pgm_mst";
    }

    @GetMapping("/api/systemmanagement/pgm-mst/tree")
    @ResponseBody
    public List<FwPgmMstDto> tree(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return service.getMenuTree();
    }

    @GetMapping("/api/systemmanagement/pgm-mst/programs")
    @ResponseBody
    public List<PgmMstRowDto> programs(@AuthenticationPrincipal UserPrincipal principal,
                                       @RequestParam(value = "sysId", defaultValue = "SY") String sysId,
                                       @RequestParam("parentPgm") String parentPgm) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return service.getProgramsByParent(sysId, parentPgm);
    }

    @GetMapping("/api/systemmanagement/pgm-mst/registered-parents")
    @ResponseBody
    public List<String> registeredParents(@AuthenticationPrincipal UserPrincipal principal,
                                          @RequestParam(value = "sysId", defaultValue = "SY") String sysId,
                                          @RequestParam("pgmNo") String pgmNo) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return service.getRegisteredParents(sysId, pgmNo);
    }

    @PostMapping("/api/systemmanagement/pgm-mst/save")
    @ResponseBody
    public Map<String, Object> save(@AuthenticationPrincipal UserPrincipal principal,
                                    @RequestBody List<PgmMstRowDto> rows) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        int count = service.save(rows);
        return Map.of("success", true, "count", count, "message", "저장되었습니다.");
    }
}
