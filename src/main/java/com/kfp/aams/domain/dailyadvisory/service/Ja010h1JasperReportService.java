package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010h1ReportRowDto;
import com.kfp.aams.domain.dailyadvisory.mapper.Ja010h1Mapper;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.DefaultJasperReportsContext;
import net.sf.jasperreports.engine.JRPropertiesUtil;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.engine.export.HtmlExporter;
import net.sf.jasperreports.engine.export.JRPdfExporter;
import net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleHtmlExporterOutput;
import net.sf.jasperreports.export.SimpleHtmlReportConfiguration;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.export.SimplePdfExporterConfiguration;
import net.sf.jasperreports.export.SimpleXlsxReportConfiguration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

/**
 * 자산 명세표 (W_JA010H1) JasperReports 생성 서비스.
 * - 기존 rd_ja010h1.mrd (5개 쿼리: 헤더 + 주식 + 채권 + 기타 + 예수금) -> reports/ja010h1_asset.jrxml
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class Ja010h1JasperReportService {

    private static final String JRXML_PATH = "reports/ja010h1_asset.jrxml";
    private static final float HTML_PREVIEW_ZOOM_RATIO = 1.5f;
    private static final DateTimeFormatter PRINTED_AT_FMT = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm:ss");

    private final Ja010h1Mapper ja010h1Mapper;
    private final com.kfp.aams.domain.dailyadvisory.mapper.Ja010hMapper ja010hMapper;
    private final KoreanReportFontResolver fontResolver;

    private volatile JasperReport compiledReport;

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
                corpGr,
                companyName,
                fundCd,
                fundNm,
                fundNmDisplay,
                gijunYmd,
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
                allRows,
                format);
    }

    /**
     * 테스트 및 재사용을 위한 순수 렌더링 메서드 (DB 호출 분리)
     */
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

        configureKoreanPdfFont();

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

        List<Ja010h1ReportRowDto> safeRows = rows != null ? rows : Collections.emptyList();
        JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(safeRows);
        JasperPrint jasperPrint = JasperFillManager.fillReport(getCompiledReport(), params, dataSource);

        String ymdClean = cleanCompactYmd(gijunYmd);
        String safeFundNm = (fundNm != null && !fundNm.isBlank())
                ? fundNm.trim().replaceAll("[\\\\/:*?\"<>|]", "_")
                : "자산명세표";
        String baseName = ymdClean + "_" + safeFundNm + "(" + (fundCd != null ? fundCd : "") + ")";

        String fmt = format == null ? "pdf" : format.trim().toLowerCase(Locale.ROOT);
        if (fmt.contains("htm")) {
            byte[] htmlBytes = exportHtml(jasperPrint);
            return new RdReportService.ExportResult(htmlBytes, baseName + ".html", "text/html; charset=UTF-8");
        }
        if (fmt.contains("xls") || fmt.contains("excel")) {
            byte[] xlsxBytes = exportXlsx(jasperPrint);
            return new RdReportService.ExportResult(
                    xlsxBytes,
                    baseName + ".xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        }

        byte[] pdfBytes = exportPdf(jasperPrint);
        return new RdReportService.ExportResult(pdfBytes, baseName + ".pdf", "application/pdf");
    }

    private JasperReport getCompiledReport() throws Exception {
        if (compiledReport != null) {
            return compiledReport;
        }
        synchronized (this) {
            if (compiledReport == null) {
                ClassPathResource resource = new ClassPathResource(JRXML_PATH);
                try (InputStream in = resource.getInputStream()) {
                    compiledReport = JasperCompileManager.compileReport(in);
                }
            }
        }
        return compiledReport;
    }

    private void configureKoreanPdfFont() {
        File regularFont = fontResolver.resolveRegularFont();
        if (regularFont != null && regularFont.isFile()) {
            JRPropertiesUtil props = JRPropertiesUtil.getInstance(DefaultJasperReportsContext.getInstance());
            String fontPath = regularFont.getAbsolutePath().replace("\\", "/");
            if (fontPath.toLowerCase(Locale.ROOT).endsWith(".ttc")) {
                fontPath = fontPath + ",0";
            }
            props.setProperty("net.sf.jasperreports.default.pdf.font.name", fontPath);
            props.setProperty("net.sf.jasperreports.default.pdf.encoding", "Identity-H");
            props.setProperty("net.sf.jasperreports.default.pdf.embedded", "true");
        }
    }

    private byte[] exportPdf(JasperPrint jasperPrint) throws Exception {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            JRPdfExporter exporter = new JRPdfExporter();
            exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
            exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(out));
            SimplePdfExporterConfiguration config = new SimplePdfExporterConfiguration();
            config.setMetadataAuthor("AAMS");
            config.setMetadataTitle("자산 명세표");
            exporter.setConfiguration(config);
            exporter.exportReport();
            return out.toByteArray();
        }
    }

    private byte[] exportHtml(JasperPrint jasperPrint) throws Exception {
        return com.kfp.aams.common.service.JasperHtmlExportSupport.exportHtml(jasperPrint, HTML_PREVIEW_ZOOM_RATIO);
    }

    private byte[] exportXlsx(JasperPrint jasperPrint) throws Exception {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            JRXlsxExporter exporter = new JRXlsxExporter();
            exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
            exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(out));
            SimpleXlsxReportConfiguration config = new SimpleXlsxReportConfiguration();
            config.setDetectCellType(true);
            config.setWhitePageBackground(false);
            config.setRemoveEmptySpaceBetweenRows(true);
            exporter.setConfiguration(config);
            exporter.exportReport();
            return out.toByteArray();
        }
    }

    private String extractString(Map<String, Object> map, String key) {
        if (map == null || map.get(key) == null) return "";
        return String.valueOf(map.get(key)).trim();
    }

    private BigDecimal extractBigDecimal(Map<String, Object> map, String key) {
        BigDecimal val = extractBigDecimalNullable(map, key);
        return val != null ? val : BigDecimal.ZERO;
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

    private String cleanCompactYmd(String raw) {
        if (raw == null) return "";
        String digits = raw.replaceAll("[^0-9]", "");
        return digits.length() >= 8 ? digits.substring(0, 8) : digits;
    }
}
