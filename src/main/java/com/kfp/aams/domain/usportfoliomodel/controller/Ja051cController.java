package com.kfp.aams.domain.usportfoliomodel.controller;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.usportfoliomodel.dto.Ja051cDetailDto;
import com.kfp.aams.domain.usportfoliomodel.dto.Ja051cFtpLogDto;
import com.kfp.aams.domain.usportfoliomodel.dto.Ja051cMasterDto;
import com.kfp.aams.domain.usportfoliomodel.dto.Ja051cSendRequestDto;
import com.kfp.aams.domain.usportfoliomodel.service.Ja051cService;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

/**
 * W_JA051C 핀케치 주문자료 발송 컨트롤러
 */
@Controller
@RequiredArgsConstructor
public class Ja051cController {

    private final Ja051cService service;
    private final MenuService menuService;
    private final com.kfp.aams.domain.usportfoliomodel.controller.PortfolioActions actions;
    private final WorkDateService workDateService;

    @GetMapping({"/views/w_ja051c", "/views/usportfoliomodel/w_ja051c", "/views/ledgerinquiry/w_ja051c", "/views/systemmanagement/w_ja051c"})
    public String view(@AuthenticationPrincipal UserPrincipal principal,
                       @RequestParam(required = false) String corpGr,
                       @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr,
                       Model model) {
        String resolvedCorpGr = resolveCorpGr(principal, corpGr, savedCorpGr);
        String workDate = workDateService.getWorkDateOrDefault(resolvedCorpGr);
        var menu = menuService.getMenuByPgmId("W_JA051C");

        model.addAttribute("corpGr", resolvedCorpGr);
        model.addAttribute("workDate", workDate);
        model.addAttribute("ymd", workDate);
        model.addAttribute("fullpgm2", menu != null ? menu.getFullpgm2() : "US Portfolio Model > 핀케치 주문자료 발송");
        return "views/ledgerinquiry/w_ja051c";
    }

    @GetMapping("/api/usportfoliomodel/ja051c/master")
    @ResponseBody
    public List<Ja051cMasterDto> master(@RequestParam String ymd) {
        return service.getMasterList(ymd);
    }

    @GetMapping("/api/usportfoliomodel/ja051c/detail")
    @ResponseBody
    public List<Ja051cDetailDto> detail(@RequestParam(required = false, defaultValue = "H2O%") String sendGroup) {
        return service.getDetailList(sendGroup);
    }

    @GetMapping("/api/usportfoliomodel/ja051c/ftp-log")
    @ResponseBody
    public List<Ja051cFtpLogDto> ftpLog(@RequestParam String corpGr,
                                        @RequestParam String ymd,
                                        @RequestParam(required = false, defaultValue = "table_conv_aams") String objId) {
        return service.getFtpLogList(corpGr, ymd, objId);
    }

    @PostMapping("/api/usportfoliomodel/ja051c/send")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> send(@AuthenticationPrincipal UserPrincipal principal,
                                                    @RequestBody Ja051cSendRequestDto req,
                                                    HttpServletRequest request) {
        if (!actions.allowed(principal, "W_JA051C")) return ResponseEntity.status(403)
                .body(Map.of("success", false, "message", "개별버튼 권한이 없습니다."));
        String userNm = principal != null ? principal.getUserNm() : "";
        String clientIp = request != null ? request.getRemoteAddr() : "";
        try {
            return ResponseEntity.ok(service.send(req, userNm, clientIp));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", ex.getMessage()));
        }
    }

    private String resolveCorpGr(UserPrincipal principal, String paramCorpGr, String savedCorpGr) {
        if (paramCorpGr != null && !paramCorpGr.isBlank()) return paramCorpGr.trim();
        if (savedCorpGr != null && !savedCorpGr.isBlank()) return savedCorpGr.trim();
        if (principal != null && principal.getCorpGr() != null && !principal.getCorpGr().isBlank()) {
            return principal.getCorpGr().trim();
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "회사그룹(corpGr) 정보가 필요합니다.");
    }
}
