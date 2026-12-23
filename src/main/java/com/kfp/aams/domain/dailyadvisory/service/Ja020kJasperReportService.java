package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1110FundBlockDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1110ReportRowDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1120FundBlockDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1120ReportRowDto;
import com.kfp.aams.domain.dailyadvisory.mapper.Ja020kMapper;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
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
 * 일(종목)별 운용현황 (W_JA020K) JasperReports 생성 서비스.
 * - 자료구분 1110 (공모주 우선배정 고위험고수익투자신탁 운용현황) -> reports/ja020k_1110.jrxml
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class Ja020kJasperReportService {

    private static final String JRXML_1110_PATH = "reports/ja020k_1110.jrxml";
    private static final String JRXML_1120_PATH = "reports/ja020k_1120.jrxml";
    private static final String TITLE_1110 = "공모주 우선배정 고위험고수익투자신탁 운용현황";
    private static final String TITLE_1120 = "고위험고수익채권투자신탁 운용 현황";
    private static final String TITLE_OTHER = "기관일임 운용 현황";
    private static final float HTML_PREVIEW_ZOOM_RATIO = 1.5f;

    private final Ja020kMapper ja020kMapper;
    private final KoreanReportFontResolver fontResolver;

    private volatile JasperReport compiled1110Report;
    private volatile JasperReport compiled1120Report;

    public RdReportService.ExportResult generate1110Report(
            String corpGr,
            String seriesGb,
            String ymd,
            String format) throws Exception {

        String ymdClean = cleanCompactYmd(ymd);
        List<Ja020k1110ReportRowDto> rows = ja020kMapper.selectJa020k1110ReportRows(corpGr, ymdClean, seriesGb);
        if (rows == null) {
            rows = Collections.emptyList();
        }

        log.info("[JA020K-1110-JASPER] corpGr={}, seriesGb={}, ymd={}, rows={}, format={}",
                corpGr, seriesGb, ymdClean, rows.size(), format);

        return render1110Report(ymdClean, rows, format);
    }

    /**
     * 테스트 및 재사용을 위한 순수 렌더링 메서드 (DB 호출 분리)
     */
    public RdReportService.ExportResult render1110Report(
            String ymdStr,
            List<Ja020k1110ReportRowDto> rows,
            String format) throws Exception {

        configureKoreanPdfFont();

        String ymdClean = cleanCompactYmd(ymdStr);

        Map<String, Object> params = new HashMap<>();
        params.put("REPORT_TITLE", TITLE_1110);
        params.put("YMD_TEXT", formatDotYmd(ymdClean));

        List<Ja020k1110ReportRowDto> safeRows = rows != null ? rows : Collections.emptyList();
        List<Ja020k1110FundBlockDto> blocks = groupByFund(safeRows);
        JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(blocks);
        JasperPrint jasperPrint = JasperFillManager.fillReport(getCompiled1110Report(), params, dataSource);

        String baseName = ymdClean + "_주간운용현황(공모)";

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

        byte[] pdfBytes = exportPdf(jasperPrint, TITLE_1110);
        return new RdReportService.ExportResult(pdfBytes, baseName + ".pdf", "application/pdf");
    }

    public RdReportService.ExportResult generate1120Report(
            String corpGr,
            String seriesGb,
            String ymd,
            String format) throws Exception {

        String ymdClean = cleanCompactYmd(ymd);
        List<Ja020k1120ReportRowDto> rows = ja020kMapper.selectJa020k1120ReportRows(corpGr, ymdClean, seriesGb);
        if (rows == null) {
            rows = Collections.emptyList();
        }

        log.info("[JA020K-1120-JASPER] corpGr={}, seriesGb={}, ymd={}, rows={}, format={}",
                corpGr, seriesGb, ymdClean, rows.size(), format);

        return render1120Report(ymdClean, rows, format);
    }

    public RdReportService.ExportResult generateOtherReport(
            String corpGr,
            String seriesGb,
            String ymd,
            String format) throws Exception {

        String ymdClean = cleanCompactYmd(ymd);
        List<Ja020k1120ReportRowDto> rows = ja020kMapper.selectJa020k1120ReportRows(corpGr, ymdClean, seriesGb);
        if (rows == null) {
            rows = Collections.emptyList();
        }

        log.info("[JA020K-OTHER-JASPER] corpGr={}, seriesGb={}, ymd={}, rows={}, format={}",
                corpGr, seriesGb, ymdClean, rows.size(), format);

        return renderOtherReport(ymdClean, rows, format);
    }

    /**
     * 테스트 및 재사용을 위한 1120 순수 렌더링 메서드 (DB 호출 분리)
     */
    public RdReportService.ExportResult render1120Report(
            String ymdStr,
            List<Ja020k1120ReportRowDto> rows,
            String format) throws Exception {
        return renderBondStyleReport(ymdStr, rows, format, TITLE_1120, "주간운용현황(사모)");
    }

    /**
     * 테스트 및 재사용을 위한 기타(기관일임) 순수 렌더링 메서드 (DB 호출 분리)
     */
    public RdReportService.ExportResult renderOtherReport(
            String ymdStr,
            List<Ja020k1120ReportRowDto> rows,
            String format) throws Exception {
        return renderBondStyleReport(ymdStr, rows, format, TITLE_OTHER, "주간운용현황(일임)");
    }

    private RdReportService.ExportResult renderBondStyleReport(
            String ymdStr,
            List<Ja020k1120ReportRowDto> rows,
            String format,
            String reportTitle,
            String fileLabel) throws Exception {

        configureKoreanPdfFont();

        String ymdClean = cleanCompactYmd(ymdStr);

        Map<String, Object> params = new HashMap<>();
        params.put("REPORT_TITLE", reportTitle);
        params.put("YMD_TEXT", formatDotYmd(ymdClean));

        List<Ja020k1120ReportRowDto> safeRows = rows != null ? rows : Collections.emptyList();
        List<Ja020k1120FundBlockDto> blocks = group1120ByFund(safeRows);
        JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(blocks);
        JasperPrint jasperPrint = JasperFillManager.fillReport(getCompiled1120Report(), params, dataSource);

        String baseName = ymdClean + "_" + fileLabel;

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

        byte[] pdfBytes = exportPdf(jasperPrint, reportTitle);
        return new RdReportService.ExportResult(pdfBytes, baseName + ".pdf", "application/pdf");
    }

    private JasperReport getCompiled1110Report() throws Exception {
        if (compiled1110Report != null) {
            return compiled1110Report;
        }
        synchronized (this) {
            if (compiled1110Report == null) {
                ClassPathResource resource = new ClassPathResource(JRXML_1110_PATH);
                try (InputStream in = resource.getInputStream()) {
                    compiled1110Report = JasperCompileManager.compileReport(in);
                }
            }
        }
        return compiled1110Report;
    }

    private JasperReport getCompiled1120Report() throws Exception {
        if (compiled1120Report != null) {
            return compiled1120Report;
        }
        synchronized (this) {
            if (compiled1120Report == null) {
                ClassPathResource resource = new ClassPathResource(JRXML_1120_PATH);
                try (InputStream in = resource.getInputStream()) {
                    compiled1120Report = JasperCompileManager.compileReport(in);
                }
            }
        }
        return compiled1120Report;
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

    private byte[] exportPdf(JasperPrint jasperPrint, String title) throws Exception {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            JRPdfExporter exporter = new JRPdfExporter();
            exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
            exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(out));
            SimplePdfExporterConfiguration config = new SimplePdfExporterConfiguration();
            config.setMetadataAuthor("AAMS");
            config.setMetadataTitle(title);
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

    private List<Ja020k1110FundBlockDto> groupByFund(List<Ja020k1110ReportRowDto> rows) {
        if (rows == null || rows.isEmpty()) {
            return Collections.emptyList();
        }
        Map<String, List<Ja020k1110ReportRowDto>> grouped = new LinkedHashMap<>();
        for (Ja020k1110ReportRowDto row : rows) {
            String key = row.getFund() != null ? row.getFund() : "";
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
        }
        List<Ja020k1110FundBlockDto> result = new ArrayList<>(grouped.size());
        for (List<Ja020k1110ReportRowDto> fundRows : grouped.values()) {
            result.add(Ja020k1110FundBlockDto.fromRows(fundRows));
        }
        return result;
    }

    private List<Ja020k1120FundBlockDto> group1120ByFund(List<Ja020k1120ReportRowDto> rows) {
        if (rows == null || rows.isEmpty()) {
            return Collections.emptyList();
        }
        Map<String, List<Ja020k1120ReportRowDto>> grouped = new LinkedHashMap<>();
        for (Ja020k1120ReportRowDto row : rows) {
            String key = row.getFund() != null ? row.getFund() : "";
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
        }
        List<Ja020k1120FundBlockDto> result = new ArrayList<>(grouped.size());
        for (List<Ja020k1120ReportRowDto> fundRows : grouped.values()) {
            result.add(Ja020k1120FundBlockDto.fromRows(fundRows));
        }
        return result;
    }

    private String cleanCompactYmd(String raw) {
        if (raw == null) return "";
        String digits = raw.replaceAll("[^0-9]", "");
        return digits.length() >= 8 ? digits.substring(0, 8) : digits;
    }

    private String formatDotYmd(String compact) {
        if (compact == null || compact.length() != 8) return compact != null ? compact : "";
        return compact.substring(0, 4) + "." + compact.substring(4, 6) + "." + compact.substring(6, 8);
    }
}
