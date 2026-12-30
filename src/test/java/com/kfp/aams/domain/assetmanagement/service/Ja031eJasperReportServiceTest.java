package com.kfp.aams.domain.assetmanagement.service;

import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.domain.assetmanagement.dto.Ja031eReportRowDto;
import com.kfp.aams.domain.assetmanagement.mapper.Ja031eMapper;
import com.kfp.aams.domain.dailyadvisory.mapper.Uzm0hyMapper;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class Ja031eJasperReportServiceTest {

    @Test
    void formatsThePeriodAndPrintsDailySubtotalOnlyForMultipleTrades() throws Exception {
        var mapper = mock(Ja031eMapper.class);
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 30);
        when(mapper.selectReportRows("2402", from, to)).thenReturn(List.of(
                row(from, "종목 A", 120),
                row(from, "종목 B", 230),
                row(to, "종목 C", 750)));
        var companyMapper = mock(Uzm0hyMapper.class);
        when(companyMapper.selectCompanyName("2402")).thenReturn("샘플 운용사");
        var service = new Ja031eJasperReportService(mapper, companyMapper,
                JasperReportEngine.createStandalone(new KoreanReportFontResolver()));
        var request = new JasperReportRequest("ja031e", "2402", "html",
                Map.of("fymd", "2026.12.01", "tymd", "2026.12.30"));

        String html = new String(service.generate(request).getData(), StandardCharsets.UTF_8);
        assertThat(html).contains("2026.12.01 ~ 2026.12.30", "종목 A", "종목 C", "샘플 운용사",
                "매입 합계", "350", "1,100", "fitLandscapeToWidth");
        assertThat(html).containsOnlyOnce("매매일별 합계");
    }

    private Ja031eReportRowDto row(LocalDate ymd, String name, int amount) {
        var row = new Ja031eReportRowDto();
        row.setTrYmd(ymd);
        row.setTrCd("01");
        row.setTrNm("매입");
        row.setFundCd("F01");
        row.setFundNm("테스트 계좌");
        row.setTasaJmCd("S01");
        row.setTasaJmNm(name);
        row.setTrAek(BigDecimal.valueOf(amount));
        return row;
    }
}
