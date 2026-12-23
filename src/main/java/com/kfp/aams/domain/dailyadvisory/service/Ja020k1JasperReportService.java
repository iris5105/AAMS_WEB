package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1ReportRowDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1YmdBlockDto;
import com.kfp.aams.domain.dailyadvisory.mapper.Uzm0hyMapper;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
 * 계좌(종목)별 주간 운용현황 (W_JA020K1) JasperReports 생성 서비스.
 * - MyBatis List<Ja020k1ReportRowDto> -> JRBeanCollectionDataSource -> PDF/HTML/XLSX 출력
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class Ja020k1JasperReportService {

    private static final String JRXML_PATH = "reports/ja020k1_weekly.jrxml";
    private static final float HTML_PREVIEW_ZOOM_RATIO = 1.5f;
    private static final DateTimeFormatter PRINTED_AT_FMT = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm:ss");

    private final Uzm0hyMapper uzm0hyMapper;
    private final KoreanReportFontResolver fontResolver;

    private volatile JasperReport compiledReport;

    public RdReportService.ExportResult generateReport(
            String corpGr,
            String fundCd,
            String fundNm,
            String guganText,
            String fymd,
            String tymd,
            String format) throws Exception {

        String fymdClean = cleanCompactYmd(fymd);
        String tymdClean = cleanCompactYmd(tymd);
        List<Ja020k1ReportRowDto> rows = uzm0hyMapper.selectJa020k1ReportRows(corpGr, fundCd, fymdClean, tymdClean);
        if (rows == null) {
            rows = Collections.emptyList();
        }
        String companyName = uzm0hyMapper.selectCompanyName(corpGr);

        log.info("[JA020K1-JASPER] corpGr={}, fundCd={}, period={}~{}, rows={}, format={}",
                corpGr, fundCd, fymdClean, tymdClean, rows.size(), format);

        return renderReport(corpGr, companyName, fundCd, fundNm, guganText, fymdClean, tymdClean, rows, format);
    }

    /**
     * 테스트 및 재사용을 위한 순수 렌더링 메서드 (DB 호출 분리)
     */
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

        configureKoreanPdfFont();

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
            titleBuilder.append(resolvedFundNm).append(" ");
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
        JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(blocks);
        JasperPrint jasperPrint = JasperFillManager.fillReport(getCompiledReport(), params, dataSource);

        String safeFundNm = (fundNm != null && !fundNm.isBlank())
                ? fundNm.trim().replaceAll("[\\\\/:*?\"<>|]", "_")
                : "주간운용현황";
        String baseName = tymdClean + "_" + safeFundNm + "(" + (fundCd != null ? fundCd : "") + ")";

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
            config.setMetadataTitle("계좌(종목)별 주간 운용현황");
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

    private List<Ja020k1YmdBlockDto> groupByYmd(List<Ja020k1ReportRowDto> rows) {
        if (rows == null || rows.isEmpty()) {
            return Collections.emptyList();
        }
        Map<String, List<Ja020k1ReportRowDto>> grouped = new LinkedHashMap<>();
        for (Ja020k1ReportRowDto row : rows) {
            String key = row.getYmd() != null ? row.getYmd() : "";
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
        }
        List<Ja020k1YmdBlockDto> result = new ArrayList<>(grouped.size());
        for (List<Ja020k1ReportRowDto> ymdRows : grouped.values()) {
            result.add(Ja020k1YmdBlockDto.fromRows(ymdRows));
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
