package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.domain.systemmanagement.dto.Whlp00mHelpListDto;
import com.kfp.aams.domain.systemmanagement.service.Whlp00mHelpListService;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 도움말 관리 화면 (W_WHLP00M_HELP_LIST / 9314)
 */
@Controller
@RequiredArgsConstructor
public class Whlp00mHelpListController {

    private final Whlp00mHelpListService helpListService;
    private final MenuService menuService;

    @GetMapping({ "/views/w_whlp00m_help_list", "/views/systemmanagement/w_whlp00m_help_list", "/views/sys/w_whlp00m_help_list" })
    public String view(Model model) {
        MenuDto menu = menuService.getMenuByPgmId("W_WHLP00M_HELP_LIST");
        if (menu != null) {
            model.addAttribute("fullpgm2", menu.getFullpgm2());
        } else {
            model.addAttribute("fullpgm2", "사무관리 > 시스템관리 > 프로그램(권한) 관리 및 시스템정보 > 9314 도움말 관리 [W_WHLP00M_HELP_LIST]");
        }
        return "views/systemmanagement/w_whlp00m_help_list";
    }

    @GetMapping("/api/systemmanagement/whlp00m/list")
    @ResponseBody
    public ResponseEntity<List<Whlp00mHelpListDto>> list(
            @RequestParam(name = "gb", defaultValue = "%") String gb) {
        return ResponseEntity.ok(helpListService.getList(gb));
    }

    @GetMapping("/api/systemmanagement/whlp00m/content")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getContent(@RequestParam("pgmNo") String pgmNo) {
        String content = helpListService.getHelpContent(pgmNo);
        return ResponseEntity.ok(Map.of("pgmNo", pgmNo, "helpContent", content));
    }

    @PostMapping("/api/systemmanagement/whlp00m/template")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getTemplate(
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal Object principalObj) {
        String pgmNo = body.getOrDefault("pgmNo", "");
        String pgmNm = body.getOrDefault("pgmNm", "");
        String currentText = body.getOrDefault("currentText", "");
        String userName = (principalObj instanceof UserPrincipal up && up.getUserNm() != null)
                ? up.getUserNm()
                : "";
        String content = helpListService.buildTemplateContent(pgmNo, pgmNm, currentText, userName);
        return ResponseEntity.ok(Map.of("pgmNo", pgmNo, "helpContent", content));
    }

    @PostMapping("/api/systemmanagement/whlp00m/save")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> save(
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal Object principalObj) {
        String pgmNo = body.getOrDefault("pgmNo", "");
        String content = body.getOrDefault("helpContent", "");
        String userId = (principalObj instanceof UserPrincipal up && up.getUserId() != null)
                ? up.getUserId()
                : "SYSTEM";
        return ResponseEntity.ok(helpListService.saveHelpContent(pgmNo, content, userId));
    }

    @PostMapping("/api/systemmanagement/whlp00m/delete")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> delete(@RequestBody Map<String, String> body) {
        String pgmNo = body.getOrDefault("pgmNo", "");
        return ResponseEntity.ok(helpListService.deleteHelpContent(pgmNo));
    }
}
