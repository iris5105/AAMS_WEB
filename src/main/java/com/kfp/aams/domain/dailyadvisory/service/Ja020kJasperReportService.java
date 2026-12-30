package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.jasper.JasperReportProvider;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1110FundBlockDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1110ReportRowDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1120FundBlockDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1120ReportRowDto;
import com.kfp.aams.domain.dailyadvisory.mapper.Ja020kMapper;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 일(종목)별 운용현황 (W_JA020K) JasperReports Provider.
 * - reportKey: "ja020k" (seriesGb에 따라 1110 / 1120 / 기관일임 자동 분기)
 */
@Slf4j
@Service
public class Ja020kJasperReportService implements JasperReportProvider {

    private static final String JRXML_1110_PATH = "reports/ja020k_1110.jrxml";
    private static final String JRXML_1120_PATH = "reports/ja020k_1120.jrxml";
    private static final String TITLE_1110 = "공모주 우선배정 고위험고수익투자신탁 운용현황";
    private static final String TITLE_1120 = "고위험고수익채권투자신탁 운용 현황";
    private static final String TITLE_OTHER = "기관일임 운용 현황";

    private final Ja020kMapper ja020kMapper;
    private final JasperReportEngine engine;

    @Autowired
    public Ja020kJasperReportService(Ja020kMapper ja020kMapper, JasperReportEngine engine) {
        this.ja020kMapper = ja020kMapper;
        this.engine = engine;
    }

    /** 단위 테스트 호환 생성자 */
    public Ja020kJasperReportService(Ja020kMapper ja020kMapper, KoreanReportFontResolver fontResolver) {
        this(ja020kMapper, JasperReportEngine.createStandalone(fontResolver));
    }

    @Override
    public String getReportKey() {
        return "ja020k";
    }

    @Override
    public Set<String> getReportKeys() {
        return Set.of("ja020k", "ja020k_1110", "ja020k_1120");
    }

    @Override
    public RdReportService.ExportResult generate(JasperReportRequest request) throws Exception {
        String seriesGb = request.getOrDefault("seriesGb", "1110");
        String ymd = request.get("ymd");
        String corpGr = request.getCorpGr();
        String format = request.getFormat();

        if ("1110".equals(seriesGb)) {
            return generate1110Report(corpGr, seriesGb, ymd, format);
        }
        if ("1120".equals(seriesGb)) {
            return generate1120Report(corpGr, seriesGb, ymd, format);
        }
        return generateOtherReport(corpGr, seriesGb, ymd, format);
    }

    public RdReportService.ExportResult generate1110Report(
            String corpGr, String seriesGb, String ymd, String format) throws Exception {
        String ymdClean = JasperReportEngine.cleanCompactYmd(ymd);
        List<Ja020k1110ReportRowDto> rows = ja020kMapper.selectJa020k1110ReportRows(corpGr, ymdClean, seriesGb);
        log.info("[JA020K-1110-JASPER] corpGr={}, seriesGb={}, ymd={}, rows={}, format={}",
                corpGr, seriesGb, ymdClean, rows != null ? rows.size() : 0, format);
        return render1110Report(ymdClean, rows, format);
    }

    public RdReportService.ExportResult render1110Report(
            String ymdStr, List<Ja020k1110ReportRowDto> rows, String format) throws Exception {
        String ymdClean = JasperReportEngine.cleanCompactYmd(ymdStr);
        Map<String, Object> params = new HashMap<>();
        params.put("REPORT_TITLE", TITLE_1110);
        params.put("YMD_TEXT", JasperReportEngine.formatDotYmd(ymdClean));

        List<Ja020k1110FundBlockDto> blocks = group1110ByFund(rows);
        return engine.fillAndExport(JRXML_1110_PATH, params, blocks, ymdClean + "_주간운용현황(공모)", format);
    }

