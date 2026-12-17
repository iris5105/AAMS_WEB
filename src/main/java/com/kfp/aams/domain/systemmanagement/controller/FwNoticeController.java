package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.domain.systemmanagement.dto.FwNoticeAttachDto;
import com.kfp.aams.domain.systemmanagement.dto.FwNoticeDocuDto;
import com.kfp.aams.domain.systemmanagement.service.FwNoticeService;
import com.kfp.aams.domain.systemmanagement.service.FwNoticeService.DownloadFileData;
import com.kfp.aams.domain.systemmanagement.service.FwNoticeService.NoticeContext;
import com.kfp.aams.security.UserPrincipal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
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
import org.springframework.web.multipart.MultipartFile;

/**
 * 공지사항 등록 화면 (FW_W_NOTICE)
 * - 00023 / 9501 전체공지등록 (PARAMETER1='01', board_no='0000001')
 * - 00024 / 9503 회사별공지등록 (PARAMETER1='02', board_no='0000002')
 * - 00850 / 9505 IT개선사항 (PARAMETER1='11', board_no='0000011')
 */
@Controller
@RequiredArgsConstructor
public class FwNoticeController {

    private final FwNoticeService noticeService;

    @GetMapping({ "/views/fw_w_notice", "/views/systemmanagement/fw_w_notice" })
    public String view(
            @RequestParam(name = "pgmNo", required = false) String pgmNo,
            @RequestParam(name = "pgmGo", required = false) String pgmGo,
            @RequestParam(name = "boardNo", required = false) String boardNo,
            @AuthenticationPrincipal Object principalObj,
            Model model) {
        UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
        NoticeContext ctx = noticeService.resolveContext(pgmNo, pgmGo, boardNo, principal);
        LocalDate today = LocalDate.now();

        model.addAttribute("fullpgm2", ctx.fullpgm2());
        model.addAttribute("noticePgmNo", ctx.pgmNo());
        model.addAttribute("noticePgmGo", ctx.pgmGo());
        model.addAttribute("noticeBoardNo", ctx.boardNo());
        model.addAttribute("noticeParameter1", ctx.parameter1());
        model.addAttribute("noticeManageData", ctx.manageData());
        model.addAttribute("fYmd", today.minusDays(365).toString());
        model.addAttribute("tYmd", today.plusDays(365).toString());
        return "views/systemmanagement/fw_w_notice";
    }

    @GetMapping("/api/systemmanagement/fw-notice/init")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> init(
            @RequestParam(name = "pgmNo", required = false) String pgmNo,
            @RequestParam(name = "pgmGo", required = false) String pgmGo,
            @RequestParam(name = "boardNo", required = false) String boardNo,
            @AuthenticationPrincipal Object principalObj) {
        UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
        return ResponseEntity.ok(noticeService.getInitData(pgmNo, pgmGo, boardNo, principal));
    }

    @GetMapping("/api/systemmanagement/fw-notice/list")
    @ResponseBody
    public ResponseEntity<?> list(
            @RequestParam(name = "boardNo") String boardNo,
            @RequestParam(name = "fYmd", required = false) String fYmd,
            @RequestParam(name = "tYmd", required = false) String tYmd,
            @RequestParam(name = "docuTitle", required = false) String docuTitle,
            @AuthenticationPrincipal Object principalObj) {
        try {
            UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
            List<FwNoticeDocuDto> rows = noticeService.getList(boardNo, fYmd, tYmd, docuTitle, principal);
            return ResponseEntity.ok(rows);
        } catch (AccessDeniedException ade) {
            return errorResponse(HttpStatus.FORBIDDEN, ade.getMessage());
        } catch (IllegalArgumentException iae) {
            return errorResponse(HttpStatus.BAD_REQUEST, iae.getMessage());
        }
    }

    @GetMapping("/api/systemmanagement/fw-notice/detail")
    @ResponseBody
    public ResponseEntity<?> detail(
            @RequestParam(name = "sysId", required = false) String sysId,
            @RequestParam(name = "corpGr") String corpGr,
            @RequestParam(name = "boardNo") String boardNo,
            @RequestParam(name = "docuNo") Long docuNo,
            @AuthenticationPrincipal Object principalObj) {
        try {
            UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
            return ResponseEntity.ok(noticeService.getDocumentDetail(sysId, corpGr, boardNo, docuNo, principal));
        } catch (AccessDeniedException ade) {
            return errorResponse(HttpStatus.FORBIDDEN, ade.getMessage());
        } catch (IllegalArgumentException iae) {
            return errorResponse(HttpStatus.BAD_REQUEST, iae.getMessage());
        }
    }

    @PostMapping("/api/systemmanagement/fw-notice/save")
    @ResponseBody
    public ResponseEntity<?> save(
            @RequestBody FwNoticeDocuDto dto,
            @AuthenticationPrincipal Object principalObj) {
        try {
            UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
            return ResponseEntity.ok(noticeService.saveDocu(dto, principal));
        } catch (AccessDeniedException ade) {
            return errorResponse(HttpStatus.FORBIDDEN, ade.getMessage());
        } catch (IllegalArgumentException iae) {
            return errorResponse(HttpStatus.BAD_REQUEST, iae.getMessage());
        }
    }

