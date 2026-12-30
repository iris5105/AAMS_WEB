package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.common.service.JasperReportExportSupport;
import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.domain.systemmanagement.dto.HistoryReportRowDto;
import com.kfp.aams.domain.systemmanagement.mapper.HistoryManageMapper;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HistoryJasperReportServiceTest {
    private static final LocalDate FROM = LocalDate.of(2026, 12, 1);
    private static final LocalDate TO = LocalDate.of(2026, 12, 29);
    private final HistoryManageMapper mapper = mock(HistoryManageMapper.class);
    private final HistoryJasperReportService service = new HistoryJasperReportService(
            mapper, new JasperReportExportSupport(new KoreanReportFontResolver()));

    @Test
    void printsAllLinesOfLongWorkDetailsAndRetainsCategoryOrder() throws Exception {
        String subject = IntStream.rangeClosed(1, 100)
                .mapToObj(number -> "HISTORY_LINE_%03d".formatted(number))
                .collect(Collectors.joining("\n"));
        when(mapper.selectHistoryReport("2026.12.01", "2026.12.29", "%")).thenReturn(List.of(
                row("A", "업무 이력", "첫 작업", subject),
                row("B", "운영 이력", "다음 작업", "추가 작업 내용")));

        var result = service.generate(FROM, TO, "%", "html");
        String html = new String(result.getData(), StandardCharsets.UTF_8);

        assertThat(result.getFilename()).isEqualTo("시스템이력관리_20261201_20261229_전체.html");
        assertThat(html).containsSubsequence("업무 이력 시스템 작업일지", "첫 작업", "HISTORY_LINE_001", "HISTORY_LINE_100",
                "운영 이력 시스템 작업일지", "다음 작업", "추가 작업 내용");
        assertThat(html.contains("JR_PAGE_ANCHOR_0_2")).isTrue();
    }

    @Test
    void displaysAnEmptyReportForTheRequestedPeriod() throws Exception {
        String html = new String(service.generate(FROM, TO, "A", "html").getData(), StandardCharsets.UTF_8);

        assertThat(html).contains("2026.12.01 - 2026.12.29", "조회된 이력이 없습니다.");
    }

    private HistoryReportRowDto row(String code, String category, String title, String subject) {
        var row = new HistoryReportRowDto();
        row.setYmd("2026.12.29");
        row.setSebuCd(code);
        row.setSebuCdNm(category);
        row.setTitle(title);
        row.setBasis("작업 요청서");
        row.setSubject(subject);
        return row;
    }
}
