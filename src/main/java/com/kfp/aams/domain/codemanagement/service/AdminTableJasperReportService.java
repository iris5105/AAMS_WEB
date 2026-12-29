package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.common.service.JasperHtmlExportSupport;
import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.codemanagement.dto.AdminTableReportDto;
import com.kfp.aams.domain.codemanagement.mapper.AdminTableMapper;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRPropertiesUtil;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.SimpleJasperReportsContext;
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
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminTableJasperReportService {
    private static final int ORACLE_IN_LIMIT = 1000;
    private static final int A4_INDEX_ROWS_PER_COLUMN = 52;
    private static final DateTimeFormatter PRINT_TIME = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm:ss");

    private final AdminTableMapper mapper;
    private final KoreanReportFontResolver fontResolver;
    private final Map<Layout, JasperReport> compiledReports = new java.util.EnumMap<>(Layout.class);

    @Transactional(readOnly = true)
    public RdReportService.ExportResult generateReport(List<String> tableNames, String format, Layout layout) throws Exception {
        List<String> names = tableNames.stream().filter(name -> !name.isBlank()).distinct().toList();
        if (names.isEmpty()) {
            throw new IllegalArgumentException("출력할 테이블을 선택하세요.");
        }

        var tables = new ArrayList<AdminTableReportDto.Table>();
        for (int start = 0; start < names.size(); start += ORACLE_IN_LIMIT) {
            int end = Math.min(start + ORACLE_IN_LIMIT, names.size());
            tables.addAll(mapper.selectReportTables(names.subList(start, end)));
        }
        if (names.size() > ORACLE_IN_LIMIT) {
            tables.sort(Comparator.comparing(AdminTableReportDto.Table::getSelectTable));
        }

        List<Row> rows = new ArrayList<>();
        int section = 0;
        for (var table : tables) {
            int columnsSection = ++section;
            var columns = mapper.selectReportColumns(table.getSelectTable(), layout == Layout.A4);
            for (var column : columns) {
                rows.add(new Row(columnsSection, false, table.getTableInfo(), column.getColumnId(),
                        column.getColumnName(), column.getColumnType(), column.getColumnLength(),
                        column.getColComment(), null, column.getNullable(), false, null));
            }
            if (columns.isEmpty()) {
                rows.add(new Row(columnsSection, false, table.getTableInfo(), null,
                        null, null, null, null, null, null, false, null));
            }

            var indexes = mapper.selectReportIndexes(table.getSelectTable());
            if (layout == Layout.A4) {
                section = addA4IndexPages(rows, section, indexes);
            } else {
                int indexSection = ++section;
                for (var index : indexes) {
                    rows.add(indexRow(indexSection, index, false, null));
                }
                if (indexes.isEmpty()) {
                    rows.add(indexRow(indexSection, null, false, null));
                }
            }
        }

        JasperPrint print = JasperFillManager.fillReport(getCompiledReport(layout),
                Map.of("PRINTED_AT", LocalDateTime.now().format(PRINT_TIME)), new JRBeanCollectionDataSource(rows));
        String baseName = layout.fileName;
        return switch (format.toLowerCase(Locale.ROOT)) {
            case "html" -> new RdReportService.ExportResult(JasperHtmlExportSupport.exportHtml(print),
                    baseName + ".html", "text/html; charset=UTF-8");
            case "pdf" -> write(print, pdfExporter(), baseName + ".pdf", "application/pdf");
            case "excel" -> {
                var exporter = new JRXlsxExporter();
                var configuration = new SimpleXlsxReportConfiguration();
                configuration.setDetectCellType(true);
                configuration.setRemoveEmptySpaceBetweenRows(true);
                exporter.setConfiguration(configuration);
                yield write(print, exporter, baseName + ".xlsx",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            }
            case "word" -> write(print, new JRDocxExporter(), baseName + ".docx",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
            case "ppt" -> write(print, new JRPptxExporter(), baseName + ".pptx",
                    "application/vnd.openxmlformats-officedocument.presentationml.presentation");
            default -> throw new IllegalArgumentException("지원하지 않는 내보내기 형식입니다.");
        };
    }

    private int addA4IndexPages(List<Row> rows, int section, List<AdminTableReportDto.IndexColumn> indexes) {
        if (indexes.isEmpty()) {
            rows.add(indexRow(++section, null, false, null));
            return section;
        }
        for (int start = 0; start < indexes.size(); start += 2 * A4_INDEX_ROWS_PER_COLUMN) {
            int indexSection = ++section;
            int rightStart = Math.min(start + A4_INDEX_ROWS_PER_COLUMN, indexes.size());
            int end = Math.min(rightStart + A4_INDEX_ROWS_PER_COLUMN, indexes.size());
            for (int left = start; left < rightStart; left++) {
                int right = rightStart + left - start;
                rows.add(indexRow(indexSection, indexes.get(left), rightStart < end,
                        right < end ? indexes.get(right) : null));
            }
        }
        return section;
    }

    private Row indexRow(int section, AdminTableReportDto.IndexColumn index, boolean rightHeading,
                         AdminTableReportDto.IndexColumn rightIndex) {
        if (index == null) {
            return new Row(section, true, null, null, null, null, null, null, null, null, false, null);
        }
        return new Row(section, true, null, null, index.getTablespaceName(), index.getIndexName(),
                index.getUniq(), index.getColumnName(), index.getColumnPosition(), null, rightHeading, rightIndex);
    }

    private synchronized JasperReport getCompiledReport(Layout layout) throws Exception {
        JasperReport report = compiledReports.get(layout);
        if (report == null) {
            try (InputStream input = new ClassPathResource(layout.template).getInputStream()) {
                report = JasperCompileManager.compileReport(input);
                compiledReports.put(layout, report);
            }
        }
        return report;
    }

    private JRPdfExporter pdfExporter() {
        var context = new SimpleJasperReportsContext();
        var font = fontResolver.resolveRegularFont();
        if (font != null) {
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

    public enum Layout {
        A4("reports/admin_table_a4.jrxml", "TABLE_LAYOUT"),
        RD("reports/admin_table_rd.jrxml", "TABLE_LAYOUT_RD");

        private final String template;
        private final String fileName;

        Layout(String template, String fileName) {
            this.template = template;
            this.fileName = fileName;
        }
    }

    @Value
    public static class Row {
        int section;
        Boolean indexPage;
        String tableInfo;
        Integer columnId;
        String firstText;
        String secondText;
        String thirdText;
        String lastText;
        Integer columnPosition;
        String nullable;
        Boolean rightHeading;
        AdminTableReportDto.IndexColumn rightIndex;
    }
}
