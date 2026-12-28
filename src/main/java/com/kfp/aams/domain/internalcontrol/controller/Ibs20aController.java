package com.kfp.aams.domain.internalcontrol.controller;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.internalcontrol.dto.Ibs20aDto;
import com.kfp.aams.domain.internalcontrol.service.Ibs20aService;
import com.kfp.aams.menu.dto.MenuDto;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 준법감시인 사전/단독 승인 내역 화면 (W_IBS20A / 00257)
 */
@Controller
@RequiredArgsConstructor
public class Ibs20aController {

    private final Ibs20aService ibs20aService;
    private final WorkDateService workDateService;
    private final MenuService menuService;

    @GetMapping({ "/views/w_ibs20a", "/views/internalcontrol/w_ibs20a" })
    public String view(@AuthenticationPrincipal Object principalObj, Model model) {
        MenuDto menu = menuService.getMenuByPgmId("W_IBS20A");
        if (menu != null) {
            model.addAttribute("fullpgm2", menu.getFullpgm2());
        } else {
            model.addAttribute("fullpgm2", "사무관리 > 내부통제 > 임직원 내부통제 승인(등록) 신청 > 광고심사 등록 [W_IBS20A]");
        }

        UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
        String corpGr = principal != null ? principal.getCorpGr() : null;
        String workDate = (corpGr != null && !corpGr.isBlank())
                ? workDateService.getWorkDateOrDefault(corpGr)
                : "";
        String defaultYyyy = (workDate != null && workDate.length() >= 4)
                ? workDate.substring(0, 4)
                : String.valueOf(LocalDate.now().getYear());

        model.addAttribute("defaultYyyy", defaultYyyy);
        model.addAttribute("workDate", workDate);
        model.addAttribute("currentUserId", principal != null ? principal.getUserId() : "");
        model.addAttribute("currentUserNm", principal != null ? principal.getUserNm() : "");
        model.addAttribute("isAdmin", principal != null && "Y".equalsIgnoreCase(principal.getAdminYn()));
        model.addAttribute("canDeleteIbs20a", ibs20aService.canDelete(principal));
        return "views/internalcontrol/w_ibs20a";
    }

    @GetMapping("/api/internalcontrol/ibs20a/list")
    @ResponseBody
    public ResponseEntity<?> list(
            @RequestParam(name = "corpGr", required = false) String corpGr,
            @RequestParam(name = "yyyy", required = false) String yyyy,
            @RequestParam(name = "gu", required = false) String gu,
            @AuthenticationPrincipal Object principalObj) {
        try {
            UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
            return ResponseEntity.ok(ibs20aService.getList(corpGr, yyyy, gu, principal));
        } catch (IllegalArgumentException iae) {
            return errorResponse(HttpStatus.BAD_REQUEST, iae.getMessage());
        } catch (AccessDeniedException ade) {
            return errorResponse(HttpStatus.FORBIDDEN, ade.getMessage());
        }
    }

    @GetMapping("/api/internalcontrol/ibs20a/lookup-comp1ma")
    @ResponseBody
    public ResponseEntity<?> lookupComp1ma(
            @RequestParam(name = "corpGr", required = false) String corpGr,
            @RequestParam(name = "yyyy", required = false) String yyyy,
            @RequestParam(name = "seq", required = false) Long seq,
            @AuthenticationPrincipal Object principalObj) {
        try {
            UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
            return ResponseEntity.ok(ibs20aService.lookupComp1maBySeq(corpGr, yyyy, seq, principal));
        } catch (IllegalArgumentException iae) {
            return errorResponse(HttpStatus.BAD_REQUEST, iae.getMessage());
        } catch (AccessDeniedException ade) {
            return errorResponse(HttpStatus.FORBIDDEN, ade.getMessage());
        }
    }

    @GetMapping("/api/internalcontrol/ibs20a/lookup-sim-no")
    @ResponseBody
    public ResponseEntity<?> lookupSimNo(
            @RequestParam(name = "corpGr", required = false) String corpGr,
            @RequestParam(name = "gaSimNo", required = false) String gaSimNo,
            @AuthenticationPrincipal Object principalObj) {
        try {
            UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
            return ResponseEntity.ok(ibs20aService.lookupBySimNo(corpGr, gaSimNo, principal));
        } catch (AccessDeniedException ade) {
            return errorResponse(HttpStatus.FORBIDDEN, ade.getMessage());
        }
    }

    @PostMapping("/api/internalcontrol/ibs20a/save")
    @ResponseBody
    public ResponseEntity<?> save(
            @RequestBody SaveRequest request,
            @AuthenticationPrincipal Object principalObj) {
        try {
            UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
            return ResponseEntity.ok(ibs20aService.save(
                    request != null ? request.getCorpGr() : null,
                    request != null ? request.getGu() : null,
                    request != null ? request.getRows() : null,
                    principal));
        } catch (AccessDeniedException ade) {
            return errorResponse(HttpStatus.FORBIDDEN, ade.getMessage());
        } catch (IllegalArgumentException iae) {
            return errorResponse(HttpStatus.BAD_REQUEST, iae.getMessage());
        }
    }

    private ResponseEntity<Map<String, Object>> errorResponse(HttpStatus status, String message) {
        Map<String, Object> err = new LinkedHashMap<>();
        err.put("success", false);
        err.put("message", message != null ? message : "요청 처리 중 오류가 발생했습니다.");
        return ResponseEntity.status(status).body(err);
    }

    @Data
    public static class SaveRequest {
        private String corpGr;
        private String gu;
        private List<Ibs20aDto> rows;
    }
}
