package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.domain.systemmanagement.dto.FwNoticeConfigDto;
import com.kfp.aams.domain.systemmanagement.service.FwNoticeConfigService;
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
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 공지사항관리 화면 (FW_W_NOTICE_CONFIG / 9500)
 */
@Controller
@RequiredArgsConstructor
public class FwNoticeConfigController {

    private final FwNoticeConfigService noticeConfigService;
    private final MenuService menuService;

    @GetMapping({ "/views/fw_w_notice_config", "/views/systemmanagement/fw_w_notice_config" })
    public String view(Model model) {
        MenuDto menu = menuService.getMenuByPgmId("FW_W_NOTICE_CONFIG");
        if (menu != null) {
            model.addAttribute("fullpgm2", menu.getFullpgm2());
        } else {
            model.addAttribute("fullpgm2", "사무관리 > 시스템관리 > 일정 및 공지관리 > 9500 공지사항관리 [FW_W_NOTICE_CONFIG]");
        }
        return "views/systemmanagement/fw_w_notice_config";
    }

    @GetMapping("/api/systemmanagement/fw-notice-config/list")
    @ResponseBody
    public ResponseEntity<List<FwNoticeConfigDto>> list() {
        return ResponseEntity.ok(noticeConfigService.getList());
    }

    @PostMapping("/api/systemmanagement/fw-notice-config/save")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> save(
            @RequestBody List<FwNoticeConfigDto> rows,
            @AuthenticationPrincipal Object principalObj) {
        String userId = (principalObj instanceof UserPrincipal up && up.getUserId() != null)
                ? up.getUserId()
                : "SYSTEM";
        return ResponseEntity.ok(noticeConfigService.saveAll(rows, userId));
    }

    @PostMapping("/api/systemmanagement/fw-notice-config/delete")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> delete(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok(noticeConfigService.deleteOne(body.get("sysId"), body.get("boardNo")));
    }
}
