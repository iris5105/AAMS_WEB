package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.domain.systemmanagement.dto.FwNoticeCheckDocuDto;
import com.kfp.aams.domain.systemmanagement.service.FwNoticeCheckService;
import com.kfp.aams.domain.systemmanagement.service.FwNoticeCheckService.NoticeCheckContext;
import com.kfp.aams.security.UserPrincipal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 공지사항 확인내역 화면 (FW_W_NOTICE_CHECK)
 * - 00025 / 9502 전체공지 확인내역 (PARAMETER1='01', board_no='0000001')
 * - 00026 / 9504 회사별공지 확인내역 (PARAMETER1='02', board_no='0000002')
 * - 00851 / 9506 IT개선사항 확인내역(현업) (PARAMETER1='11', board_no='0000011')
 */
@Controller
@RequiredArgsConstructor
public class FwNoticeCheckController {

    private final FwNoticeCheckService noticeCheckService;

    @GetMapping({ "/views/fw_w_notice_check", "/views/systemmanagement/fw_w_notice_check" })
    public String view(
            @RequestParam(name = "pgmNo", required = false) String pgmNo,
            @RequestParam(name = "pgmGo", required = false) String pgmGo,
            @RequestParam(name = "boardNo", required = false) String boardNo,
            @AuthenticationPrincipal Object principalObj,
            Model model) {
        UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
        NoticeCheckContext ctx = noticeCheckService.resolveContext(pgmNo, pgmGo, boardNo, principal);
        LocalDate today = LocalDate.now();

        model.addAttribute("fullpgm2", ctx.fullpgm2());
        model.addAttribute("checkPgmNo", ctx.pgmNo());
        model.addAttribute("checkPgmGo", ctx.pgmGo());
        model.addAttribute("checkBoardNo", ctx.boardNo());
        model.addAttribute("checkParameter1", ctx.parameter1());
        model.addAttribute("fYmd", today.minusDays(365).toString());
        model.addAttribute("tYmd", today.plusDays(365).toString());
        return "views/systemmanagement/fw_w_notice_check";
    }

    @GetMapping("/api/systemmanagement/fw-notice-check/init")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> init(
            @RequestParam(name = "pgmNo", required = false) String pgmNo,
            @RequestParam(name = "pgmGo", required = false) String pgmGo,
            @RequestParam(name = "boardNo", required = false) String boardNo,
            @AuthenticationPrincipal Object principalObj) {
        UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
        return ResponseEntity.ok(noticeCheckService.getInitData(pgmNo, pgmGo, boardNo, principal));
    }

    @GetMapping("/api/systemmanagement/fw-notice-check/list")
    @ResponseBody
    public ResponseEntity<?> list(
            @RequestParam(name = "boardNo") String boardNo,
            @RequestParam(name = "parameter1", required = false) String parameter1,
            @RequestParam(name = "fYmd", required = false) String fYmd,
            @RequestParam(name = "tYmd", required = false) String tYmd,
            @RequestParam(name = "docuTitle", required = false) String docuTitle,
            @AuthenticationPrincipal Object principalObj) {
        try {
            UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
            List<FwNoticeCheckDocuDto> rows = noticeCheckService.getDocuList(
                    boardNo, parameter1, fYmd, tYmd, docuTitle, principal);
            return ResponseEntity.ok(rows);
        } catch (AccessDeniedException ade) {
            return errorResponse(HttpStatus.FORBIDDEN, ade.getMessage());
        } catch (IllegalArgumentException iae) {
            return errorResponse(HttpStatus.BAD_REQUEST, iae.getMessage());
        }
    }

    @GetMapping("/api/systemmanagement/fw-notice-check/detail")
    @ResponseBody
    public ResponseEntity<?> detail(
            @RequestParam(name = "sysId", required = false) String sysId,
            @RequestParam(name = "boardNo") String boardNo,
            @RequestParam(name = "parameter1", required = false) String parameter1,
            @RequestParam(name = "docuNo") Long docuNo,
            @AuthenticationPrincipal Object principalObj) {
        try {
            UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
            return ResponseEntity.ok(noticeCheckService.getCheckDetail(sysId, boardNo, parameter1, docuNo, principal));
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
}
