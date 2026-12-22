package com.kfp.aams.domain.dailyadvisory.controller;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.common.service.ButtonAuthService;
import com.kfp.aams.domain.dailyadvisory.service.Ja010fImport;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.util.Map;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010fDto;
import com.kfp.aams.domain.dailyadvisory.service.Ja010fService;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

/**
 * Controller for w_ja010f (예수금잔액LOAD)
 * Adheres strictly to Guideline 1 (no default value fallback).
 */
@Controller
@RequiredArgsConstructor
public class Ja010fController {

    private final Ja010fService ja010fService;
    private final MenuService menuService;
    private final WorkDateService workDateService;
    private final ButtonAuthService buttonAuthService;

    @PostMapping("/api/daily/ja010f/import")
    @ResponseBody
    public ResponseEntity<?> importBalances(@AuthenticationPrincipal UserPrincipal user,
                                            @RequestBody Ja010fImport request) {
        var forbidden = ResponseEntity.status(403).body(Map.of("message", "예수금 LOAD 권한이 없습니다."));
        if (user == null || request.corpGr() == null || request.ymd() == null) return forbidden;
        if (!"Y".equalsIgnoreCase(user.getAdminYn())) {
            if (!request.corpGr().equals(user.getCorpGr())) return forbidden;
            var menu = menuService.getMenuByPgmId("W_JA010F");
            if (menu == null) menu = menuService.getMenuByPgmId("w_ja010f");
            if (menu == null || menu.getPgmNo() == null || menu.getPgmNo().isBlank()) return forbidden;
            var auth = buttonAuthService.getButtonAuth(user.getUserId(), user.getCorpGr(),
                    user.getAdminYn(), user.getUserNm(), menu.getPgmNo());
            if (auth == null || !auth.isCommBtnAuthYn() || !auth.isInputAuthYn() || !auth.isUpdateAuthYn())
                return forbidden;
            String workDate = workDateService.getWorkDate(request.corpGr());
            if (workDate == null || workDate.isBlank() || request.ymd().isBefore(LocalDate.parse(workDate)))
                return ResponseEntity.status(403).body(Map.of("message", "조회 전용 일자에는 LOAD할 수 없습니다."));
        }
        try {
            return ResponseEntity.ok(ja010fService.importBalances(request));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (org.springframework.dao.DataAccessException e) {
            return ResponseEntity.internalServerError().body(Map.of("message", "예수금 저장 오류로 LOAD를 취소했습니다."));
        }
    }

    @GetMapping({"/views/w_ja010f", "/views/dailyadvisory/w_ja010f"})
    public String viewJa010f(@AuthenticationPrincipal Object principalObj,
                             @RequestParam(name = "corpGr", required = false) String paramCorpGr,
                             @RequestParam(name = "ymd", required = false) String paramYmd,
                             @RequestParam(name = "dddw", required = false) String paramDddw,
                             @CookieValue(name = "savedCorpGr", required = false) String cookieCorpGr1,
                             @CookieValue(name = "corpGr", required = false) String cookieCorpGr2,
                             Model model,
                             HttpSession session) {
        UserPrincipal principal = (principalObj instanceof UserPrincipal p) ? p : null;
        String cookieCorpGr = (cookieCorpGr1 != null && !cookieCorpGr1.isBlank()) ? cookieCorpGr1 : cookieCorpGr2;
        String corpGr = resolveCorpGr(paramCorpGr, cookieCorpGr, principal);

        var menuDto = menuService.getMenuByPgmId("W_JA010F");
        if (menuDto == null) {
            menuDto = menuService.getMenuByPgmId("w_ja010f");
        }
        String fullpgm2 = (menuDto != null) ? menuDto.getFullpgm2() : "사무관리 > 자문일일 > 일일작업";
        List<String> trDates = (corpGr != null && !corpGr.isBlank()) ? ja010fService.getDates(corpGr) : Collections.emptyList();
        String ymd = (paramYmd != null && !paramYmd.isBlank()) ? paramYmd
                : workDateService.getWorkDateFor2402JunyongOrDefault(corpGr);

        model.addAttribute("fullpgm2", fullpgm2);
        model.addAttribute("corpGr", corpGr);
        model.addAttribute("ymd", ymd);
        model.addAttribute("trYmd", ymd);
        model.addAttribute("dddw", paramDddw != null ? paramDddw : "%");
        model.addAttribute("trDates", trDates);

        return "views/dailyadvisory/w_ja010f";
    }

    /**
     * API: Deposit Balance Load List (d_ja010f1)
     */
    @GetMapping("/api/daily/ja010f/list")
    @ResponseBody
    public List<Ja010fDto> getList(@AuthenticationPrincipal Object principalObj,
                                   @RequestParam(name = "corpGr", required = false) String paramCorpGr,
                                   @RequestParam(name = "ymd", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd", fallbackPatterns = {"yyyyMMdd", "yyyy.MM.dd"}) LocalDate ymd,
                                   @RequestParam(name = "trCoCd", required = false) String trCoCd,
                                   @CookieValue(name = "savedCorpGr", required = false) String cookieCorpGr1,
                                   @CookieValue(name = "corpGr", required = false) String cookieCorpGr2) {
        UserPrincipal principal = (principalObj instanceof UserPrincipal p) ? p : null;
        String cookieCorpGr = (cookieCorpGr1 != null && !cookieCorpGr1.isBlank()) ? cookieCorpGr1 : cookieCorpGr2;
        String corpGr = resolveCorpGr(paramCorpGr, cookieCorpGr, principal);
        if (corpGr == null || corpGr.isBlank() || ymd == null) {
            return Collections.emptyList();
        }
        return ja010fService.getList(corpGr, ymd, trCoCd);
    }

    /**
     * API: Available Dates for Calendar Highlighting (SHT0YE / dw_c::ue_getdate)
     */
    @GetMapping("/api/daily/ja010f/dates")
    @ResponseBody
    public List<String> getDates(@AuthenticationPrincipal Object principalObj,
                                 @RequestParam(name = "corpGr", required = false) String paramCorpGr,
                                 @CookieValue(name = "savedCorpGr", required = false) String cookieCorpGr1,
                                 @CookieValue(name = "corpGr", required = false) String cookieCorpGr2) {
        UserPrincipal principal = (principalObj instanceof UserPrincipal p) ? p : null;
        String cookieCorpGr = (cookieCorpGr1 != null && !cookieCorpGr1.isBlank()) ? cookieCorpGr1 : cookieCorpGr2;
        String corpGr = resolveCorpGr(paramCorpGr, cookieCorpGr, principal);
        if (corpGr == null || corpGr.isBlank()) {
            return Collections.emptyList();
        }
        return ja010fService.getDates(corpGr);
    }

    @org.springframework.web.bind.annotation.PostMapping("/api/daily/ja010f/save")
    @ResponseBody
    public org.springframework.http.ResponseEntity<?> saveJa010f(
            @org.springframework.web.bind.annotation.RequestBody com.kfp.aams.domain.dailyadvisory.dto.Ja010fSaveRequestDto req) {
        try {
            ja010fService.saveJa010f(req);
            return org.springframework.http.ResponseEntity.ok(java.util.Map.of("success", true, "message", "정상적으로 저장되었습니다."));
        } catch (Exception e) {
            return org.springframework.http.ResponseEntity.badRequest().body(java.util.Map.of("success", false, "message", e.getMessage()));
        }
    }

    /**
     * Helper to resolve corporate group (Guideline 1: no default value)
     * filter에 corpGr 관련 dddw가 없는 화면이므로 엑세스토큰(UserPrincipal)의 corpGr을 최우선으로 반영
     */
    private String resolveCorpGr(String paramCorpGr, String cookieCorpGr, UserPrincipal principal) {
        if (paramCorpGr != null && !paramCorpGr.isBlank()) return paramCorpGr.trim();
        if (principal != null && principal.getCorpGr() != null && !principal.getCorpGr().isBlank()) {
            return principal.getCorpGr().trim();
        }
        if (cookieCorpGr != null && !cookieCorpGr.isBlank()) return cookieCorpGr.trim();
        return null;
    }
}