    @PostMapping("/api/systemmanagement/fw-notice/delete")
    @ResponseBody
    public ResponseEntity<?> delete(
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal Object principalObj) {
        try {
            UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
            String sysId = body.get("sysId") != null ? String.valueOf(body.get("sysId")) : null;
            String corpGr = body.get("corpGr") != null ? String.valueOf(body.get("corpGr")) : null;
            String boardNo = body.get("boardNo") != null ? String.valueOf(body.get("boardNo")) : null;
            Long docuNo = body.get("docuNo") != null ? Long.valueOf(String.valueOf(body.get("docuNo"))) : null;
            return ResponseEntity.ok(noticeService.deleteDocu(sysId, corpGr, boardNo, docuNo, principal));
        } catch (AccessDeniedException ade) {
            return errorResponse(HttpStatus.FORBIDDEN, ade.getMessage());
        } catch (IllegalArgumentException iae) {
            return errorResponse(HttpStatus.BAD_REQUEST, iae.getMessage());
        }
    }

    @GetMapping("/api/systemmanagement/fw-notice/attachments")
    @ResponseBody
    public ResponseEntity<?> attachments(
            @RequestParam(name = "sysId", required = false) String sysId,
            @RequestParam(name = "corpGr") String corpGr,
            @RequestParam(name = "boardNo") String boardNo,
            @RequestParam(name = "docuNo") Long docuNo,
            @AuthenticationPrincipal Object principalObj) {
        try {
            UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
            List<FwNoticeAttachDto> list = noticeService.getAttachments(sysId, corpGr, boardNo, docuNo, principal);
            return ResponseEntity.ok(list);
        } catch (AccessDeniedException ade) {
            return errorResponse(HttpStatus.FORBIDDEN, ade.getMessage());
        } catch (IllegalArgumentException iae) {
            return errorResponse(HttpStatus.BAD_REQUEST, iae.getMessage());
        }
    }

    @PostMapping(value = "/api/systemmanagement/fw-notice/attachments/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseBody
    public ResponseEntity<?> uploadAttachments(
            @RequestParam(name = "sysId", required = false) String sysId,
            @RequestParam(name = "corpGr") String corpGr,
            @RequestParam(name = "boardNo") String boardNo,
            @RequestParam(name = "docuNo") Long docuNo,
            @RequestParam(name = "files") MultipartFile[] files,
            @AuthenticationPrincipal Object principalObj) {
        try {
            UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
            return ResponseEntity.ok(noticeService.uploadAttachments(sysId, corpGr, boardNo, docuNo, files, principal));
        } catch (AccessDeniedException ade) {
            return errorResponse(HttpStatus.FORBIDDEN, ade.getMessage());
        } catch (IllegalArgumentException iae) {
            return errorResponse(HttpStatus.BAD_REQUEST, iae.getMessage());
        } catch (IllegalStateException ise) {
            return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ise.getMessage());
        }
    }

    @GetMapping("/api/systemmanagement/fw-notice/attachments/download")
    public ResponseEntity<?> downloadAttachment(
            @RequestParam(name = "sysId", required = false) String sysId,
            @RequestParam(name = "corpGr") String corpGr,
            @RequestParam(name = "boardNo") String boardNo,
            @RequestParam(name = "docuNo") Long docuNo,
            @RequestParam(name = "attachSeq") Integer attachSeq,
            @RequestParam(name = "inline", required = false, defaultValue = "false") boolean inline,
            @AuthenticationPrincipal Object principalObj) {
        try {
            UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
            DownloadFileData data = noticeService.loadAttachmentForDownload(
                    sysId, corpGr, boardNo, docuNo, attachSeq, principal);

            ContentDisposition disposition = (inline ? ContentDisposition.inline() : ContentDisposition.attachment())
                    .filename(data.fileName(), StandardCharsets.UTF_8)
                    .build();

            MediaType mediaType = inline
                    ? MediaTypeFactory.getMediaType(data.fileName()).orElse(MediaType.APPLICATION_OCTET_STREAM)
                    : MediaType.APPLICATION_OCTET_STREAM;

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                    .contentType(mediaType)
                    .body(data.content());
        } catch (AccessDeniedException ade) {
            return errorResponse(HttpStatus.FORBIDDEN, ade.getMessage());
        } catch (IllegalArgumentException iae) {
            return errorResponse(HttpStatus.BAD_REQUEST, iae.getMessage());
        } catch (IllegalStateException ise) {
            return errorResponse(HttpStatus.NOT_FOUND, ise.getMessage());
        }
    }

    @PostMapping("/api/systemmanagement/fw-notice/attachments/delete")
    @ResponseBody
    public ResponseEntity<?> deleteAttachment(
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal Object principalObj) {
        try {
            UserPrincipal principal = (principalObj instanceof UserPrincipal up) ? up : null;
            String sysId = body.get("sysId") != null ? String.valueOf(body.get("sysId")) : null;
            String corpGr = body.get("corpGr") != null ? String.valueOf(body.get("corpGr")) : null;
            String boardNo = body.get("boardNo") != null ? String.valueOf(body.get("boardNo")) : null;
            Long docuNo = body.get("docuNo") != null ? Long.valueOf(String.valueOf(body.get("docuNo"))) : null;
            Integer attachSeq = body.get("attachSeq") != null ? Integer.valueOf(String.valueOf(body.get("attachSeq"))) : null;
            return ResponseEntity.ok(noticeService.deleteAttachment(sysId, corpGr, boardNo, docuNo, attachSeq, principal));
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
