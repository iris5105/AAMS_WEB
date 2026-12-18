package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.domain.systemmanagement.dto.NoticeFileDto;
import com.kfp.aams.domain.systemmanagement.service.NoticeFileService;
import com.kfp.aams.domain.systemmanagement.service.NoticeFileService.DownloadFileData;
import com.kfp.aams.menu.dto.MenuDto;
import com.kfp.aams.menu.service.MenuService;
import java.nio.charset.StandardCharsets;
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
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 첨부파일관리 화면 (W_NOTICE_FILE / 9521)
 */
@Controller
@RequiredArgsConstructor
public class NoticeFileController {

    private final NoticeFileService noticeFileService;
    private final MenuService menuService;

    @GetMapping({ "/views/w_notice_file", "/views/systemmanagement/w_notice_file" })
    public String view(Model model) {
        MenuDto menu = menuService.getMenuByPgmId("W_NOTICE_FILE");
        if (menu != null) {
            model.addAttribute("fullpgm2", menu.getFullpgm2());
        } else {
            model.addAttribute("fullpgm2", "사무관리 > 시스템관리 > 일정 및 공지관리 > 9521 첨부파일관리 [W_NOTICE_FILE]");
        }
        return "views/systemmanagement/w_notice_file";
    }

    @GetMapping("/api/systemmanagement/w-notice-file/list")
    @ResponseBody
    public ResponseEntity<List<NoticeFileDto>> list(
            @RequestParam(name = "status", required = false, defaultValue = "1") String status) {
        return ResponseEntity.ok(noticeFileService.getList(status));
    }

    @PostMapping("/api/systemmanagement/w-notice-file/delete-db")
    @ResponseBody
    public ResponseEntity<?> deleteDbRows(@RequestBody List<NoticeFileDto> rows) {
        try {
            return ResponseEntity.ok(noticeFileService.deleteDbRows(rows));
        } catch (IllegalArgumentException iae) {
            return errorResponse(HttpStatus.BAD_REQUEST, iae.getMessage());
        }
    }

    @PostMapping("/api/systemmanagement/w-notice-file/delete-files")
    @ResponseBody
    public ResponseEntity<?> deleteServerFiles(@RequestBody List<NoticeFileDto> rows) {
        try {
            return ResponseEntity.ok(noticeFileService.deleteServerFiles(rows));
        } catch (IllegalArgumentException iae) {
            return errorResponse(HttpStatus.BAD_REQUEST, iae.getMessage());
        }
    }

    @GetMapping("/api/systemmanagement/w-notice-file/download")
    public ResponseEntity<?> download(
            @RequestParam(name = "fileName") String fileName,
            @RequestParam(name = "serverPath") String serverPath,
            @RequestParam(name = "orgFileName", required = false) String orgFileName,
            @RequestParam(name = "compression", required = false, defaultValue = "0") String compression,
            @RequestParam(name = "inline", required = false, defaultValue = "true") boolean inline) {
        try {
            DownloadFileData data = noticeFileService.loadFileForDownload(fileName, serverPath, orgFileName, compression);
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
        } catch (IllegalStateException ise) {
            return errorResponse(HttpStatus.NOT_FOUND, ise.getMessage());
        }
    }

    private ResponseEntity<Map<String, Object>> errorResponse(HttpStatus status, String message) {
        Map<String, Object> err = new LinkedHashMap<>();
        err.put("success", false);
        err.put("message", message != null ? message : "요청 처리 중 오류가 발생했습니다.");
        return ResponseEntity.status(status).body(err);
    }
}
