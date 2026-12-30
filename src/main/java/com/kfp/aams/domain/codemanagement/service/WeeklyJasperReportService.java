package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.jasper.JasperReportProvider;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.codemanagement.dto.WeeklyReportRowDto;
import com.kfp.aams.domain.codemanagement.mapper.WeeklyMapper;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WeeklyJasperReportService implements JasperReportProvider {

    private static final String STANDARD = "weekly";
    private static final String FOR_REPORTING = "weekly_rep";
    private static final DateTimeFormatter FULL_DATE = DateTimeFormatter.ofPattern("yyyy.MM.dd");
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("MM.dd");

    private final WeeklyMapper mapper;
    private final JasperReportEngine engine;

    @Override
    public String getReportKey() {
        return STANDARD;
    }

    @Override
    public Set<String> getReportKeys() {
        return Set.of(STANDARD, FOR_REPORTING);
    }

    @Override
    public String getRequiredProgramId() {
        return "W_WEEKLY_REPORT";
    }

    @Override
    public RdReportService.ExportResult generate(JasperReportRequest request) throws Exception {
        LocalDate ymd = request.getDate("ymd");
        String week = request.get("week");
        String staff = request.get("sb");
        String corpGr = request.getCorpGr();
        if (ymd == null || week == null || week.isBlank() || corpGr.isBlank()
                || staff == null || (staff.length() < 3 && !"%".equals(staff))) {
            throw new IllegalArgumentException("출력주와 담당자를 확인하세요.");
        }

        boolean reporting = FOR_REPORTING.equalsIgnoreCase(request.getReportKey());
        LocalDate cutoff = ymd.plusDays(7);
        List<Row> rows = new ArrayList<>();
        addSection(rows, false, mapper.selectReportRows(corpGr, staff, ymd, cutoff, false, false));
        addSection(rows, true, mapper.selectReportRows(corpGr, staff, ymd, cutoff, true, reporting));

        var params = new HashMap<String, Object>();
        params.put("reportTitle", week + (reporting ? "   업 무 보 고" : "   업 무 현 황"));
        params.put("thisWeekLabel", "◎ 이번주(" + ymd.format(FULL_DATE) + " ~ " + cutoff.format(SHORT_DATE)
                + ") 처리한 업무");
        params.put("nextWeekLabel", "◎ 다음주(" + cutoff.plusDays(1).format(FULL_DATE) + " ~ "
                + cutoff.plusDays(8).format(SHORT_DATE) + ") 처리할 업무");
        String baseName = ymd.format(FULL_DATE) + (reporting ? "_주간업무일지_보고용" : "_주간업무일지");
        String template = reporting ? "reports/weekly_rep.jrxml" : "reports/weekly.jrxml";
        return engine.fillAndExport(template, params, rows, baseName, request.getFormat());
    }

    private void addSection(List<Row> rows, boolean nextWeek, List<WeeklyReportRowDto> entries) {
        if (entries.isEmpty()) {
            rows.add(new Row(nextWeek, null));
            return;
        }
        for (var entry : entries) {
            rows.add(new Row(nextWeek, entry));
        }
    }

    @Value
    public static class Row {
        Boolean nextWeek;
        WeeklyReportRowDto entry;
    }
}
