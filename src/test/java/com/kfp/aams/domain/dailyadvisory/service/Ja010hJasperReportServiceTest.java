package com.kfp.aams.domain.dailyadvisory.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010hReportRowDto;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class Ja010hJasperReportServiceTest {

    @Test
    void rendersAssetAndCollReportsInPdfHtmlAndXlsx() throws Exception {
        Ja010hJasperReportService service = new Ja010hJasperReportService(null, new KoreanReportFontResolver());
        List<Ja010hReportRowDto> sampleRows = List.of(
                Ja010hReportRowDto.builder()
                        .jmGr("1")
                        .jmGrNm("주식")
                        .jmCd("KR7005930003")
                        .jmNm("삼성전자")
                        .buyDate("2026.01.15")
                        .aekm(new BigDecimal("1000"))
                        .sise(new BigDecimal("72000"))
                        .sigaAek(new BigDecimal("72000000"))
                        .weightPer(new BigDecimal("60.00"))
                        .collJusu(new BigDecimal("200"))
                        .collateral(new BigDecimal("14400000"))
                        .collPeriod("26.01.15~26.12.31")
                        .build(),
                Ja010hReportRowDto.builder()
                        .jmGr("3")
                        .jmGrNm("현금/유동성")
                        .jmCd("CASH0001")
                        .jmNm("보통예금")
                        .buyDate("")
                        .aekm(new BigDecimal("48000000"))
                        .sise(BigDecimal.ONE)
                        .sigaAek(new BigDecimal("48000000"))
                        .weightPer(new BigDecimal("40.00"))
                        .collJusu(BigDecimal.ZERO)
                        .collateral(BigDecimal.ZERO)
                        .collPeriod("")
                        .build()
        );

        // 1. 일반 자산명세표 (ja010h_asset.jrxml)
        RdReportService.ExportResult assetPdf = service.renderReport(
                false, "2402", "테스트운용", "F001", "테스트펀드",
                "2026-12-23", "2026-01-01",
                new BigDecimal("120000000"), new BigDecimal("120000000"),
                sampleRows, "pdf");
        assertThat(assetPdf.getData()).isNotEmpty();
        assertThat(new String(assetPdf.getData(), 0, 4)).isEqualTo("%PDF");

        RdReportService.ExportResult assetHtml = service.renderReport(
                false, "2402", "테스트운용", "F001", "테스트펀드",
                "2026-12-23", "2026-01-01",
                new BigDecimal("120000000"), new BigDecimal("120000000"),
                sampleRows, "html");
        assertThat(assetHtml.getData()).isNotEmpty();

        RdReportService.ExportResult assetXlsx = service.renderReport(
                false, "2402", "테스트운용", "F001", "테스트펀드",
                "2026-12-23", "2026-01-01",
                new BigDecimal("120000000"), new BigDecimal("120000000"),
                sampleRows, "xlsx");
        assertThat(assetXlsx.getData()).isNotEmpty();

        // 2. 담보 포함 자산명세표 (ja010h_coll.jrxml)
        RdReportService.ExportResult collPdf = service.renderReport(
                true, "2402", "테스트운용", "F001", "테스트펀드",
                "2026-12-23", "2026-01-01",
                new BigDecimal("120000000"), new BigDecimal("120000000"),
                sampleRows, "pdf");
        assertThat(collPdf.getData()).isNotEmpty();
        assertThat(new String(collPdf.getData(), 0, 4)).isEqualTo("%PDF");
    }
}
