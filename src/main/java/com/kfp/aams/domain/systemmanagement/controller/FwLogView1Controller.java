package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.common.dto.DddwDto;
import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.systemmanagement.dto.FwErrorLogDto;
import com.kfp.aams.domain.systemmanagement.dto.FwLogView1Dto;
import com.kfp.aams.domain.systemmanagement.dto.FwWebErrHistDto;
import com.kfp.aams.domain.systemmanagement.dto.FwWebErrLogDto;
import com.kfp.aams.domain.systemmanagement.service.FwLogView1Service;
import com.kfp.aams.domain.systemmanagement.service.FwWebErrLogService;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * FW_W_LOG_VIEW1 (기간별 프로그램 사용이력) 컨트롤러
 */
@Slf4j
@Controller
@RequiredArgsConstructor
public class FwLogView1Controller {

    private final FwLogView1Service fwLogView1Service;
    private final FwWebErrLogService fwWebErrLogService;
    private final MenuService menuService;
    private final WorkDateService workDateService;

    @GetMapping({"/views/fw_w_log_view1", "/views/systemmanagement/fw_w_log_view1"})
    public String view(@AuthenticationPrincipal Object principalObj,
                       @RequestParam(name = "corpGr", required = false) String paramCorpGr,
                       @RequestParam(name = "ymd", required = false) String paramYmd,
                       @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr,
                       @CookieValue(name = "corpGr", required = false) String cookieCorpGr,
                       Model model) {
        UserPrincipal principal = (principalObj instanceof UserPrincipal p) ? p : null;
        if (principal == null || principal.getUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }

        String corpGr = resolveCorpGr(paramCorpGr, savedCorpGr, cookieCorpGr, principal);
        String workDate = (paramYmd != null && !paramYmd.isBlank())
                ? paramYmd.replaceAll("[^0-9]", "")
                : workDateService.getWorkDateOrDefault(corpGr);

        // PB wue_postopen: fr_dt = 당월 1일, to_dt = 기준일자
        String fYmd = (workDate != null && workDate.length() >= 6)
                ? workDate.substring(0, 6) + "01"
                : workDate;

        var menuDto = menuService.getMenuByPgmId("FW_W_LOG_VIEW1");
        if (menuDto == null) {
            menuDto = menuService.getMenuByPgmId("fw_w_log_view1");
        }
        String fullpgm2 = (menuDto != null && menuDto.getFullpgm2() != null)
                ? menuDto.getFullpgm2()
                : "시스템관리 > 로그관리 > 프로그램 사용이력";

        model.addAttribute("fullpgm2", fullpgm2);
        model.addAttribute("corpGr", corpGr);
        model.addAttribute("workDate", workDate);
        model.addAttribute("initialYmd", workDate);
        model.addAttribute("ymd", workDate);
        model.addAttribute("fYmd", fYmd);
        model.addAttribute("tYmd", workDate);
        model.addAttribute("currentUserNm", fwWebErrLogService.getAdminUserNm(principal.getUserId()));

        return "views/systemmanagement/fw_w_log_view1";
    }

    @GetMapping("/api/systemmanagement/fw-log-view1/events")
    @ResponseBody
    public List<DddwDto> getEventCodes(@AuthenticationPrincipal UserPrincipal principal) {
        validatePrincipal(principal);
        return fwLogView1Service.getEventCodeList();
    }

    @GetMapping("/api/systemmanagement/fw-log-view1/list")
    @ResponseBody
    public List<FwLogView1Dto> getLogList(@AuthenticationPrincipal UserPrincipal principal,
                                          @RequestParam("frDt") String frDt,
                                          @RequestParam("toDt") String toDt,
                                          @RequestParam(name = "siteId", required = false) String siteId,
                                          @RequestParam(name = "useCd", required = false) String useCd,
                                          @RequestParam(name = "errYn", required = false) String errYn,
                                          @RequestParam(name = "findtext", required = false) String findtext) {
        validatePrincipal(principal);
        return fwLogView1Service.getLogList(frDt, toDt, siteId, useCd, errYn, findtext);
    }

