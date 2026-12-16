package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.common.dto.DddwDto;
import com.kfp.aams.common.service.DddwService;
import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.systemmanagement.dto.HistoryManageDto;
import com.kfp.aams.domain.systemmanagement.service.HistoryManageService;
import com.kfp.aams.menu.dto.MenuDto;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

@Controller
@RequiredArgsConstructor
public class HistoryManageController {

    private static final DateTimeFormatter YMD_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final HistoryManageService historyManageService;
    private final MenuService menuService;
    private final WorkDateService workDateService;
    private final DddwService dddwService;

    @GetMapping({ "/views/w_history", "/views/systemmanagement/w_history", "/views/dba/w_history" })
    public String view(
            @AuthenticationPrincipal Object principalObj,
            @RequestParam(name = "corpGr", required = false) String paramCorpGr,
            @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr,
            @CookieValue(name = "corpGr", required = false) String cookieCorpGr,
            Model model) {
        String corpGr = resolveCorpGr(paramCorpGr, savedCorpGr, cookieCorpGr, principalObj);
        String workDate = (corpGr != null && !corpGr.isBlank())
                ? workDateService.getWorkDateOrDefault(corpGr)
                : "";
        // PB w_history.wue_lastinst: 조회기준일 = 작업일자 - 12개월
        String initialYmd = workDate;
        if (workDate != null && workDate.length() == 8) {
            try {
                initialYmd = LocalDate.parse(workDate, YMD_FMT).minusMonths(12).format(YMD_FMT);
            } catch (Exception ignored) {
            }
        }

        MenuDto menu = menuService.getMenuByPgmId("W_HISTORY");
        if (menu != null) {
            model.addAttribute("fullpgm2", menu.getFullpgm2());
        } else {
            model.addAttribute("fullpgm2", "사무관리 > 시스템관리 > 9312 시스템 이력관리 [W_HISTORY]");
        }
        model.addAttribute("corpGr", corpGr);
        model.addAttribute("workDate", workDate);
        model.addAttribute("initialYmd", initialYmd);
        return "views/systemmanagement/w_history";
    }

    @GetMapping("/api/systemmanagement/w-history/sebu-options")
    @ResponseBody
    public ResponseEntity<List<DddwDto>> sebuOptions(
            @AuthenticationPrincipal Object principalObj,
            @RequestParam(name = "corpGr", required = false) String paramCorpGr,
            @CookieValue(name = "savedCorpGr", required = false) String savedCorpGr,
            @CookieValue(name = "corpGr", required = false) String cookieCorpGr,
            HttpSession session) {
        String corpGr = resolveCorpGr(paramCorpGr, savedCorpGr, cookieCorpGr, principalObj);
        return ResponseEntity.ok(dddwService.getDddwList("sebu_cd", 1, corpGr, "", null, session));
    }

    @GetMapping("/api/systemmanagement/w-history/list")
    @ResponseBody
    public ResponseEntity<List<HistoryManageDto>> list(@RequestParam String ymd) {
        return ResponseEntity.ok(historyManageService.getList(ymd));
    }

    @GetMapping("/api/systemmanagement/w-history/search")
    @ResponseBody
    public ResponseEntity<List<HistoryManageDto>> search(@RequestParam String keyword) {
        return ResponseEntity.ok(historyManageService.searchByKeyword(keyword));
    }

    @GetMapping("/api/systemmanagement/w-history/clob")
    @ResponseBody
    public ResponseEntity<Map<String, String>> getClob(@RequestParam String bfname) {
        return ResponseEntity.ok(Map.of("clobS", historyManageService.getClob(bfname)));
    }

    @PostMapping("/api/systemmanagement/w-history/save")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> save(@RequestBody List<HistoryManageDto> rows) {
        return ResponseEntity.ok(historyManageService.saveAll(rows));
    }

    @PostMapping("/api/systemmanagement/w-history/file")
    @ResponseBody
    public ResponseEntity<Map<String, String>> uploadFile(
            @RequestParam String bfname,
            @RequestParam("file") MultipartFile file) throws IOException {
        return ResponseEntity.ok(historyManageService.uploadFile(bfname, file));
    }

    @DeleteMapping("/api/systemmanagement/w-history/file")
    @ResponseBody
    public ResponseEntity<Void> deleteFile(@RequestParam String bfname) {
        historyManageService.deleteFile(bfname);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/api/systemmanagement/w-history/file/download")
    public ResponseEntity<byte[]> downloadFile(@RequestParam String bfname) throws IOException, SQLException {
        HistoryManageService.FileDownloadResult result = historyManageService.downloadFile(bfname);
        if (result == null) {
            return ResponseEntity.notFound().build();
        }
        String encoded = URLEncoder.encode(result.getFilename(), StandardCharsets.UTF_8).replace("+", "%20");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDisposition(ContentDisposition.attachment().filename(encoded).build());
        return ResponseEntity.ok().headers(headers).body(result.getBytes());
    }

    private String resolveCorpGr(String paramCorpGr, String savedCorpGr, String cookieCorpGr, Object principalObj) {
        if (paramCorpGr != null && !paramCorpGr.isBlank()) return paramCorpGr.trim();
        if (savedCorpGr != null && !savedCorpGr.isBlank()) return savedCorpGr.trim();
        if (cookieCorpGr != null && !cookieCorpGr.isBlank()) return cookieCorpGr.trim();
        if (principalObj instanceof UserPrincipal p && p.getCorpGr() != null && !p.getCorpGr().isBlank()) {
            return p.getCorpGr().trim();
        }
        return null;
    }
}
