package com.kfp.aams.domain.foreignassetmanagement.service;

import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.domain.foreignassetmanagement.dto.Ja036iReportDto;
import com.kfp.aams.domain.foreignassetmanagement.mapper.Ja036iMapper;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class Ja036iJasperReportServiceTest {

    private static final LocalDate REPORT_DATE = LocalDate.of(2026, 12, 30);

    private final Ja036iMapper mapper = mock(Ja036iMapper.class);
    private final Ja036iJasperReportService service = new Ja036iJasperReportService(mapper,
            JasperReportEngine.createStandalone(new KoreanReportFontResolver()));

    @Test
    void applicationAndCalculationUseOriginalAmountsAndSumDetailRows() throws Exception {
        configureApplicant("USD");
        var amounts = new Ja036iReportDto.Amounts();
        amounts.setE0101(new BigDecimal("100.25"));
        amounts.setE0105(new BigDecimal("0.1250"));
        amounts.setE0106(new BigDecimal("690"));
        amounts.setE0107(new BigDecimal("0.1251"));
        amounts.setE0108(new BigDecimal("86"));
        when(mapper.selectReportAmounts("2402", "F01", REPORT_DATE, "USD")).thenReturn(amounts);
        when(mapper.selectReportDetails("2402", "F01", REPORT_DATE))
                .thenReturn(List.of(detail(481), detail(239)));

        String html = html();

        assertThat(html).contains("외국납부세액 환급신청서", "간접투자회사 등의 외국납부세액 계산서",
                "123-45-67890", "100.25", "0.1250", "0.1251", "690", "720", "2026.12.30");
        assertThat(html.split("class=\"jrPage\"", -1)).hasSize(3);
        assertThat(service.generate(request("pdf")).getData()).startsWith((byte) '%', (byte) 'P', (byte) 'D', (byte) 'F');
    }

    @Test
    void calculationAppearsWithNoDetailsAndRetainsTotalsAcrossPages() throws Exception {
        configureApplicant("KRW");
        assertThat(html()).contains("합계", "간접투자회사 등의 외국납부세액 계산서");

        when(mapper.selectReportDetails("2402", "F01", REPORT_DATE))
                .thenReturn(IntStream.rangeClosed(1, 20).mapToObj(n -> detail(101)).toList());
        String multiplePages = html();
        assertThat(multiplePages.split("class=\"jrPage\"", -1)).hasSize(4);
        assertThat(multiplePages).contains("2,020");
    }

    private void configureApplicant(String currency) {
        var applicant = new Ja036iReportDto.Applicant();
        applicant.setCompanyName("샘플자산운용");
        applicant.setFundNm("샘플펀드");
        applicant.setIdno("1234567890");
        applicant.setFstSeoljYmd("2026.01.01");
        applicant.setSanghwYmd("2026.12.31");
        when(mapper.selectReportApplicant("2402", "F01", REPORT_DATE)).thenReturn(applicant);
        when(mapper.selectReportFundCurrency("2402", "F01")).thenReturn(currency);
    }

    private Ja036iReportDto.Detail detail(int taxableIncome) {
        var detail = new Ja036iReportDto.Detail();
        detail.setYmd(REPORT_DATE);
        detail.setSoGubun("배당");
        detail.setNapKookga("US");
        detail.setWonGwaAek(BigDecimal.valueOf(taxableIncome));
        detail.setSaeAek(BigDecimal.TEN);
        detail.setGongSaeAek(BigDecimal.ONE);
        detail.setGongDaeAek(BigDecimal.ONE);
        return detail;
    }

    private String html() throws Exception {
        return new String(service.generate(request("html")).getData(), StandardCharsets.UTF_8);
    }

    private JasperReportRequest request(String format) {
        return new JasperReportRequest("ja036i", "2402", format,
                Map.of("fund_cd", "F01", "ymd", "2026.12.30"));
    }
}
