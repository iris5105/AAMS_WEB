package com.kfp.aams.domain.systemmanagement.controller;

import com.kfp.aams.domain.systemmanagement.dto.Wlog02tColumnLogDto;
import com.kfp.aams.domain.systemmanagement.dto.Wlog02tTableLogDto;
import com.kfp.aams.domain.systemmanagement.service.Wlog02tLogListService;
import com.kfp.aams.menu.dto.MenuDto;
import com.kfp.aams.menu.service.MenuService;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 테이블 LOG 조회 화면 (W_WLOG02T_LOG_LIST / 9316)
 */
@Controller
@RequiredArgsConstructor
public class Wlog02tLogListController {

    private static final DateTimeFormatter DOT_YMD_FMT = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private final Wlog02tLogListService logListService;
    private final MenuService menuService;

    @GetMapping({ "/views/w_wlog02t_log_list", "/views/systemmanagement/w_wlog02t_log_list", "/views/sys/w_wlog02t_log_list" })
    public String view(Model model) {
        // PB w_wlog02t_log_list.wue_lastopen: log_stime = 당월 1일, log_etime = 오늘
        LocalDate today = LocalDate.now();
        String fYmd = today.withDayOfMonth(1).format(DOT_YMD_FMT);
        String tYmd = today.format(DOT_YMD_FMT);

        MenuDto menu = menuService.getMenuByPgmId("W_WLOG02T_LOG_LIST");
        if (menu != null) {
            model.addAttribute("fullpgm2", menu.getFullpgm2());
        } else {
            model.addAttribute("fullpgm2", "사무관리 > 시스템관리 > 프로그램(권한) 관리 및 시스템정보 > 9316 테이블 LOG 조회 [W_WLOG02T_LOG_LIST]");
        }
        model.addAttribute("fYmd", fYmd);
        model.addAttribute("tYmd", tYmd);
        return "views/systemmanagement/w_wlog02t_log_list";
    }

    @GetMapping("/api/systemmanagement/wlog02t/master")
    @ResponseBody
    public ResponseEntity<List<Wlog02tTableLogDto>> master(
            @RequestParam("fYmd") String fYmd,
            @RequestParam("tYmd") String tYmd,
            @RequestParam(name = "logUserId", defaultValue = "%") String logUserId,
            @RequestParam(name = "logUserName", defaultValue = "%") String logUserName,
            @RequestParam(name = "logGbs", defaultValue = "I,U,D") String logGbs,
            @RequestParam(name = "tableId", defaultValue = "%") String tableId) {
        return ResponseEntity.ok(logListService.getTableLogs(fYmd, tYmd, logUserId, logUserName, logGbs, tableId));
    }

    @GetMapping("/api/systemmanagement/wlog02t/detail")
    @ResponseBody
    public ResponseEntity<List<Wlog02tColumnLogDto>> detail(
            @RequestParam("corpGr") String corpGr,
            @RequestParam("logYmdt") String logYmdt,
            @RequestParam("logUser") String logUser,
            @RequestParam("logGb") String logGb,
            @RequestParam("tableId") String tableId,
            @RequestParam("serialNo") Long serialNo) {
        return ResponseEntity.ok(logListService.getColumnLogs(corpGr, logYmdt, logUser, logGb, tableId, serialNo));
    }
}