    @GetMapping("/api/systemmanagement/fw-log-view1/error-log")
    @ResponseBody
    public ResponseEntity<FwErrorLogDto> getErrorLog(@AuthenticationPrincipal UserPrincipal principal,
                                                     @RequestParam("logSeq") Long logSeq) {
        validatePrincipal(principal);
        FwErrorLogDto dto = fwLogView1Service.getErrorLog(logSeq);
        if (dto == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/api/systemmanagement/fw-log-view1/error-image")
    public ResponseEntity<byte[]> getErrorImage(@AuthenticationPrincipal UserPrincipal principal,
                                                @RequestParam("logSeq") Long logSeq) {
        validatePrincipal(principal);
        byte[] bytes = fwLogView1Service.getErrorImageBytes(logSeq);
        if (bytes == null || bytes.length == 0) {
            return ResponseEntity.notFound().build();
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename("err_log_" + logSeq + ".zip", StandardCharsets.UTF_8)
                        .build()
        );
        return new ResponseEntity<>(bytes, headers, HttpStatus.OK);
    }

    @GetMapping("/api/systemmanagement/fw-log-view1/web-errors")
    @ResponseBody
    public List<FwWebErrLogDto> getWebErrors(@AuthenticationPrincipal UserPrincipal principal,
                                             @RequestParam("frDt") String frDt,
                                             @RequestParam("toDt") String toDt,
                                             @RequestParam(name = "procStatus", required = false) String procStatus,
                                             @RequestParam(name = "keyword", required = false) String keyword) {
        validatePrincipal(principal);
        return fwWebErrLogService.getErrorList(frDt, toDt, procStatus, keyword);
    }

    @GetMapping("/api/systemmanagement/fw-log-view1/web-errors/detail")
    @ResponseBody
    public ResponseEntity<FwWebErrLogDto> getWebErrorDetail(@AuthenticationPrincipal UserPrincipal principal,
                                                            @RequestParam("traceId") String traceId) {
        validatePrincipal(principal);
        FwWebErrLogDto dto = fwWebErrLogService.getErrorDetail(traceId);
        if (dto == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/api/systemmanagement/fw-log-view1/web-errors/history")
    @ResponseBody
    public List<FwWebErrHistDto> getWebErrorHistory(@AuthenticationPrincipal UserPrincipal principal,
                                                    @RequestParam("traceId") String traceId) {
        validatePrincipal(principal);
        return fwWebErrLogService.getErrorHistory(traceId);
    }

    @PostMapping("/api/systemmanagement/fw-log-view1/web-errors/save")
    @ResponseBody
    public Map<String, Object> saveWebErrors(@AuthenticationPrincipal UserPrincipal principal,
                                             @RequestBody List<FwWebErrLogDto> rows) {
        validatePrincipal(principal);
        int count = fwWebErrLogService.saveProcStatus(principal.getUserId(), rows);
        return Map.of("success", true, "count", count, "message", "저장되었습니다.");
    }

    private void validatePrincipal(UserPrincipal principal) {
        if (principal == null || principal.getUserId() == null || principal.getUserId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "인증되지 않은 접근입니다.");
        }
    }

    private String resolveCorpGr(String paramCorpGr, String savedCorpGr, String cookieCorpGr, UserPrincipal principal) {
        if (paramCorpGr != null && !paramCorpGr.isBlank()) {
            return paramCorpGr.trim();
        }
        if (savedCorpGr != null && !savedCorpGr.isBlank()) {
            return savedCorpGr.trim();
        }
        if (cookieCorpGr != null && !cookieCorpGr.isBlank()) {
            return cookieCorpGr.trim();
        }
        if (principal != null && principal.getCorpGr() != null && !principal.getCorpGr().isBlank()) {
            return principal.getCorpGr().trim();
        }
        return null;
    }
}
