package com.kfp.aams.domain.dailyadvisory.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010h1ReportRowDto;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class Ja010h1JasperReportServiceTest {

    @Test
    void rendersJa010h1AssetStatementInPdfHtmlAndXlsx() throws Exception {
        Ja010h1JasperReportService service = new Ja010h1JasperReportService(null, null, new KoreanReportFontResolver());
        List<Ja010h1ReportRowDto> sampleRows = List.of(
                Ja010h1ReportRowDto.builder()
                        .sectionOrder("1")
                        .jasanNm("주식")
                        .sosok("거래소")
                        .jmNm("SK하이닉스")
                        .jmCd("KR7000660001")
                        .aekm(new BigDecimal("24"))
                        .chuiAek(new BigDecimal("36527110"))
                        .sigaAek(new BigDecimal("28368000"))
                        .pyungaSonik(new BigDecimal("-8159110"))
                        .danga(new BigDecimal("1521963"))
                        .sise(new BigDecimal("1182000"))
                        .rateOrYield(new BigDecimal("-22.34"))
                        .per(new BigDecimal("3.83"))
                        .balhYmd("5,000")
                        .sanghwYmd("12월")
                        .build(),
                Ja010h1ReportRowDto.builder()
                        .sectionOrder("2")
                        .jasanNm("채권(KRW)")
                        .jmNm("유티아이6CB_20260529")
                        .jmCd("KR6179901G58")
                        .aekm(new BigDecimal("200000000"))
                        .chuiAek(new BigDecimal("200000000"))
                        .sigaAek(new BigDecimal("200000000"))
                        .pyungaSonik(BigDecimal.ZERO)
                        .danga(new BigDecimal("10000.00"))
                        .sise(new BigDecimal("10000.00"))
                        .rateOrYield(BigDecimal.ZERO)
                        .per(new BigDecimal("26.98"))
                        .creditRate("BBB+")
                        .janMn(new BigDecimal("53"))
                        .buyDate("2026.05.29")
                        .balhYmd("2026.05.29")
                        .sanghwYmd("2031.05.29")
                        .build()
        );

        RdReportService.ExportResult pdf = service.renderReport(
                "2402", "리코자산운용",
                "2601", "송암물산", "송암물산( 2601 )", "2026.12.22", "2026.03.31",
                new BigDecimal("741.41"), "신한금융투자 049-11-261396",
                new BigDecimal("741406298"), new BigDecimal("-25.86"),
                new BigDecimal("1000000000"), new BigDecimal("1000000000"),
                new BigDecimal("39863298"), new BigDecimal("39863298"), new BigDecimal("5.38"),
                sampleRows, "pdf");
        assertThat(pdf.getData()).isNotEmpty();
        assertThat(new String(pdf.getData(), 0, 4)).isEqualTo("%PDF");

        RdReportService.ExportResult html = service.renderReport(
                "2402", "리코자산운용",
                "2601", "송암물산", "송암물산( 2601 )", "2026.12.22", "2026.03.31",
                new BigDecimal("741.41"), "신한금융투자 049-11-261396",
                new BigDecimal("741406298"), new BigDecimal("-25.86"),
                new BigDecimal("1000000000"), new BigDecimal("1000000000"),
                new BigDecimal("39863298"), new BigDecimal("39863298"), new BigDecimal("5.38"),
                sampleRows, "html");
        assertThat(html.getData()).isNotEmpty();
        assertThat(new String(html.getData()))
                .contains("거래소 합계")
                .contains("주식 합계")
                .contains("채권(KRW) 합계")
                .contains("예수금잔액");

        RdReportService.ExportResult xlsx = service.renderReport(
                "2402", "리코자산운용",
                "2601", "송암물산", "송암물산( 2601 )", "2026.12.22", "2026.03.31",
                new BigDecimal("741.41"), "신한금융투자 049-11-261396",
                new BigDecimal("741406298"), new BigDecimal("-25.86"),
                new BigDecimal("1000000000"), new BigDecimal("1000000000"),
                new BigDecimal("39863298"), new BigDecimal("39863298"), new BigDecimal("5.38"),
                sampleRows, "xlsx");
        assertThat(xlsx.getData()).isNotEmpty();
    }
}
