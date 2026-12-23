package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010m3ReportDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1ReportRowDto;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import static org.assertj.core.api.Assertions.assertThat;

class OpenSourceReportGenerationTests {

    @Test
    void generatesJa020k1PdfAndXlsxWithJasperReports() throws Exception {
        KoreanReportFontResolver fontResolver = new KoreanReportFontResolver();
        Ja020k1JasperReportService service = new Ja020k1JasperReportService(null, fontResolver);

        List<Ja020k1ReportRowDto> sampleRows = List.of(
                Ja020k1ReportRowDto.builder()
                        .ymd("2026.09.30")
                        .fund("2407")
                        .fundNm("머니투데이방송")
                        .seriesNm("일임")
                        .fstSeoljYmd("2022.07.25")
                        .wonbon(new BigDecimal("603209536"))
                        .totalAsset(new BigDecimal("683772056"))
                        .bondSUnder(BigDecimal.ZERO)
                        .bond(BigDecimal.ZERO)
                        .stockD(BigDecimal.ZERO)
                        .stockTot(new BigDecimal("683699152"))
                        .stockA(new BigDecimal("683699152"))
                        .jmCd("KR9C72990011")
                        .jmNm("예금(0%)")
                        .aekm(BigDecimal.ZERO)
                        .aek(BigDecimal.ZERO)
                        .bondUnderAek(BigDecimal.ZERO)
                        .bondWoAek(BigDecimal.ZERO)
                        .bondSUnderAek(BigDecimal.ZERO)
                        .bondSWoAek(BigDecimal.ZERO)
                        .cashAek(new BigDecimal("72904"))
                        .build(),
                Ja020k1ReportRowDto.builder()
                        .ymd("2026.09.29")
                        .fund("2407")
                        .fundNm("머니투데이방송")
                        .seriesNm("일임")
                        .fstSeoljYmd("2022.07.25")
                        .wonbon(new BigDecimal("603209536"))
                        .totalAsset(new BigDecimal("671744872"))
                        .bondSUnder(BigDecimal.ZERO)
                        .bond(BigDecimal.ZERO)
                        .stockD(BigDecimal.ZERO)
                        .stockTot(new BigDecimal("671671968"))
                        .stockA(new BigDecimal("671671968"))
                        .jmCd("KR9C72990011")
                        .jmNm("예금(0%)")
                        .aekm(BigDecimal.ZERO)
                        .aek(BigDecimal.ZERO)
                        .bondUnderAek(BigDecimal.ZERO)
                        .bondWoAek(BigDecimal.ZERO)
                        .bondSUnderAek(BigDecimal.ZERO)
                        .bondSWoAek(BigDecimal.ZERO)
                        .cashAek(new BigDecimal("72904"))
                        .build()
        );

        RdReportService.ExportResult pdf = service.renderReport(
                "2402", "리코자산운용", "2407", "머니투데이방송",
                "평균비율구간 : 2026.07.01 - 2026.09.30",
                "20260701", "20260930", sampleRows, "pdf");

        assertThat(pdf.getContentType()).isEqualTo("application/pdf");
        assertThat(pdf.getFilename()).endsWith(".pdf");
        assertThat(pdf.getData()).isNotNull();
        assertThat(pdf.getData().length).isGreaterThan(1000);
        assertThat(new String(pdf.getData(), 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");

        RdReportService.ExportResult html = service.renderReport(
                "2402", "리코자산운용", "2407", "머니투데이방송",
                "평균비율구간 : 2026.07.01 - 2026.09.30",
                "20260701", "20260930", sampleRows, "html");
        assertThat(html.getContentType()).contains("text/html");
        String htmlText = new String(html.getData(), StandardCharsets.UTF_8);
        assertThat(htmlText)
                .contains("머니투데이방송 [2407] 일임 주간 운용현황")
                .contains("평균비율구간 : 2026.07.01 - 2026.09.30")
                .contains("2026.09.30일 합계")
                .contains("2026.09.30일 비율")
                .contains("683,699,152")
                .contains("683,772,056")
                .contains("0.01")
                .contains("99.99");
    }

    @Test
    void generatesJa010m3PdfAndHtmlWithOpenHtmlToPdf() throws Exception {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");

        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);

        KoreanReportFontResolver fontResolver = new KoreanReportFontResolver();
        Ja010m3OpenHtmlReportService service = new Ja010m3OpenHtmlReportService(null, engine, fontResolver);

        Ja010m3ReportDto sample = Ja010m3ReportDto.builder()
                .corpGr("2402")
                .gyulYmd("20260117")
                .writeYmd("20260119")
                .payDueYmd("20260123")
                .fundCd("2426")
                .fundNm("(주)교보에스비아이저축은행")
                .docNo("리코 경영")
                .productNm("기관일임")
                .brokerNm("DB금융투자")
                .acctNo("102-23-1998-01")
                .fstSeoljYmd("20240718")
                .bfGyulYmd("20240717")
                .targetJasan("+J")
                .contractAek(new BigDecimal("30000000000"))
                .recontractAek(new BigDecimal("23474022983"))
                .nav(new BigDecimal("23474022983"))
                .basicPer(BigDecimal.ZERO)
                .successPer(new BigDecimal("15"))
                .basicBosu(BigDecimal.ZERO)
                .successBosu(new BigDecimal("83230000"))
                .totalBosu(new BigDecimal("83230000"))
                .depositAccount("신한은행 140-012-299109  예금주 : (주)리코자산운용")
                .companyName("리코자산운용")
                .officialCompanyName("주식회사 리코자산운용")
                .companyAddr("서울시 강남구 언주로 709 송암빌딩 9층")
                .companyTel("02-561-0078")
                .companyFax("02-561-0054")
                .ceoNm("이상범")
                .realizedSonik(new BigDecimal("295864019"))
                .unrealizedSonik(new BigDecimal("259010010"))
                .commissionBaseSonik(new BigDecimal("554874029"))
                .commissionAmt(new BigDecimal("83230000"))
                .build();

        RdReportService.ExportResult pdf = service.renderReport(sample, "pdf");

        assertThat(pdf.getContentType()).isEqualTo("application/pdf");
        assertThat(pdf.getFilename()).endsWith(".pdf");
        assertThat(pdf.getData()).isNotNull();
        assertThat(pdf.getData().length).isGreaterThan(5000);
        assertThat(new String(pdf.getData(), 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");

        RdReportService.ExportResult html = service.renderReport(sample, "html");
        assertThat(html.getContentType()).contains("text/html");
        String htmlStr = new String(html.getData(), StandardCharsets.UTF_8);
        assertThat(htmlStr).contains("계약만기 및 계약변경 안내의 건");
        assertThat(htmlStr).contains("일임계약만기 안내문");
        assertThat(htmlStr).contains("투자일임계약 만기정산 성과수수료");
        assertThat(htmlStr).contains("295,864,019");
    }
}
