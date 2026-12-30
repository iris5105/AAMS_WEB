package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.common.jasper.JasperReportDataMasker;
import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1ReportRowDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1YmdBlockDto;
import com.kfp.aams.domain.dailyadvisory.mapper.Uzm0hyMapper;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 계좌(종목)별 주간 운용현황 (W_JA020K1) JasperReports 생성 서비스.
 * 공통 엔진 {@link JasperReportEngine} 위임 구조.
 */
@Slf4j
@Service
public class Ja020k1JasperReportService {

    private static final String JRXML_PATH = "reports/ja020k1_weekly.jrxml";

    private final Uzm0hyMapper uzm0hyMapper;
    private final JasperReportEngine engine;

    @Autowired
    public Ja020k1JasperReportService(Uzm0hyMapper uzm0hyMapper, JasperReportEngine engine) {
        this.uzm0hyMapper = uzm0hyMapper;
        this.engine = engine;
    }

    /** 단위 테스트 호환 생성자 */
    public Ja020k1JasperReportService(Uzm0hyMapper uzm0hyMapper, KoreanReportFontResolver fontResolver) {
        this(uzm0hyMapper, JasperReportEngine.createStandalone(fontResolver));
    }

    public RdReportService.ExportResult generateReport(
            String corpGr,
            String fundCd,
            String fundNm,
            String guganText,
            String fymd,
            String tymd,
            String format) throws Exception {

        String fymdClean = JasperReportEngine.cleanCompactYmd(fymd);
        String tymdClean = JasperReportEngine.cleanCompactYmd(tymd);
        List<Ja020k1ReportRowDto> rows = uzm0hyMapper.selectJa020k1ReportRows(corpGr, fundCd, fymdClean, tymdClean);
        if (rows == null) {
            rows = Collections.emptyList();
        }
        String companyName = uzm0hyMapper.selectCompanyName(corpGr);

        log.info("[JA020K1-JASPER] corpGr={}, fundCd={}, period={}~{}, rows={}, format={}",
                corpGr, fundCd, fymdClean, tymdClean, rows.size(), format);

        return renderReport(corpGr, companyName, fundCd, fundNm, guganText, fymdClean, tymdClean, rows, format);
    }

    public RdReportService.ExportResult renderReport(
            String corpGr,
            String companyName,
            String fundCd,
            String fundNm,
            String guganText,
            String fymdClean,
            String tymdClean,
            List<Ja020k1ReportRowDto> rows,
            String format) throws Exception {

        List<Ja020k1ReportRowDto> safeRows = rows != null ? rows : Collections.emptyList();

        String resolvedFundNm = (fundNm != null && !fundNm.isBlank()) ? fundNm.trim() : "";
        String resolvedSeriesNm = "";
        if (!safeRows.isEmpty()) {
            Ja020k1ReportRowDto first = safeRows.get(0);
            if (resolvedFundNm.isEmpty() && first.getFundNm() != null) {
                resolvedFundNm = first.getFundNm().trim();
            }
            if (first.getSeriesNm() != null && !first.getSeriesNm().isBlank()) {
                resolvedSeriesNm = first.getSeriesNm().trim();
            }
        }

        StringBuilder titleBuilder = new StringBuilder();
        if (!resolvedFundNm.isEmpty()) {
            titleBuilder.append(JasperReportDataMasker.maskFundNm(resolvedFundNm)).append(" ");
        }
        if (fundCd != null && !fundCd.isBlank()) {
            titleBuilder.append("[").append(fundCd.trim()).append("] ");
        }
        if (!resolvedSeriesNm.isEmpty()) {
            titleBuilder.append(resolvedSeriesNm).append(" ");
        }
        titleBuilder.append("주간 운용현황");

        Map<String, Object> params = new HashMap<>();
        params.put("REPORT_TITLE", titleBuilder.toString());
        params.put("GUGAN_TEXT", guganText != null ? guganText : "");

        List<Ja020k1YmdBlockDto> blocks = groupByYmd(safeRows);
        String safeFundNm = JasperReportEngine.sanitizeFilename(resolvedFundNm, "주간운용현황");
        String baseName = tymdClean + "_" + safeFundNm + "(" + (fundCd != null ? fundCd : "") + ")";

        return engine.fillAndExport(JRXML_PATH, params, blocks, baseName, format);
    }

    private List<Ja020k1YmdBlockDto> groupByYmd(List<Ja020k1ReportRowDto> rows) {
        if (rows == null || rows.isEmpty()) return Collections.emptyList();
        Map<String, List<Ja020k1ReportRowDto>> grouped = new LinkedHashMap<>();
        for (Ja020k1ReportRowDto row : rows) {
            grouped.computeIfAbsent(row.getYmd() != null ? row.getYmd() : "", k -> new ArrayList<>()).add(row);
        }
        List<Ja020k1YmdBlockDto> result = new ArrayList<>(grouped.size());
        for (List<Ja020k1ReportRowDto> ymdRows : grouped.values()) {
            result.add(Ja020k1YmdBlockDto.fromRows(ymdRows));
        }
        return result;
    }
}
