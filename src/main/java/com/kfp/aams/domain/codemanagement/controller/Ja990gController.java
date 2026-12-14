package com.kfp.aams.domain.codemanagement.controller;

import com.kfp.aams.domain.codemanagement.dto.Ja990gRowDto;
import com.kfp.aams.domain.codemanagement.service.Ja990gService;
import com.kfp.aams.menu.service.MenuService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class Ja990gController {
    private final Ja990gService service;
    private final MenuService menuService;

    @GetMapping({"/views/w_ja990g", "/views/codemanagement/w_ja990g"})
    public String view(Model model) {
        var menu = menuService.getMenuByPgmId("W_JA990G");
        model.addAttribute("fullpgm2", menu == null ? "프로그램별 거래코드" : menu.getFullpgm2());
        return "views/codemanagement/w_ja990g";
    }

    @GetMapping("/api/codemanagement/ja990g/master") @ResponseBody
    public List<Ja990gRowDto> master(@RequestParam boolean program) { return service.master(program); }

    @GetMapping("/api/codemanagement/ja990g/detail") @ResponseBody
    public List<Ja990gRowDto> detail(@RequestParam boolean program, @RequestParam String key) {
        return service.detail(program, key);
    }

    @PostMapping("/api/codemanagement/ja990g/save") @ResponseBody
    public Map<String, Object> save(@RequestBody List<Ja990gRowDto> rows) {
        try {
            service.save(rows);
            return Map.of("success", true, "message", "저장되었습니다.");
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        }
    }
}
