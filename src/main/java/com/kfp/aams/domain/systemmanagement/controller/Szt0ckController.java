package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.systemmanagement.dto.Szt0ckDto;
import com.kfp.aams.domain.systemmanagement.service.Szt0ckService;
import com.kfp.aams.menu.dto.MenuDto;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * SZT0CK 점검관리 화면 (W_SZT0CK / 9398)
 */
@Controller
@RequiredArgsConstructor
public class Szt0ckController {

    private final Szt0ckService szt0ckService;
    private final MenuService menuService;
    private final WorkDateService workDateService;

    @GetMapping({ "/views/w_szt0ck", "/views/systemmanagement/w_szt0ck", "/views/ja999/w_szt0ck" })
    public String view(
            @AuthenticationPrincipal Object principalObj,
            @RequestParam(name = "corpGr", required = false) String paramCorpGr,
            @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr,
            @CookieValue(name = "corpGr", required = false) String cookieCorpGr,
            Model model) {
        String corpGr = resolveCorpGr(paramCorpGr, savedCorpGr, cookieCorpGr, principalObj);
        String workDate = (corpGr != null && !corpGr.isBlank())
                ? workDateService.getWorkDateOrDefault(corpGr)
                : "";
        String userId = (principalObj instanceof UserPrincipal up && up.getUserId() != null)
                ? up.getUserId()
                : "";

        MenuDto menu = menuService.getMenuByPgmId("W_SZT0CK");
        if (menu != null) {
            model.addAttribute("fullpgm2", menu.getFullpgm2());
        } else {
            model.addAttribute("fullpgm2", "사무관리 > 시스템관리 > 프로그램(권한) 관리 및 시스템정보 > 9398 SZT0CK [W_SZT0CK]");
        }

        model.addAttribute("corpGr", corpGr);
        model.addAttribute("ymd", workDate);
        model.addAttribute("currentUserId", userId);
        return "views/systemmanagement/w_szt0ck";
    }

    @GetMapping("/api/systemmanagement/szt0ck/list")
    @ResponseBody
    public ResponseEntity<List<Szt0ckDto>> list(
            @RequestParam("ymd") String ymd,
            @RequestParam(name = "checkGb", defaultValue = "%") String checkGb) {
        return ResponseEntity.ok(szt0ckService.getList(ymd, checkGb));
    }

    @PostMapping("/api/systemmanagement/szt0ck/save")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> save(@RequestBody List<Szt0ckDto> rows) {
        return ResponseEntity.ok(szt0ckService.saveAll(rows));
    }

    private String resolveCorpGr(String paramCorpGr, String savedCorpGr, String cookieCorpGr, Object principalObj) {
        if (paramCorpGr != null && !paramCorpGr.isBlank()) {
            return paramCorpGr.trim();
        }
        if (savedCorpGr != null && !savedCorpGr.isBlank()) {
            return savedCorpGr.trim();
        }
        if (cookieCorpGr != null && !cookieCorpGr.isBlank()) {
            return cookieCorpGr.trim();
        }
        if (principalObj instanceof UserPrincipal up && up.getCorpGr() != null && !up.getCorpGr().isBlank()) {
            return up.getCorpGr().trim();
        }
        return "";
    }
}