    public RdReportService.ExportResult generate1120Report(
            String corpGr, String seriesGb, String ymd, String format) throws Exception {
        String ymdClean = JasperReportEngine.cleanCompactYmd(ymd);
        List<Ja020k1120ReportRowDto> rows = ja020kMapper.selectJa020k1120ReportRows(corpGr, ymdClean, seriesGb);
        log.info("[JA020K-1120-JASPER] corpGr={}, seriesGb={}, ymd={}, rows={}, format={}",
                corpGr, seriesGb, ymdClean, rows != null ? rows.size() : 0, format);
        return render1120Report(ymdClean, rows, format);
    }

    public RdReportService.ExportResult generateOtherReport(
            String corpGr, String seriesGb, String ymd, String format) throws Exception {
        String ymdClean = JasperReportEngine.cleanCompactYmd(ymd);
        List<Ja020k1120ReportRowDto> rows = ja020kMapper.selectJa020k1120ReportRows(corpGr, ymdClean, seriesGb);
        log.info("[JA020K-OTHER-JASPER] corpGr={}, seriesGb={}, ymd={}, rows={}, format={}",
                corpGr, seriesGb, ymdClean, rows != null ? rows.size() : 0, format);
        return renderOtherReport(ymdClean, rows, format);
    }

    public RdReportService.ExportResult render1120Report(
            String ymdStr, List<Ja020k1120ReportRowDto> rows, String format) throws Exception {
        return renderBondStyleReport(ymdStr, rows, format, TITLE_1120, "주간운용현황(사모)");
    }

    public RdReportService.ExportResult renderOtherReport(
            String ymdStr, List<Ja020k1120ReportRowDto> rows, String format) throws Exception {
        return renderBondStyleReport(ymdStr, rows, format, TITLE_OTHER, "주간운용현황(일임)");
    }

    private RdReportService.ExportResult renderBondStyleReport(
            String ymdStr, List<Ja020k1120ReportRowDto> rows, String format, String reportTitle, String fileLabel)
            throws Exception {
        String ymdClean = JasperReportEngine.cleanCompactYmd(ymdStr);
        Map<String, Object> params = new HashMap<>();
        params.put("REPORT_TITLE", reportTitle);
        params.put("YMD_TEXT", JasperReportEngine.formatDotYmd(ymdClean));

        List<Ja020k1120FundBlockDto> blocks = group1120ByFund(rows);
        return engine.fillAndExport(JRXML_1120_PATH, params, blocks, ymdClean + "_" + fileLabel, format);
    }

    private List<Ja020k1110FundBlockDto> group1110ByFund(List<Ja020k1110ReportRowDto> rows) {
        if (rows == null || rows.isEmpty()) return Collections.emptyList();
        Map<String, List<Ja020k1110ReportRowDto>> grouped = new LinkedHashMap<>();
        for (Ja020k1110ReportRowDto row : rows) {
            grouped.computeIfAbsent(row.getFund() != null ? row.getFund() : "", k -> new ArrayList<>()).add(row);
        }
        List<Ja020k1110FundBlockDto> result = new ArrayList<>(grouped.size());
        for (List<Ja020k1110ReportRowDto> fundRows : grouped.values()) {
            result.add(Ja020k1110FundBlockDto.fromRows(fundRows));
        }
        return result;
    }

    private List<Ja020k1120FundBlockDto> group1120ByFund(List<Ja020k1120ReportRowDto> rows) {
        if (rows == null || rows.isEmpty()) return Collections.emptyList();
        Map<String, List<Ja020k1120ReportRowDto>> grouped = new LinkedHashMap<>();
        for (Ja020k1120ReportRowDto row : rows) {
            grouped.computeIfAbsent(row.getFund() != null ? row.getFund() : "", k -> new ArrayList<>()).add(row);
        }
        List<Ja020k1120FundBlockDto> result = new ArrayList<>(grouped.size());
        for (List<Ja020k1120ReportRowDto> fundRows : grouped.values()) {
            result.add(Ja020k1120FundBlockDto.fromRows(fundRows));
        }
        return result;
    }
}
