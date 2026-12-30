package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.jasper.JasperReportProvider;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010h1ReportRowDto;
import com.kfp.aams.domain.dailyadvisory.mapper.Ja010h1Mapper;
import com.kfp.aams.domain.dailyadvisory.mapper.Ja010hMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 자산 명세표 (W_JA010H1) JasperReports Provider.
 * - reportKey: "ja010h1"
 */
@Slf4j
@Service
public class Ja010h1JasperReportService implements JasperReportProvider {

    private static final String JRXML_PATH = "reports/ja010h1_asset.jrxml";
    private static final DateTimeFormatter PRINTED_AT_FMT = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm:ss");

    private final Ja010h1Mapper ja010h1Mapper;
    private final Ja010hMapper ja010hMapper;
    private final JasperReportEngine engine;

    @Autowired
    public Ja010h1JasperReportService(
            Ja010h1Mapper ja010h1Mapper,
            Ja010hMapper ja010hMapper,
            JasperReportEngine engine) {
        this.ja010h1Mapper = ja010h1Mapper;
        this.ja010hMapper = ja010hMapper;
        this.engine = engine;
    }

    /** 단위 테스트 호환 생성자 */
    public Ja010h1JasperReportService(
            Ja010h1Mapper ja010h1Mapper,
            Ja010hMapper ja010hMapper,
            KoreanReportFontResolver fontResolver) {
        this(ja010h1Mapper, ja010hMapper, JasperReportEngine.createStandalone(fontResolver));
    }

    @Override
    public String getReportKey() {
        return "ja010h1";
    }

    @Override
    public RdReportService.ExportResult generate(JasperReportRequest request) throws Exception {
        return generateReport(
                request.getCorpGr(),
                request.getDate("ymd"),
                request.get("fundCd"),
                request.get("fundNm"),
                request.getFormat());
    }

    public RdReportService.ExportResult generateReport(
            String corpGr,
            LocalDate ymd,
            String fundCd,
            String fundNm,
            String format) throws Exception {

        Map<String, Object> header = ja010h1Mapper.selectJa010h1Header(corpGr, ymd, fundCd);
        List<Ja010h1ReportRowDto> stockRows = ja010h1Mapper.selectJa010h1StockRows(corpGr, ymd, fundCd);
        List<Ja010h1ReportRowDto> bondRows = ja010h1Mapper.selectJa010h1BondRows(corpGr, ymd, fundCd);
        List<Ja010h1ReportRowDto> etcRows = ja010h1Mapper.selectJa010h1EtcRows(corpGr, ymd, fundCd);
        Map<String, Object> cashSummary = ja010h1Mapper.selectJa010h1CashSummary(corpGr, ymd, fundCd);

        List<Ja010h1ReportRowDto> allRows = new ArrayList<>();
        if (stockRows != null) allRows.addAll(stockRows);
        if (bondRows != null) allRows.addAll(bondRows);
        if (etcRows != null) allRows.addAll(etcRows);

        String fundNmDisplay = extractString(header, "FUND_NM");
        if (fundNmDisplay.isBlank()) {
            fundNmDisplay = (fundNm != null && !fundNm.isBlank() ? fundNm.trim() : "") + "( " + (fundCd != null ? fundCd : "") + " )";
        }
        String gijunYmd = extractString(header, "GIJUN_YMD");
        if (gijunYmd.isBlank() && ymd != null) {
            gijunYmd = ymd.toString().replace("-", ".");
        }

        log.info("[JA010H1-JASPER] corpGr={}, ymd={}, fundCd={}, stock={}, bond={}, etc={}, format={}",
                corpGr, ymd, fundCd,
                stockRows != null ? stockRows.size() : 0,
                bondRows != null ? bondRows.size() : 0,
                etcRows != null ? etcRows.size() : 0,
                format);

        String companyName = ja010hMapper != null ? ja010hMapper.selectCompanyName(corpGr) : "";

        return renderReport(
                corpGr, companyName, fundCd, fundNm, fundNmDisplay, gijunYmd,
                extractString(header, "SEOLJ_YMD"),
                extractBigDecimal(header, "GIJUN_GA"),
                extractString(header, "SEC_NM"),
                extractBigDecimal(header, "NAV"),
                extractBigDecimal(header, "SUIK_PER"),
                extractBigDecimal(header, "PJ_AEK"),
                extractBigDecimal(header, "A0402"),
                extractBigDecimal(cashSummary, "D_AEK"),
                extractBigDecimal(cashSummary, "D2_AEK"),
                extractBigDecimalNullable(cashSummary, "PER"),
                allRows, format);
    }

