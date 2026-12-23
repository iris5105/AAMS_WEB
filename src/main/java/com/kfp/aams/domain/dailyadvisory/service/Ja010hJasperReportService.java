package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010hIoRowDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010hJasanBlockDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010hReportRowDto;
import com.kfp.aams.domain.dailyadvisory.mapper.Ja010hMapper;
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
import java.util.Objects;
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
 * 자산명세표 (W_JA010H) JasperReports 생성 서비스.
 * - 기존 rd_ja010h.mrd (3개 쿼리: 보유종목 + SKT0GI/SKM0AG 요약 + SZT0IO 입출금) -> reports/ja010h_asset.jrxml
 * - 기존 rd_ja010h_coll.mrd -> reports/ja010h_coll.jrxml
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class Ja010hJasperReportService {

    private static final String ASSET_JRXML_PATH = "reports/ja010h_asset.jrxml";
    private static final String COLL_JRXML_PATH = "reports/ja010h_coll.jrxml";
    private static final float HTML_PREVIEW_ZOOM_RATIO = 1.5f;
    private static final DateTimeFormatter PRINTED_AT_FMT = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm:ss");

    private final Ja010hMapper ja010hMapper;
    private final KoreanReportFontResolver fontResolver;

    private volatile JasperReport compiledAssetReport;
    private volatile JasperReport compiledCollReport;

    public RdReportService.ExportResult generateReport(
            boolean isColl,
            String corpGr,
            LocalDate ymd,
            LocalDate bfYmd,
            String fundCd,
            String fundNm,
            String format) throws Exception {

        // 1. rd_ja010h.mrd 쿼리 1: 보유종목 + D+2일예수금
        List<Ja010hReportRowDto> rows = ja010hMapper.selectJa010hReportRows(corpGr, ymd, fundCd);
        if (rows == null) {
            rows = Collections.emptyList();
        }

        // 2. rd_ja010h.mrd 쿼리 2: 순자산총액 / 투자평잔 / 설정원본 (SKT0GI + SKM0AG)
        Map<String, Object> summary = ja010hMapper.selectJa010hSummary(corpGr, ymd, fundCd);
        BigDecimal sunJasanAek = extractBigDecimal(summary, "SUN_JASAN_AEK");
        if (sunJasanAek.compareTo(BigDecimal.ZERO) == 0 && !rows.isEmpty() && rows.get(0).getSunJasanAek() != null) {
            sunJasanAek = rows.get(0).getSunJasanAek();
        }
        BigDecimal pyungJan = extractBigDecimal(summary, "PYUNG_JAN");
        BigDecimal seoljAek = extractBigDecimal(summary, "SEOLJ_AEK");

        // 3. rd_ja010h.mrd 쿼리 3: 기간 중 입출금(원본증감) 내역 (SZM0IA + SZM0GI + SZT0IO)
        List<Ja010hIoRowDto> ioList = ja010hMapper.selectJa010hIoList(corpGr, ymd, fundCd);
        if (ioList == null) {
            ioList = Collections.emptyList();
        }

        String acctNo = "";
        String trCoNm = "";
        for (Ja010hReportRowDto row : rows) {
            if (acctNo.isEmpty() && row.getAcctNo() != null && !row.getAcctNo().isBlank()) {
                acctNo = row.getAcctNo().trim();
            }
            if (trCoNm.isEmpty() && row.getTrCoNm() != null && !row.getTrCoNm().isBlank()) {
                trCoNm = row.getTrCoNm().trim();
            }
            if (!acctNo.isEmpty() && !trCoNm.isEmpty()) {
                break;
            }
        }

        String companyName = ja010hMapper.selectCompanyName(corpGr);

        log.info("[JA010H-JASPER] isColl={}, corpGr={}, ymd={}, fundCd={}, rows={}, ioRows={}, format={}",
                isColl, corpGr, ymd, fundCd, rows.size(), ioList.size(), format);

        return renderReport(
                isColl,
                corpGr,
                companyName,
                fundCd,
                fundNm,
                acctNo,
                trCoNm,
                ymd != null ? ymd.toString() : "",
                bfYmd != null ? bfYmd.toString() : "",
                sunJasanAek,
                pyungJan,
                seoljAek,
                rows,
                ioList,
                format);
    }

    /**
     * 테스트 및 재사용을 위한 순수 렌더링 메서드 (DB 호출 분리)
     */
    public RdReportService.ExportResult renderReport(
            boolean isColl,
            String corpGr,
            String companyName,
            String fundCd,
            String fundNm,
            String acctNo,
            String trCoNm,
            String ymdStr,
            String bfYmdStr,
            BigDecimal sunJasanAek,
            BigDecimal pyungJan,
            BigDecimal seoljAek,
            List<Ja010hReportRowDto> rows,
            List<Ja010hIoRowDto> ioList,
            String format) throws Exception {

        configureKoreanPdfFont();

        String ymdClean = cleanCompactYmd(ymdStr);
        String bfYmdClean = cleanCompactYmd(bfYmdStr);
        List<Ja010hIoRowDto> safeIoList = ioList != null ? ioList : Collections.emptyList();

        Map<String, Object> params = new HashMap<>();
        params.put("REPORT_TITLE", isColl ? "자 산 현 황 (담보포함)" : "자 산 현 황");
        params.put("COMPANY_NAME", companyName != null && !companyName.isBlank() ? companyName : "AAMS");
        params.put("CORP_GR", corpGr != null ? corpGr : "");
        params.put("FUND_CD", fundCd != null ? fundCd : "");
        params.put("FUND_NM", fundNm != null ? fundNm : "");
        params.put("ACCT_NO", acctNo != null ? acctNo : "");
        params.put("TR_CO_NM", trCoNm != null ? trCoNm : "");
        params.put("YMD_TEXT", formatKoreanYmd(ymdClean));
        params.put("BF_YMD_TEXT", formatDotYmd(bfYmdClean));
        params.put("SUN_JASAN_AEK", sunJasanAek != null ? sunJasanAek : BigDecimal.ZERO);
        params.put("PYUNG_JAN", pyungJan != null ? pyungJan : BigDecimal.ZERO);
        params.put("SEOLJ_AEK", seoljAek != null ? seoljAek : BigDecimal.ZERO);
        params.put("IO_DATA_SOURCE", new JRBeanCollectionDataSource(safeIoList));
        params.put("HAS_IO_LIST", !safeIoList.isEmpty());
        params.put("PRINTED_AT", LocalDateTime.now().format(PRINTED_AT_FMT));

        List<Ja010hReportRowDto> safeRows = rows != null ? rows : Collections.emptyList();
        List<Ja010hJasanBlockDto> blocks = groupByJasan(safeRows);
        JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(blocks);
        JasperReport report = isColl ? getCompiledCollReport() : getCompiledAssetReport();
        JasperPrint jasperPrint = JasperFillManager.fillReport(report, params, dataSource);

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

        byte[] pdfBytes = exportPdf(jasperPrint, isColl);
        return new RdReportService.ExportResult(pdfBytes, baseName + ".pdf", "application/pdf");
    }

    private JasperReport getCompiledAssetReport() throws Exception {
        if (compiledAssetReport != null) {
            return compiledAssetReport;
        }
        synchronized (this) {
            if (compiledAssetReport == null) {
                compiledAssetReport = compileFromClasspath(ASSET_JRXML_PATH);
            }
        }
        return compiledAssetReport;
    }

    private JasperReport getCompiledCollReport() throws Exception {
        if (compiledCollReport != null) {
            return compiledCollReport;
        }
        synchronized (this) {
            if (compiledCollReport == null) {
                compiledCollReport = compileFromClasspath(COLL_JRXML_PATH);
            }
        }
        return compiledCollReport;
    }

    private JasperReport compileFromClasspath(String path) throws Exception {
        ClassPathResource resource = new ClassPathResource(path);
        try (InputStream in = resource.getInputStream()) {
            return JasperCompileManager.compileReport(in);
        }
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

    private byte[] exportPdf(JasperPrint jasperPrint, boolean isColl) throws Exception {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            JRPdfExporter exporter = new JRPdfExporter();
            exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
            exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(out));
            SimplePdfExporterConfiguration config = new SimplePdfExporterConfiguration();
            config.setMetadataAuthor("AAMS");
            config.setMetadataTitle(isColl ? "자산명세표 (담보포함)" : "자산명세표");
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

    private List<Ja010hJasanBlockDto> groupByJasan(List<Ja010hReportRowDto> rows) {
        if (rows == null || rows.isEmpty()) {
            return Collections.emptyList();
        }
        List<Ja010hJasanBlockDto> blocks = new ArrayList<>();
        String currentKey = rows.get(0).getJasanNm();
        List<Ja010hReportRowDto> currentList = new ArrayList<>();
        for (Ja010hReportRowDto row : rows) {
            if (!Objects.equals(currentKey, row.getJasanNm())) {
                blocks.add(Ja010hJasanBlockDto.fromRows(currentKey, currentList));
                currentKey = row.getJasanNm();
                currentList = new ArrayList<>();
            }
            currentList.add(row);
        }
        if (!currentList.isEmpty()) {
            blocks.add(Ja010hJasanBlockDto.fromRows(currentKey, currentList));
        }
        return blocks;
    }

    private BigDecimal extractBigDecimal(Map<String, Object> map, String key) {
        if (map == null || map.get(key) == null) {
            return BigDecimal.ZERO;
        }
        Object val = map.get(key);
        if (val instanceof BigDecimal bd) {
            return bd;
        }
        if (val instanceof Number n) {
            return BigDecimal.valueOf(n.doubleValue());
        }
        try {
            return new BigDecimal(val.toString().trim());
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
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

    private String formatKoreanYmd(String compact) {
        if (compact == null || compact.length() != 8) return compact != null ? compact : "";
        return compact.substring(0, 4) + "년 " + compact.substring(4, 6) + "월 " + compact.substring(6, 8) + "일";
    }
}
