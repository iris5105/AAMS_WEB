package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.domain.codemanagement.dto.WeeklyReportRowDto;
import com.kfp.aams.domain.codemanagement.mapper.WeeklyMapper;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class WeeklyJasperReportServiceTest {

    private static final LocalDate START = LocalDate.of(2026, 12, 28);
    private static final LocalDate CUTOFF = START.plusDays(7);

    private final WeeklyMapper mapper = mock(WeeklyMapper.class);
    private final WeeklyJasperReportService service = new WeeklyJasperReportService(mapper,
            JasperReportEngine.createStandalone(new KoreanReportFontResolver()));

    @Test
    void reportingRendersEachSectionWithItsOwnQueryAndShowsLongText() throws Exception {
        var completed = row("완료 업무", "상세 내용\n".repeat(20) + "상세 마지막 줄");
        when(mapper.selectReportRows("2402", "ABC", START, CUTOFF, false, false)).thenReturn(List.of(completed));
        when(mapper.selectReportRows("2402", "ABC", START, CUTOFF, true, true))
                .thenReturn(List.of(row("예정 업무", "다음 작업")));

        String html = html("weekly_rep", "ABC");
        assertThat(html).contains("업 무 보 고", "2026.12.28 ~ 01.04", "2027.01.05 ~ 01.12",
                "완료일자", "완료예정", "상세 마지막 줄", "예정 업무");
        assertThat(html.split("class=\"jrPage\"", -1)).hasSize(3);
    }

    @Test
    void standardReportKeepsBothSectionsWhenFirstHasNoRows() throws Exception {
        when(mapper.selectReportRows("2402", "%", START, CUTOFF, true, false))
                .thenReturn(List.of(row("다음 주 항목", "진행 예정")));

        String html = html("weekly", "%");
        assertThat(html).contains("업 무 현 황", "완료일자", "완료예정", "다음 주 항목");
        assertThat(html.split("class=\"jrPage\"", -1)).hasSize(3);
    }

    private String html(String key, String staff) throws Exception {
        var request = new JasperReportRequest(key, "2402", "html",
                Map.of("ymd", "2026.12.28", "week", "12월 5주", "sb", staff));
        return new String(service.generate(request).getData(), StandardCharsets.UTF_8);
    }

    private WeeklyReportRowDto row(String subject, String detail) {
        var row = new WeeklyReportRowDto();
        row.setSbCd("ABC");
        row.setUserNm("담당자");
        row.setSubject(subject);
        row.setDetail(detail);
        return row;
    }
}
