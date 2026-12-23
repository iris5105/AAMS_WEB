package com.kfp.aams.domain.dailyadvisory.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1110ReportRowDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1120ReportRowDto;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class Ja020kJasperReportServiceTest {

    @Test
    void renders1110ReportToPdfHtmlAndXlsx() throws Exception {
        Ja020kJasperReportService service = new Ja020kJasperReportService(null, new KoreanReportFontResolver());

        List<Ja020k1110ReportRowDto> sampleRows = List.of(
                Ja020k1110ReportRowDto.builder()
                        .fund("F001")
                        .fundNm("뉴시스")
                        .fstSeoljYmd("2022.06.16")
                        .wonbon(new BigDecimal("28800750"))
                        .totalAsset(new BigDecimal("34700756"))
                        .bondSUnder(BigDecimal.ZERO)
                        .bond(BigDecimal.ZERO)
                        .stockD(BigDecimal.ZERO)
                        .stockTot(new BigDecimal("34700000"))
                        .stockA(new BigDecimal("34700000"))
                        .jmCd("KR9C72990011")
                        .jmNm("예금(0%)")
                        .pgNm(null)
                        .aekm(BigDecimal.ZERO)
                        .aek(BigDecimal.ZERO)
                        .bondUnderAek(BigDecimal.ZERO)
                        .bondWoAek(BigDecimal.ZERO)
                        .bondSUnderAek(BigDecimal.ZERO)
                        .bondSWoAek(BigDecimal.ZERO)
                        .cashAek(new BigDecimal("756"))
                        .build(),
                Ja020k1110ReportRowDto.builder()
                        .fund("F002")
                        .fundNm("더벨")
                        .fstSeoljYmd("2020.08.26")
                        .wonbon(new BigDecimal("93217821"))
                        .totalAsset(new BigDecimal("116499564"))
                        .bondSUnder(BigDecimal.ZERO)
                        .bond(BigDecimal.ZERO)
                        .stockD(BigDecimal.ZERO)
                        .stockTot(new BigDecimal("113765685"))
                        .stockA(new BigDecimal("113765685"))
                        .jmCd("KR9C72990011")
                        .jmNm("예금(0%)")
                        .pgNm(null)
                        .aekm(BigDecimal.ZERO)
                        .aek(BigDecimal.ZERO)
                        .bondUnderAek(BigDecimal.ZERO)
                        .bondWoAek(BigDecimal.ZERO)
                        .bondSUnderAek(BigDecimal.ZERO)
                        .bondSWoAek(BigDecimal.ZERO)
                        .cashAek(new BigDecimal("2733879"))
                        .build()
        );

        RdReportService.ExportResult pdf = service.render1110Report("2026-12-22", sampleRows, "pdf");
        assertThat(pdf.getData()).isNotEmpty();
        assertThat(new String(pdf.getData(), 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");

        RdReportService.ExportResult html = service.render1110Report("2026-12-22", sampleRows, "html");
        String htmlText = new String(html.getData(), StandardCharsets.UTF_8);
        assertThat(htmlText)
                .contains("공모주 우선배정 고위험고수익투자신탁 운용현황")
                .contains("2026.12.22")
                .contains("뉴시스")
                .contains("더벨")
                .contains("KR9C72990011")
                .contains("예금(0%)")
                .contains("2,733,879")
                .contains("113,765,685")
                .contains("116,499,564")
                .contains("2.35")
                .contains("97.65");

        RdReportService.ExportResult xlsx = service.render1110Report("2026-12-22", sampleRows, "xlsx");
        assertThat(xlsx.getData()).isNotEmpty();
    }

    @Test
    void renders1120ReportToPdfHtmlAndXlsx() throws Exception {
        Ja020kJasperReportService service = new Ja020kJasperReportService(null, new KoreanReportFontResolver());

        List<Ja020k1120ReportRowDto> sampleRows = List.of(
                Ja020k1120ReportRowDto.builder()
                        .fund("F808")
                        .fundNm("브릴리언트 코리아(808계좌)")
                        .fstSeoljYmd("2024.10.29")
                        .wonbon(new BigDecimal("139047811"))
                        .totalAsset(new BigDecimal("140505505"))
                        .bondSB(BigDecimal.ZERO)
                        .bondB(BigDecimal.ZERO)
                        .stockD(BigDecimal.ZERO)
                        .stockTot(new BigDecimal("140505505"))
                        .stockA(new BigDecimal("140505505"))
                        .jmCd("KR9C72990011")
                        .jmNm("예금(0%)")
                        .pgNm(null)
                        .aekm(BigDecimal.ZERO)
                        .aek(BigDecimal.ZERO)
                        .bondUnderAek(BigDecimal.ZERO)
                        .bondWoAek(BigDecimal.ZERO)
                        .bondSUnderAek(BigDecimal.ZERO)
                        .bondSWoAek(BigDecimal.ZERO)
                        .cashAek(BigDecimal.ZERO)
                        .build()
        );

        RdReportService.ExportResult pdf = service.render1120Report("2026-12-22", sampleRows, "pdf");
        assertThat(pdf.getData()).isNotEmpty();
        assertThat(new String(pdf.getData(), 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");

        RdReportService.ExportResult html = service.render1120Report("2026-12-22", sampleRows, "html");
        String htmlText = new String(html.getData(), StandardCharsets.UTF_8);
        assertThat(htmlText)
                .contains("고위험고수익채권투자신탁 운용 현황")
                .contains("2026.12.22")
                .contains("브릴리언트 코리아(808계좌)")
                .contains("139,047,811")
                .contains("140,505,505")
                .contains("100.00");

        RdReportService.ExportResult xlsx = service.render1120Report("2026-12-22", sampleRows, "xlsx");
        assertThat(xlsx.getData()).isNotEmpty();
    }

    @Test
    void rendersOtherReportToPdfHtmlAndXlsx() throws Exception {
        Ja020kJasperReportService service = new Ja020kJasperReportService(null, new KoreanReportFontResolver());

        List<Ja020k1120ReportRowDto> sampleRows = List.of(
                Ja020k1120ReportRowDto.builder()
                        .fund("FDB1")
                        .fundNm("디비캐피탈")
                        .fstSeoljYmd("2024.05.03")
                        .wonbon(new BigDecimal("1000000000"))
                        .totalAsset(new BigDecimal("18369300"))
                        .bondSB(BigDecimal.ZERO)
                        .bondB(BigDecimal.ZERO)
                        .stockD(BigDecimal.ZERO)
                        .stockTot(new BigDecimal("9602196"))
                        .stockA(new BigDecimal("9602196"))
                        .jmCd("12001")
                        .jmNm("주식미수입금")
                        .aekm(BigDecimal.ZERO)
                        .aek(BigDecimal.ZERO)
                        .bondUnderAek(BigDecimal.ZERO)
                        .bondWoAek(BigDecimal.ZERO)
                        .bondSUnderAek(BigDecimal.ZERO)
                        .bondSWoAek(BigDecimal.ZERO)
                        .cashAek(new BigDecimal("4383552"))
                        .build(),
                Ja020k1120ReportRowDto.builder()
                        .fund("FDB1")
                        .fundNm("디비캐피탈")
                        .fstSeoljYmd("2024.05.03")
                        .wonbon(new BigDecimal("1000000000"))
                        .totalAsset(new BigDecimal("18369300"))
                        .bondSB(BigDecimal.ZERO)
                        .bondB(BigDecimal.ZERO)
                        .stockD(BigDecimal.ZERO)
                        .stockTot(new BigDecimal("9602196"))
                        .stockA(new BigDecimal("9602196"))
                        .jmCd("KR9C72990011")
                        .jmNm("예금(0%)")
                        .aekm(BigDecimal.ZERO)
                        .aek(BigDecimal.ZERO)
                        .bondUnderAek(BigDecimal.ZERO)
                        .bondWoAek(BigDecimal.ZERO)
                        .bondSUnderAek(BigDecimal.ZERO)
                        .bondSWoAek(BigDecimal.ZERO)
                        .cashAek(new BigDecimal("4383552"))
                        .build(),
                Ja020k1120ReportRowDto.builder()
                        .fund("FSBI")
                        .fundNm("(주)교보에스비아이저축은행")
                        .fstSeoljYmd("2024.07.18")
                        .wonbon(new BigDecimal("30000000000"))
                        .totalAsset(new BigDecimal("3073660"))
                        .bondSB(BigDecimal.ZERO)
                        .bondB(BigDecimal.ZERO)
                        .stockD(BigDecimal.ZERO)
                        .stockTot(new BigDecimal("3073660"))
                        .stockA(new BigDecimal("3073660"))
                        .jmCd("KR9C72990011")
                        .jmNm("예금(0%)")
                        .aekm(BigDecimal.ZERO)
                        .aek(BigDecimal.ZERO)
                        .bondUnderAek(BigDecimal.ZERO)
                        .bondWoAek(BigDecimal.ZERO)
                        .bondSUnderAek(BigDecimal.ZERO)
                        .bondSWoAek(BigDecimal.ZERO)
                        .cashAek(BigDecimal.ZERO)
                        .build()
        );

        RdReportService.ExportResult pdf = service.renderOtherReport("2026-12-22", sampleRows, "pdf");
        assertThat(pdf.getData()).isNotEmpty();
        assertThat(new String(pdf.getData(), 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");

        RdReportService.ExportResult html = service.renderOtherReport("2026-12-22", sampleRows, "html");
        String htmlText = new String(html.getData(), StandardCharsets.UTF_8);
        assertThat(htmlText)
                .contains("기관일임 운용 현황")
                .contains("디비캐피탈")
                .contains("주식미수입금")
                .contains("8,767,104")
                .contains("47.73")
                .contains("52.27")
                .contains("(주)교보에스비아이저축은행");

        RdReportService.ExportResult xlsx = service.renderOtherReport("2026-12-22", sampleRows, "xlsx");
        assertThat(xlsx.getData()).isNotEmpty();
    }
}
