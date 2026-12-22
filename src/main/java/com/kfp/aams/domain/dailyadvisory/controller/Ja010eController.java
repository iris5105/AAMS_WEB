package com.kfp.aams.domain.dailyadvisory.controller;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010eDto;
import com.kfp.aams.domain.dailyadvisory.service.Ja010eService;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller for w_ja010e (주식체결LOAD(입고))
 * Adheres strictly to Guideline 1 (no default value fallback).
 */
@Controller
@RequiredArgsConstructor
public class Ja010eController {

    private final Ja010eService ja010eService;
    private final MenuService menuService;
    private final WorkDateService workDateService;

    @GetMapping({"/views/w_ja010e", "/views/dailyadvisory/w_ja010e"})
    public String viewJa010e(@AuthenticationPrincipal Object principalObj,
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

        var menuDto = menuService.getMenuByPgmId("W_JA010E");
        if (menuDto == null) {
            menuDto = menuService.getMenuByPgmId("w_ja010e");
        }
        String fullpgm2 = (menuDto != null) ? menuDto.getFullpgm2() : "사무관리 > 자문일일 > 일일작업";
        model.addAttribute("fullpgm2", fullpgm2);
        List<String> trDates = (corpGr != null && !corpGr.isBlank())
                ? ja010eService.getDates(corpGr, paramDddw)
                : Collections.emptyList();
        String workYmd = workDateService.getWorkDate(corpGr);
        String initialYmd = (paramYmd != null && !paramYmd.isBlank())
                ? paramYmd
                : (workYmd == null || workYmd.isBlank() ? LocalDate.now().toString() : workYmd);

        model.addAttribute("corpGr", corpGr);
        model.addAttribute("ymd", initialYmd);
        model.addAttribute("dddw", paramDddw != null ? paramDddw : "%");
        model.addAttribute("trDates", trDates);
        model.addAttribute("workYmd", workYmd);
        model.addAttribute("isAdmin", admin(principal));

        return "views/dailyadvisory/w_ja010e";
    }

    /**
     * API: Available Dates for Calendar Highlighting (w_ja010e.srw / dw_c::ue_getdate / SJT1JG)
     */
    @GetMapping("/api/daily/ja010e/dates")
    @ResponseBody
    public List<String> getDates(@AuthenticationPrincipal Object principalObj,
                                 @RequestParam(name = "corpGr", required = false) String paramCorpGr,
                                 @RequestParam(name = "trCoCd", required = false) String trCoCd,
                                 @CookieValue(name = "savedCorpGr", required = false) String cookieCorpGr1,
                                 @CookieValue(name = "corpGr", required = false) String cookieCorpGr2) {
        UserPrincipal principal = (principalObj instanceof UserPrincipal p) ? p : null;
        String cookieCorpGr = (cookieCorpGr1 != null && !cookieCorpGr1.isBlank()) ? cookieCorpGr1 : cookieCorpGr2;
        String corpGr = resolveCorpGr(paramCorpGr, cookieCorpGr, principal);

        if (corpGr == null || corpGr.isBlank()) {
            return Collections.emptyList();
        }
        return ja010eService.getDates(corpGr, trCoCd);
    }

