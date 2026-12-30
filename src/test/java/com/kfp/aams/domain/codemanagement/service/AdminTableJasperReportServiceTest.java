package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.common.service.JasperReportExportSupport;
import com.kfp.aams.domain.codemanagement.dto.AdminTableReportDto;
import com.kfp.aams.domain.codemanagement.mapper.AdminTableMapper;
import com.kfp.aams.domain.codemanagement.service.AdminTableJasperReportService.Layout;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminTableJasperReportServiceTest {
    private final AdminTableMapper mapper = mock(AdminTableMapper.class);
    private final AdminTableJasperReportService service =
            new AdminTableJasperReportService(mapper, new JasperReportExportSupport(new KoreanReportFontResolver()));

    @Test
    void a4RendersEveryIndexAcrossBothColumnsAndTheNextPage() throws Exception {
        var names = List.of("FIRST_TABLE", "SECOND_TABLE");
        when(mapper.selectReportTables(names)).thenReturn(names.stream().map(this::table).toList());
        when(mapper.selectReportColumns("FIRST_TABLE", true)).thenReturn(List.of(column()));
        when(mapper.selectReportIndexes("FIRST_TABLE")).thenReturn(
                IntStream.rangeClosed(1, 105).mapToObj(this::indexColumn).toList());

        String html = html(names, Layout.A4);

        assertThat(html).contains("FIRST_TABLE", "SECOND_TABLE", "not null", "INDEX_COL_052",
                "INDEX_COL_053", "INDEX_COL_104", "INDEX_COL_105", "width: 892.5px");
        assertThat(html.split("class=\"jrPage\"", -1)).hasSize(6);
    }

    @Test
    void rdViewRendersTwoLandscapePagesAndExportsAllJasperFormats() throws Exception {
        var names = List.of("FIRST_TABLE");
        when(mapper.selectReportTables(names)).thenReturn(List.of(table("FIRST_TABLE")));
        var required = column();
        required.setNullable("not");
        when(mapper.selectReportColumns("FIRST_TABLE", false)).thenReturn(List.of(required));
        when(mapper.selectReportIndexes("FIRST_TABLE")).thenReturn(List.of(indexColumn(1)));

        String html = html(names, Layout.RD);

        assertThat(html).contains("FIRST_TABLE", "샘플 컬럼", "INDEX_COL_001", "fitLandscapeToWidth", "#FFF0F0")
                .doesNotContain("not null");
        assertThat(html.split("class=\"jrPage\"", -1)).hasSize(3);
        assertThat(service.generateReport(names, "pdf", Layout.RD).getData())
                .startsWith((byte) '%', (byte) 'P', (byte) 'D', (byte) 'F');
        for (var format : Map.of("excel", ".xlsx", "word", ".docx", "ppt", ".pptx").entrySet()) {
            var file = service.generateReport(names, format.getKey(), Layout.RD);
            assertThat(file.getFilename()).isEqualTo("TABLE_LAYOUT_RD" + format.getValue());
            assertThat(file.getData()).startsWith((byte) 'P', (byte) 'K');
        }
    }

    private String html(List<String> names, Layout layout) throws Exception {
        return new String(service.generateReport(names, "html", layout).getData(), StandardCharsets.UTF_8);
    }

    private AdminTableReportDto.Table table(String name) {
        var table = new AdminTableReportDto.Table();
        table.setSelectTable(name);
        table.setTableInfo(name + " (USERS,2026.12.29) -> 테이블 설명");
        return table;
    }

    private AdminTableReportDto.Column column() {
        var column = new AdminTableReportDto.Column();
        column.setColumnId(1);
        column.setColumnName("sample_column");
        column.setColumnType("varchar2");
        column.setColumnLength("30");
        column.setNullable("not null");
        column.setColComment("샘플 컬럼");
        return column;
    }

    private AdminTableReportDto.IndexColumn indexColumn(int number) {
        var index = new AdminTableReportDto.IndexColumn();
        index.setTablespaceName("USERS");
        index.setIndexName("TEST_PK");
        index.setUniq("중복불가");
        index.setColumnPosition(number);
        index.setColumnName("INDEX_COL_%03d".formatted(number));
        return index;
    }
}
