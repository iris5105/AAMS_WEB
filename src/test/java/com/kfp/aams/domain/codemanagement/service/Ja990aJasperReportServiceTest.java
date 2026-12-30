package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.common.jasper.CommonJasperReportService;
import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.domain.codemanagement.dto.Ja990aReportRowDto;
import com.kfp.aams.domain.codemanagement.mapper.Ja990aMapper;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class Ja990aJasperReportServiceTest {
    private final Ja990aMapper mapper = mock(Ja990aMapper.class);
    private final CommonJasperReportService service = new CommonJasperReportService(List.of(
            new Ja990aJasperReportService(mapper,
                    JasperReportEngine.createStandalone(new KoreanReportFontResolver()))));

    @Test
    void companyReportRendersCompanyColumnsAndGroupFooter() throws Exception {
        var row = row();
        row.setCorpGr("2402");
        row.setCompanyName("회사명 샘플");
        when(mapper.selectCompanyReportRows("AA")).thenReturn(List.of(row));

        assertThat(service.getRequiredProgramId("ja990a_corp")).isEqualTo("W_JA990A");
        assertThat(html("ja990a_corp")).contains("2402", "회사명 샘플", "세부코드 샘플", "대분류 샘플");
    }

    @Test
    void commonReportRendersDetailAndGroupFooterAndExportsPdf() throws Exception {
        when(mapper.selectCommonReportRows("AA")).thenReturn(List.of(row()));

        assertThat(html("ja990a_common")).contains("세부코드 샘플", "대분류 샘플").doesNotContain("회사명");
        var pdf = service.generate(request("ja990a_common", "pdf"));
        assertThat(pdf.getData()).startsWith((byte) '%', (byte) 'P', (byte) 'D', (byte) 'F');
    }

    private String html(String key) throws Exception {
        return new String(service.generate(request(key, "html")).getData(), StandardCharsets.UTF_8);
    }

    private JasperReportRequest request(String key, String format) {
        return new JasperReportRequest(key, "2402", format, Map.of("grCd", "AA"));
    }

    private Ja990aReportRowDto row() {
        var row = new Ja990aReportRowDto();
        row.setGr("AA");
        row.setGrName("대분류 샘플");
        row.setSebuCd("01");
        row.setSebuCdNm("세부코드 샘플");
        return row;
    }
}