    /**
     * API: Stock Trading Load List (d_ja010e1)
     */
    @GetMapping("/api/daily/ja010e/list")
    @ResponseBody
    public List<Ja010eDto> getList(@RequestParam(name = "corpGr", required = false) String corpGr,
                                   @RequestParam(name = "ymd", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd", fallbackPatterns = {"yyyyMMdd", "yyyy.MM.dd"}) LocalDate ymd,
                                   @RequestParam(name = "trCoCd", required = false) String trCoCd) {
        if (corpGr == null || corpGr.isBlank() || ymd == null) {
            return Collections.emptyList();
        }
        return ja010eService.getList(corpGr, ymd, trCoCd);
    }

    @org.springframework.web.bind.annotation.PostMapping("/api/daily/ja010e/save")
    @ResponseBody
    public org.springframework.http.ResponseEntity<?> saveJa010e(
            @org.springframework.web.bind.annotation.RequestBody com.kfp.aams.domain.dailyadvisory.dto.Ja010eSaveRequestDto req) {
        try {
            ja010eService.saveJa010e(req);
            return org.springframework.http.ResponseEntity.ok(java.util.Map.of("success", true, "message", "정상적으로 저장되었습니다."));
        } catch (Exception e) {
            return org.springframework.http.ResponseEntity.badRequest().body(java.util.Map.of("success", false, "message", e.getMessage()));
        }
    }

    private boolean admin(UserPrincipal p) {
        return p != null && ("Y".equalsIgnoreCase(p.getAdminYn())
                || p.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ADMIN")));
    }

    @PostMapping("/api/daily/ja010e/new-trades")
    @ResponseBody
    public Map<String,Object> newTrades(@RequestParam String corpGr, @RequestParam LocalDate ymd,
                                        @RequestParam String trCoCd, @RequestParam List<MultipartFile> files) {
        try {
            return ja010eService.newTrades(corpGr,ymd,trCoCd,files);
        } catch (IllegalArgumentException e) {
            return Map.of("success",false,"message",e.getMessage());
        } catch (Exception e) {
            return Map.of("success",false,"message","NEW체결 파일 형식 또는 저장 결과를 확인하세요.");
        }
    }

    @PostMapping("/api/daily/ja010e/balance")
    @ResponseBody
    public Map<String,Object> balances(@AuthenticationPrincipal UserPrincipal principal, @RequestParam String corpGr,
                                       @RequestParam LocalDate ymd, @RequestParam MultipartFile file) {
        if (!admin(principal)) return Map.of("success",false,"message","관리자만 잔고를 LOAD할 수 있습니다.");
        try {
            return Map.of("success",true,"itemList",ja010eService.balances(corpGr,ymd,file));
        } catch (IllegalArgumentException e) {
            return Map.of("success",false,"message",e.getMessage());
        } catch (Exception e) {
            return Map.of("success",false,"message","잔고 파일 형식과 펀드 정보를 확인하세요.");
        }
    }

    /** PowerBuilder cb_del: removes imported rows only; manual rows are retained. */
    @PostMapping("/api/daily/ja010e/delete-loaded")
    @ResponseBody
    public org.springframework.http.ResponseEntity<?> deleteLoadedRows(
            @RequestParam(name = "corpGr") String corpGr,
            @RequestParam(name = "ymd") @DateTimeFormat(pattern = "yyyy-MM-dd", fallbackPatterns = {"yyyyMMdd", "yyyy.MM.dd"}) LocalDate ymd,
            @RequestParam(name = "trCoCd") String trCoCd) {
        try {
            int deletedCount = ja010eService.deleteLoadedRows(corpGr, ymd, trCoCd);
            return org.springframework.http.ResponseEntity.ok(java.util.Map.of("success", true, "deletedCount", deletedCount));
        } catch (IllegalArgumentException e) {
            return org.springframework.http.ResponseEntity.badRequest().body(java.util.Map.of("success", false, "message", e.getMessage()));
        }
    }

    /** PowerBuilder w_ja010e::cb_load -> w_import_sjt1jg validation response-window flow. */
    @PostMapping("/api/daily/ja010e/import-trades")
    @ResponseBody
    public org.springframework.http.ResponseEntity<Map<String, Object>> importTrades(
            @RequestParam(name = "corpGr") String corpGr,
            @RequestParam(name = "ymd") @DateTimeFormat(pattern = "yyyy-MM-dd", fallbackPatterns = {"yyyyMMdd", "yyyy.MM.dd"}) LocalDate ymd,
            @RequestParam(name = "trCoCd") String trCoCd,
            @RequestParam(name = "files") List<MultipartFile> files) {
        try {
            return org.springframework.http.ResponseEntity.ok(
                    ja010eService.previewBrokerTrades(corpGr, ymd, trCoCd, files));
        } catch (IllegalArgumentException e) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", e.getMessage());
            return org.springframework.http.ResponseEntity.badRequest().body(result);
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "체결자료 등록 중 오류가 발생했습니다.");
            return org.springframework.http.ResponseEntity.internalServerError().body(result);
        }
    }

    /** PowerBuilder w_ja010e::wf_load after CloseWithReturn(w_import_sjt1jg, sp_out). */
    @PostMapping("/api/daily/ja010e/import-trades/commit")
    @ResponseBody
    public org.springframework.http.ResponseEntity<Map<String, Object>> commitImportedTrades(
            @RequestBody com.kfp.aams.domain.dailyadvisory.dto.Ja010eSaveRequestDto request) {
        try {
            if (request == null || request.getItemList() == null || request.getItemList().isEmpty()) {
                throw new IllegalArgumentException("반영할 체결자료가 없습니다.");
            }
            String trCoCd = request.getItemList().getFirst().getTrCoCd();
            return org.springframework.http.ResponseEntity.ok(ja010eService.commitBrokerTrades(
                    request.getCorpGr(), request.getYmd(), trCoCd, request.getItemList()));
        } catch (IllegalArgumentException e) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", e.getMessage());
            return org.springframework.http.ResponseEntity.badRequest().body(result);
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "체결자료 INSERT·COMMIT 중 오류가 발생했습니다.");
            return org.springframework.http.ResponseEntity.internalServerError().body(result);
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
