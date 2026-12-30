package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.jasper.JasperReportProvider;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.JasperReportExportSupport;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.codemanagement.dto.AdminTableReportDto;
import com.kfp.aams.domain.codemanagement.mapper.AdminTableMapper;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 테이블 레이아웃 (Admin Table) JasperReports Provider.
 * - reportKey: "admin_table", "admin_table_a4", "admin_table_rd"
 */
@Service
public class AdminTableJasperReportService implements JasperReportProvider {

    private static final int ORACLE_IN_LIMIT = 1000;
    private static final int A4_INDEX_ROWS_PER_COLUMN = 52;
    private static final DateTimeFormatter PRINT_TIME = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm:ss");

    private final AdminTableMapper mapper;
    private final JasperReportEngine engine;

    @Autowired
    public AdminTableJasperReportService(AdminTableMapper mapper, JasperReportEngine engine) {
        this.mapper = mapper;
        this.engine = engine;
    }

    /** 단위 테스트 호환 생성자 */
    public AdminTableJasperReportService(AdminTableMapper mapper, JasperReportExportSupport exportSupport) {
        this(mapper, new JasperReportEngine(exportSupport));
    }

    @Override
    public String getReportKey() {
        return "admin_table";
    }

    @Override
    public String getRequiredProgramId() {
        return "W_ADMIN_TABLE";
    }

    @Override
    public Set<String> getReportKeys() {
        return Set.of("admin_table", "admin_table_a4", "admin_table_rd");
    }

    @Override
    @Transactional(readOnly = true)
    public RdReportService.ExportResult generate(JasperReportRequest request) throws Exception {
        String layoutParam = request.get("layout");
        Layout layout = ("admin_table_rd".equalsIgnoreCase(request.getReportKey())
                || "rd".equalsIgnoreCase(layoutParam)) ? Layout.RD : Layout.A4;
        List<String> tableNames = request.getCsvList("tableNames");
        if (tableNames.isEmpty()) {
            tableNames = request.getCsvList("tables");
        }
        return generateReport(tableNames, request.getFormat(), layout);
    }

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

        Map<String, Object> parameters = new HashMap<>();
        parameters.put("PRINTED_AT", LocalDateTime.now().format(PRINT_TIME));
        return engine.fillAndExport(layout.template, parameters, rows, layout.fileName, format);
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
