package com.kfp.aams.domain.dailyadvisory.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010hIoRowDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010hReportRowDto;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class Ja010hJasperReportServiceTest {

    @Test
    void rendersAssetAndCollReportsWithAllThreeMrdQueries() throws Exception {
        Ja010hJasperReportService service = new Ja010hJasperReportService(null, new KoreanReportFontResolver());
        List<Ja010hReportRowDto> sampleRows = List.of(
                Ja010hReportRowDto.builder()
                        .jmGr("3")
                        .jasanNm("주식")
                        .jmCd("KR7005930003")
                        .jmNm("삼성전자")
                        .jusu(new BigDecimal("1000"))
                        .sise(new BigDecimal("72000"))
                        .chuiAek(new BigDecimal("68000000"))
                        .sigaAek(new BigDecimal("72000000"))
                        .pyungaSonik(new BigDecimal("4000000"))
                        .misuIja(BigDecimal.ZERO)
                        .misuBaedAek(new BigDecimal("361000"))
                        .sanghwYmd("")
                        .weightPer(new BigDecimal("60.00"))
                        .collJusu(new BigDecimal("200"))
                        .collateral(new BigDecimal("14400000"))
                        .collPeriod("26.01.15~26.12.31")
                        .build(),
                Ja010hReportRowDto.builder()
                        .jmGr("2")
                        .jasanNm("예금")
                        .jmCd("")
                        .jmNm("예금(0%)")
                        .jusu(BigDecimal.ZERO)
                        .sise(new BigDecimal("10000"))
                        .chuiAek(new BigDecimal("48000000"))
                        .sigaAek(new BigDecimal("48000000"))
                        .pyungaSonik(BigDecimal.ZERO)
                        .misuIja(BigDecimal.ZERO)
                        .misuBaedAek(BigDecimal.ZERO)
                        .sanghwYmd("")
                        .weightPer(new BigDecimal("40.00"))
                        .collJusu(BigDecimal.ZERO)
                        .collateral(BigDecimal.ZERO)
                        .collPeriod("")
                        .build(),
                Ja010hReportRowDto.builder()
                        .jmGr("2")
                        .jasanNm("예금")
                        .jmCd(null)
                        .jmNm("D+2일예수금")
                        .sigaAek(new BigDecimal("48000000"))
                        .weightPer(new BigDecimal("40.00"))
                        .build()
        );

        List<Ja010hIoRowDto> sampleIoList = List.of(
                Ja010hIoRowDto.builder()
                        .ioYmd("2026.07.25")
                        .wonbonAek(new BigDecimal("110000000"))
                        .inAek(new BigDecimal("110000000"))
                        .outAek(BigDecimal.ZERO)
                        .ilsu(new BigDecimal("152"))
                        .build()
        );

        // 1. 일반 자산명세표 (ja010h_asset.jrxml)
        RdReportService.ExportResult assetPdf = service.renderReport(
                false, "2402", "리코자산운용", "2407", "머니투데이방송", "110-123-456789", "신한금융투자",
                "2026-12-23", "2026-07-25",
                new BigDecimal("120000000"), new BigDecimal("115000000"), new BigDecimal("110000000"),
                sampleRows, sampleIoList, "pdf");
        assertThat(assetPdf.getData()).isNotEmpty();
        assertThat(new String(assetPdf.getData(), 0, 4)).isEqualTo("%PDF");

        RdReportService.ExportResult assetHtml = service.renderReport(
                false, "2402", "리코자산운용", "2407", "머니투데이방송", "110-123-456789", "신한금융투자",
                "2026-12-23", "2026-07-25",
                new BigDecimal("120000000"), new BigDecimal("115000000"), new BigDecimal("110000000"),
                sampleRows, sampleIoList, "html");
        assertThat(assetHtml.getData()).isNotEmpty();
        assertThat(new String(assetHtml.getData()))
                .contains("주식 합계")
                .contains("순 자 산 액")
                .contains("당기손익액")
                .contains("D+2일예수금")
                .contains("2026.07.25");

        RdReportService.ExportResult assetXlsx = service.renderReport(
                false, "2402", "리코자산운용", "2407", "머니투데이방송", "110-123-456789", "신한금융투자",
                "2026-12-23", "2026-07-25",
                new BigDecimal("120000000"), new BigDecimal("115000000"), new BigDecimal("110000000"),
                sampleRows, sampleIoList, "xlsx");
        assertThat(assetXlsx.getData()).isNotEmpty();

        // 2. 담보 포함 자산명세표 (ja010h_coll.jrxml)
        RdReportService.ExportResult collPdf = service.renderReport(
                true, "2402", "리코자산운용", "2407", "머니투데이방송", "110-123-456789", "신한금융투자",
                "2026-12-23", "2026-07-25",
                new BigDecimal("120000000"), new BigDecimal("115000000"), new BigDecimal("110000000"),
                sampleRows, sampleIoList, "pdf");
        assertThat(collPdf.getData()).isNotEmpty();
        assertThat(new String(collPdf.getData(), 0, 4)).isEqualTo("%PDF");
    }
}
