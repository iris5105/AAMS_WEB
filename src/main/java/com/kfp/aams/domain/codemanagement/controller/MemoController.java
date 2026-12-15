package com.kfp.aams.domain.codemanagement.controller;

import com.kfp.aams.domain.codemanagement.dto.MemoDto;
import com.kfp.aams.domain.codemanagement.service.MemoService;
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
public class MemoController {
    private final MemoService service;
    private final MenuService menuService;

    @GetMapping({"/views/w_memo", "/views/codemanagement/w_memo", "/views/systemmanagement/w_memo"})
    public String view(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        var menu = menuService.getMenuByPgmId("W_MEMO");
        model.addAttribute("fullpgm2", menu == null ? "메모입력" : menu.getFullpgm2());
        model.addAttribute("memoUserId", principal.getUserId());
        return "views/codemanagement/w_memo";
    }

    @GetMapping("/api/codemanagement/memo/list")
    @ResponseBody
    public List<MemoDto> list(@AuthenticationPrincipal UserPrincipal principal,
                              @RequestParam(defaultValue = "%") String creUser) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return service.getList(creUser);
    }

    @GetMapping("/api/codemanagement/memo/text")
    @ResponseBody
    public Map<String, String> text(@AuthenticationPrincipal UserPrincipal principal,
                                    @RequestParam String dt,
                                    @RequestParam String creUser) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        return Map.of("text", service.getText(dt, creUser));
    }

    @PostMapping("/api/codemanagement/memo/save")
    @ResponseBody
    public Map<String, Object> save(@AuthenticationPrincipal UserPrincipal principal,
                                    @RequestBody List<MemoDto> rows) {
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }
        int count = service.save(principal.getUserId(), rows);
        return Map.of("success", true, "count", count, "message", "저장되었습니다.");
    }
}
