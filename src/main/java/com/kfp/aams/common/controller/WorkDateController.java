package com.kfp.aams.common.controller;

import com.kfp.aams.common.service.WorkDateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/common")
@RequiredArgsConstructor
public class WorkDateController {

    private final WorkDateService workDateService;

    @GetMapping("/input-date")
    public Map<String, String> getInputDate(@RequestParam("corpGr") String corpGr) {
        var cutoff = workDateService.getInputDate(corpGr);
        return Map.of("editFrom", cutoff == null ? "unavailable" : cutoff.toString());
    }

    /**
     * 회사그룹별 기준 작업일자 및 전영업일 공통 조회 API
     * GET /api/common/workdate?corpGr=2402
     */
    @GetMapping("/workdate")
    public ResponseEntity<Map<String, String>> getWorkDate(@RequestParam(name = "corpGr", required = false) String corpGr) {
        String workDate = workDateService.getWorkDateOrDefault(corpGr);
        String junyongDate = workDateService.getJunyongDateOrDefault(corpGr);
        return ResponseEntity.ok(Map.of(
                "workDate", workDate,
                "junyongDate", junyongDate,
                "workYmd", workDate,
                "junyongYmd", junyongDate
        ));
    }

    /**
     * 국가코드(nationCd)별 휴무일 목록 조회 API (SZX0HL)
     * GET /api/common/holidays?nationCd=US
     */
    @GetMapping("/holidays")
    public ResponseEntity<List<String>> getHolidays(@RequestParam(name = "nationCd", defaultValue = "KR") String nationCd) {
        return ResponseEntity.ok(workDateService.getHolidays(nationCd));
    }
}
