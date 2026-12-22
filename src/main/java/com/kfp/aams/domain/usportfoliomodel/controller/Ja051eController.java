package com.kfp.aams.domain.usportfoliomodel.controller;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.usportfoliomodel.dto.Ja051eDto;
import com.kfp.aams.domain.usportfoliomodel.service.Ja051eService;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

import java.util.List;
import java.util.Map;

/**
 * 자료교환용 테이블별 자료조회 및 생성 (w_ja051e) Controller
 */
@Slf4j
@Controller
@RequiredArgsConstructor
public class Ja051eController {

    private final Ja051eService ja051eService;
    private final WorkDateService workDateService;
    private final MenuService menuService;
    private final com.kfp.aams.domain.usportfoliomodel.controller.PortfolioActions actions;

    @GetMapping({
        "/views/w_ja051e",
        "/views/usportfoliomodel/w_ja051e",
        "/views/ledgerinquiry/w_ja051e",
        "/views/systemmanagement/w_ja051e"
    })
    public String view(
            @RequestParam(required = false) String corpGr,
            @RequestParam(required = false) String pgmId,
            @CookieValue(value = "corpGr", required = false) String cookieCorpGr,
            @AuthenticationPrincipal UserPrincipal principal,
            Model model) {

        String resolvedCorpGr = resolveCorpGr(corpGr, cookieCorpGr, principal);
        String workDate = workDateService.getWorkDateOrDefault(resolvedCorpGr);

        String resolvedPgmId = (pgmId != null && !pgmId.isBlank()) ? pgmId : "W_JA051E";
        String fullpgm2 = "사무관리 > 원장조회 > 기준가 > 자료교환용 테이블별 자료조회 및 생성";
        try {
            var menu = menuService.getMenuByPgmId(resolvedPgmId);
            if (menu != null && menu.getFullpgm2() != null && !menu.getFullpgm2().isBlank()) {
                fullpgm2 = menu.getFullpgm2();
            }
        } catch (Exception ignored) {
        }

        model.addAttribute("corpGr", resolvedCorpGr);
        model.addAttribute("initialYmd", workDate);
        model.addAttribute("workDate", workDate);
        model.addAttribute("ymd", workDate);
        model.addAttribute("pgmId", resolvedPgmId);
        model.addAttribute("fullpgm2", fullpgm2);
        return "views/ledgerinquiry/w_ja051e";
    }

    @GetMapping("/api/usportfoliomodel/ja051e/list")
    @ResponseBody
    public List<Ja051eDto> list() {
        return ja051eService.getList();
    }

    @PostMapping("/api/usportfoliomodel/ja051e/detail")
    @ResponseBody
    public ResponseEntity<?> detail(
            @RequestBody DetailRequest request,
            @CookieValue(value = "corpGr", required = false) String cookieCorpGr,
            @AuthenticationPrincipal UserPrincipal principal) {
        try {
            String resolvedCorpGr = resolveCorpGr(request.getCorpGr(), cookieCorpGr, principal);
            Map<String, Object> result = ja051eService.retrieveDetail(
                    request.getTableNm(), request.getTableSeq(), resolvedCorpGr, request.getYmd());
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("[W_JA051E] detail 조회 오류 (corpGr={}, ymd={}): {}", request.getCorpGr(), request.getYmd(), e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of("error", "상세 조회 중 오류가 발생했습니다: " + e.getMessage()));
        }
    }

    @PostMapping("/api/usportfoliomodel/ja051e/generate")
    @ResponseBody
    public ResponseEntity<?> generate(
            @RequestBody GenerateRequest request,
            @CookieValue(value = "corpGr", required = false) String cookieCorpGr,
            @AuthenticationPrincipal UserPrincipal principal) {
        try {
            String resolvedCorpGr = resolveCorpGr(request.getCorpGr(), cookieCorpGr, principal);
            if (!actions.allowed(principal, "W_JA051E")) return ResponseEntity.status(403)
                .body(Map.of("success", false, "message", "개별버튼 권한이 없습니다."));
            Map<String, Object> result = ja051eService.generate(
                    resolvedCorpGr, request.getYmd(), request.getRows());
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", e.getMessage()));
        } catch (Exception e) {
            log.error("[W_JA051E] generate 오류 (corpGr={}, ymd={}): {}", request.getCorpGr(), request.getYmd(), e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of("success", false, "error", "자료생성 중 오류가 발생했습니다: " + e.getMessage()));
        }
    }

    private String resolveCorpGr(String corpGr, String cookieCorpGr, UserPrincipal principal) {
        if (corpGr != null && !corpGr.isBlank()) {
            return corpGr.trim();
        }
        if (cookieCorpGr != null && !cookieCorpGr.isBlank()) {
            return cookieCorpGr.trim();
        }
        if (principal != null && principal.getCorpGr() != null && !principal.getCorpGr().isBlank()) {
            return principal.getCorpGr().trim();
        }
        return null;
    }

    @Data
    public static class DetailRequest {
        private String corpGr;
        private String ymd;
        private String tableNm;
        private Long tableSeq;
    }

    @Data
    public static class GenerateRequest {
        private String corpGr;
        private String ymd;
        private List<Ja051eDto> rows;
    }
}
