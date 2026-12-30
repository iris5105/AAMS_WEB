package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.domain.codemanagement.dto.ManualReportRowDto;
import com.kfp.aams.domain.codemanagement.mapper.ManualMapper;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ManualJasperReportServiceTest {

    @Test
    void showsEachManualTitleAndInstructionOnceWithAllDetails() throws Exception {
        var mapper = mock(ManualMapper.class);
        var first = row("상세 업무 1");
        first.setObjId("W_SAMPLE");
        first.setObjNo("0101");
        first.setObjHelp("프로그램 도움말");
        first.setDetailHighlight(1);
        var second = row("상세 업무 2");
        when(mapper.selectReportRows("2402", "2402sample")).thenReturn(List.of(first, second));
        var service = new ManualJasperReportService(mapper,
                JasperReportEngine.createStandalone(new KoreanReportFontResolver()));
        var request = new JasperReportRequest("manual", "2402", "html", Map.of("rt_key", "2402sample"));

        String html = new String(service.generate(request).getData(), StandardCharsets.UTF_8);

        assertThat(html).contains("재무회계 업무 매뉴얼", "0101 W_SAMPLE", "프로그램 도움말",
                "상세 업무 1", "상세 업무 2", "#E7E7FF");
        assertThat(html).containsOnlyOnce("업무 제목").containsOnlyOnce("공통 지침");
    }

    private ManualReportRowDto row(String detail) {
        var row = new ManualReportRowDto();
        row.setBun("재무회계");
        row.setManualRowid("sameManual");
        row.setTitle("업무 제목");
        row.setManualCwork("공통 지침");
        row.setDetailCwork(detail);
        return row;
    }
}