    public RdReportService.ExportResult renderReport(
            String corpGr,
            String companyName,
            String fundCd,
            String fundNm,
            String fundNmDisplay,
            String gijunYmd,
            String seoljYmd,
            BigDecimal gijunGa,
            String secNm,
            BigDecimal nav,
            BigDecimal suikPer,
            BigDecimal pjAek,
            BigDecimal a0402,
            BigDecimal dAek,
            BigDecimal d2Aek,
            BigDecimal cashPer,
            List<Ja010h1ReportRowDto> rows,
            String format) throws Exception {

        Map<String, Object> params = new HashMap<>();
        params.put("REPORT_TITLE", "자산 명세표");
        params.put("COMPANY_NAME", companyName != null && !companyName.isBlank() ? companyName : "AAMS");
        params.put("CORP_GR", corpGr != null ? corpGr : "");
        params.put("PRINTED_AT", LocalDateTime.now().format(PRINTED_AT_FMT));
        params.put("FUND_NM_DISPLAY", fundNmDisplay != null ? fundNmDisplay : "");
        params.put("GIJUN_YMD", gijunYmd != null ? gijunYmd : "");
        params.put("SEOLJ_YMD", seoljYmd != null ? seoljYmd : "");
        params.put("GIJUN_GA", gijunGa != null ? gijunGa : BigDecimal.ZERO);
        params.put("SEC_NM", secNm != null ? secNm : "");
        params.put("NAV", nav != null ? nav : BigDecimal.ZERO);
        params.put("SUIK_PER", suikPer != null ? suikPer : BigDecimal.ZERO);
        params.put("PJ_AEK", pjAek != null ? pjAek : BigDecimal.ZERO);
        params.put("A0402", a0402 != null ? a0402 : BigDecimal.ZERO);
        params.put("D_AEK", dAek != null ? dAek : BigDecimal.ZERO);
        params.put("D2_AEK", d2Aek != null ? d2Aek : BigDecimal.ZERO);
        params.put("CASH_PER", cashPer);

        String ymdClean = JasperReportEngine.cleanCompactYmd(gijunYmd);
        String safeFundNm = JasperReportEngine.sanitizeFilename(fundNm, "자산명세표");
        String baseName = ymdClean + "_" + safeFundNm + "(" + (fundCd != null ? fundCd : "") + ")";

        return engine.fillAndExport(JRXML_PATH, params, rows, baseName, format);
    }

    private String extractString(Map<String, Object> map, String key) {
        if (map == null || map.get(key) == null) return "";
        return String.valueOf(map.get(key)).trim();
    }

    private BigDecimal extractBigDecimal(Map<String, Object> map, String key) {
        BigDecimal v = extractBigDecimalNullable(map, key);
        return v != null ? v : BigDecimal.ZERO;
    }

    private BigDecimal extractBigDecimalNullable(Map<String, Object> map, String key) {
        if (map == null || map.get(key) == null) return null;
        Object val = map.get(key);
        if (val instanceof BigDecimal bd) return bd;
        if (val instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        try {
            return new BigDecimal(val.toString().trim());
        } catch (Exception e) {
            return null;
        }
    }
}
