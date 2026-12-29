package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.common.service.JasperHtmlExportSupport;
import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010qReportData;
import com.kfp.aams.domain.dailyadvisory.mapper.Ja010qMapper;
import com.kfp.aams.domain.dailyadvisory.mapper.Uzm0hyMapper;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import net.sf.jasperreports.engine.DefaultJasperReportsContext;
import net.sf.jasperreports.engine.JRPropertiesUtil;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.engine.export.JRPdfExporter;
import net.sf.jasperreports.engine.export.ooxml.JRDocxExporter;
import net.sf.jasperreports.engine.export.ooxml.JRPptxExporter;
import net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter;
import net.sf.jasperreports.export.Exporter;
import net.sf.jasperreports.export.ExporterInput;
import net.sf.jasperreports.export.OutputStreamExporterOutput;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.export.SimpleXlsxReportConfiguration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class Ja010qJasperReportService {

    private static final String TITLE = "투자일임계약 만기(중도해지) 성과수수료";
    private static final String TEMPLATE = "reports/ja010q_commission.jrxml";
    private static final DateTimeFormatter PRINT_TIME = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm:ss");

    private final Ja010qMapper mapper;
    private final Uzm0hyMapper companyMapper;
    private final KoreanReportFontResolver fontResolver;
    private volatile JasperReport compiledReport;

    public RdReportService.ExportResult generateReport(String corpGr, String fundCd, LocalDate startDate,
            LocalDate asOf, String format) throws Exception {
        Ja010qReportData.Contract contract = mapper.selectReportContract(corpGr, fundCd, asOf);
        boolean ipo = contract != null && "+J".equals(contract.getTargetJasan());
        Ja010qReportData.Commission commission = ipo ? mapper.selectReportCommission(corpGr, fundCd, asOf) : null;
        List<Ja010qReportData.Trade> trades = ipo
                ? mapper.selectReportTrades(corpGr, fundCd,
                        startDate != null ? startDate : LocalDate.parse(contract.getContractDate()), asOf)
                : List.of();

        Map<String, Object> params = new HashMap<>();
        params.put("TITLE", TITLE);
        params.put("CONTRACT", contract);
        params.put("IS_GENERAL", contract != null && "++".equals(contract.getTargetJasan()));
        params.put("IS_IPO", ipo);
        params.put("HAS_TRADES", !trades.isEmpty());
        params.put("COMMISSION", commission);
        params.put("COMPANY_NAME", companyMapper.selectCompanyName(corpGr));
        params.put("COMPANY_STAMP", readCompanyStamp(corpGr));
        params.put("PRINTED_AT", LocalDateTime.now().format(PRINT_TIME));
        BigDecimal excess = excess(contract);
        params.put("EXCESS", excess);
        params.put("GENERAL_FEE", fee(excess, contract == null ? null : contract.getSuccessPer()));
        // 원본 MRD 최종정산액은 계약 수수료율과 별도로 초과수익에 15%를 적용한다.
        params.put("FINAL_FEE", fee(excess, BigDecimal.valueOf(15)));

        List<Ja010qReportData.Trade> rows = ipo && trades.isEmpty() ? List.of(new Ja010qReportData.Trade()) : trades;
        JasperPrint print = JasperFillManager.fillReport(getCompiledReport(), params, new JRBeanCollectionDataSource(rows));
        String fundName = contract != null && contract.getFundNm() != null ? contract.getFundNm() : "성과보수상세";
        String base = asOf.format(DateTimeFormatter.BASIC_ISO_DATE) + "_"
                + fundName.replaceAll("[\\\\/:*?\"<>|]", "_") + "(" + fundCd.replaceAll("[\\\\/:*?\"<>|]", "_") + ")";
        return export(print, base, format);
    }

    private BigDecimal excess(Ja010qReportData.Contract contract) {
        if (contract == null || contract.getNav() == null || contract.getPrincipal() == null) {
            return null;
        }
        return contract.getNav().subtract(contract.getPrincipal());
    }

    private byte[] readCompanyStamp(String corpGr) throws Exception {
        if (!corpGr.matches("[0-9]{4}")) {
            return null;
        }
        var resource = new ClassPathResource("static/img/report/stamp_" + corpGr + ".png");
        if (!resource.exists()) {
            return null;
        }
        try (InputStream input = resource.getInputStream()) {
            return input.readAllBytes();
        }
    }

    private BigDecimal fee(BigDecimal excess, BigDecimal rate) {
        if (excess == null) {
            return null;
        }
        if (excess.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        return rate == null ? null : excess.multiply(rate).movePointLeft(2).setScale(-4, RoundingMode.DOWN);
    }

    private JasperReport getCompiledReport() throws Exception {
        if (compiledReport == null) {
            synchronized (this) {
                if (compiledReport == null) {
                    try (InputStream input = new ClassPathResource(TEMPLATE).getInputStream()) {
                        compiledReport = JasperCompileManager.compileReport(input);
                    }
                }
            }
        }
        return compiledReport;
    }

    private RdReportService.ExportResult export(JasperPrint print, String base, String format) throws Exception {
        String type = format == null ? "pdf" : format.trim().toLowerCase(Locale.ROOT);
        return switch (type) {
            case "html", "htm" -> new RdReportService.ExportResult(
                    JasperHtmlExportSupport.exportHtml(print), base + ".html", "text/html; charset=UTF-8");
            case "excel", "xlsx", "xls" -> {
                var exporter = new JRXlsxExporter();
                var config = new SimpleXlsxReportConfiguration();
                config.setDetectCellType(true);
                config.setRemoveEmptySpaceBetweenRows(true);
                exporter.setConfiguration(config);
                yield write(print, exporter, base + ".xlsx",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            }
            case "word", "doc", "docx" -> write(print, new JRDocxExporter(), base + ".docx",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
            case "ppt", "pptx" -> write(print, new JRPptxExporter(), base + ".pptx",
                    "application/vnd.openxmlformats-officedocument.presentationml.presentation");
            case "pdf" -> {
                configureKoreanPdfFont();
                yield write(print, new JRPdfExporter(), base + ".pdf", "application/pdf");
            }
            default -> throw new IllegalArgumentException("지원하지 않는 내보내기 형식입니다.");
        };
    }

    private RdReportService.ExportResult write(JasperPrint print,
            Exporter<ExporterInput, ?, ?, OutputStreamExporterOutput> exporter, String filename, String contentType)
            throws Exception {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            exporter.setExporterInput(new SimpleExporterInput(print));
            exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(output));
            exporter.exportReport();
            return new RdReportService.ExportResult(output.toByteArray(), filename, contentType);
        }
    }

    private void configureKoreanPdfFont() {
        var font = fontResolver.resolveRegularFont();
        if (font != null && font.isFile()) {
            String path = font.getAbsolutePath().replace('\\', '/');
            if (path.toLowerCase(Locale.ROOT).endsWith(".ttc")) {
                path += ",0";
            }
            JRPropertiesUtil properties = JRPropertiesUtil.getInstance(DefaultJasperReportsContext.getInstance());
            properties.setProperty("net.sf.jasperreports.default.pdf.font.name", path);
            properties.setProperty("net.sf.jasperreports.default.pdf.encoding", "Identity-H");
            properties.setProperty("net.sf.jasperreports.default.pdf.embedded", "true");
        }
    }
}
