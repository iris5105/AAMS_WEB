package com.kfp.aams.common.service;

import java.io.ByteArrayOutputStream;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRPropertiesUtil;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.SimpleJasperReportsContext;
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
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JasperReportExportSupport {
    private final KoreanReportFontResolver fontResolver;

    public RdReportService.ExportResult export(JasperPrint print, String baseName, String format) throws Exception {
        String normalized = (format == null || format.isBlank()) ? "pdf" : format.trim().toLowerCase(Locale.ROOT);
        if (normalized.contains("htm")) {
            return new RdReportService.ExportResult(JasperHtmlExportSupport.exportHtml(print),
                    baseName + ".html", "text/html; charset=UTF-8");
        }
        if (normalized.contains("xls") || normalized.contains("excel")) {
            var exporter = new JRXlsxExporter();
            var configuration = new SimpleXlsxReportConfiguration();
            configuration.setDetectCellType(true);
            configuration.setWhitePageBackground(false);
            configuration.setRemoveEmptySpaceBetweenRows(true);
            exporter.setConfiguration(configuration);
            return write(print, exporter, baseName + ".xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        }
        if (normalized.contains("doc") || normalized.contains("word")) {
            return write(print, new JRDocxExporter(), baseName + ".docx",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        }
        if (normalized.contains("ppt")) {
            return write(print, new JRPptxExporter(), baseName + ".pptx",
                    "application/vnd.openxmlformats-officedocument.presentationml.presentation");
        }
        if (normalized.contains("pdf")) {
            return write(print, pdfExporter(), baseName + ".pdf", "application/pdf");
        }
        throw new IllegalArgumentException("지원하지 않는 내보내기 형식입니다: " + format);
    }

    public void configureDefaultKoreanPdfFont() {
        var font = fontResolver.resolveRegularFont();
        if (font != null && font.isFile()) {
            String path = font.getAbsolutePath().replace('\\', '/');
            if (path.toLowerCase(Locale.ROOT).endsWith(".ttc")) {
                path += ",0";
            }
            JRPropertiesUtil defaultProps = JRPropertiesUtil.getInstance(
                    net.sf.jasperreports.engine.DefaultJasperReportsContext.getInstance());
            defaultProps.setProperty("net.sf.jasperreports.default.pdf.font.name", path);
            defaultProps.setProperty("net.sf.jasperreports.default.pdf.encoding", "Identity-H");
            defaultProps.setProperty("net.sf.jasperreports.default.pdf.embedded", "true");
        }
    }

    private JRPdfExporter pdfExporter() {
        configureDefaultKoreanPdfFont();
        var context = new SimpleJasperReportsContext();
        var font = fontResolver.resolveRegularFont();
        if (font != null && font.isFile()) {
            String path = font.getAbsolutePath().replace('\\', '/');
            if (path.toLowerCase(Locale.ROOT).endsWith(".ttc")) {
                path += ",0";
            }
            JRPropertiesUtil properties = JRPropertiesUtil.getInstance(context);
            properties.setProperty("net.sf.jasperreports.default.pdf.font.name", path);
            properties.setProperty("net.sf.jasperreports.default.pdf.encoding", "Identity-H");
            properties.setProperty("net.sf.jasperreports.default.pdf.embedded", "true");
        }
        return new JRPdfExporter(context);
    }

    private RdReportService.ExportResult write(JasperPrint print,
            Exporter<ExporterInput, ?, ?, OutputStreamExporterOutput> exporter, String filename, String contentType)
            throws JRException {
        var output = new ByteArrayOutputStream();
        exporter.setExporterInput(new SimpleExporterInput(print));
        exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(output));
        exporter.exportReport();
        return new RdReportService.ExportResult(output.toByteArray(), filename, contentType);
    }

}
