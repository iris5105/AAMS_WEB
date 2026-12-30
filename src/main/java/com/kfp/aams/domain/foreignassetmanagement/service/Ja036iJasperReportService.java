package com.kfp.aams.domain.foreignassetmanagement.service;

import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.jasper.JasperReportProvider;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.foreignassetmanagement.dto.Ja036iReportDto;
import com.kfp.aams.domain.foreignassetmanagement.mapper.Ja036iMapper;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class Ja036iJasperReportService implements JasperReportProvider {

    private static final DateTimeFormatter DATE_DOT = DateTimeFormatter.ofPattern("uuuu.MM.dd");
    private static final DateTimeFormatter DATE_KO = DateTimeFormatter.ofPattern("uuuu 년 MM 월 dd 일");

    private final Ja036iMapper mapper;
    private final JasperReportEngine engine;

    @Override
    public String getReportKey() {
        return "ja036i";
    }

    @Override
    public String getRequiredProgramId() {
        return "W_JA036I";
    }

    @Override
    public RdReportService.ExportResult generate(JasperReportRequest request) throws Exception {
        String corpGr = request.getCorpGr();
        String fundCd = request.get("fund_cd");
        LocalDate ymd = request.getDate("ymd");
        if (corpGr.isBlank() || fundCd == null || fundCd.isBlank() || ymd == null) {
            throw new IllegalArgumentException("기준일과 환급신청 대상 계좌를 확인해 주세요.");
        }

        var applicant = mapper.selectReportApplicant(corpGr, fundCd, ymd);
        if (applicant == null) {
            throw new IllegalArgumentException("기준일에 해당하는 환급신청 계좌 정보를 찾을 수 없습니다.");
        }
        String fundCurrency = mapper.selectReportFundCurrency(corpGr, fundCd);
        if (fundCurrency == null || fundCurrency.isBlank()) {
            throw new IllegalArgumentException("환급신청 대상 계좌의 기준통화를 확인해 주세요.");
        }
        fundCurrency = fundCurrency.strip();

        var amounts = mapper.selectReportAmounts(corpGr, fundCd, ymd, fundCurrency);
        var params = new HashMap<String, Object>();
        params.put("applicant", applicant);
        params.put("amounts", amounts == null ? new Ja036iReportDto.Amounts() : amounts);
        params.put("registrationNumber", formatRegistrationNumber(applicant.getIdno()));
        params.put("startDateText", formatKoreanDate(applicant.getFstSeoljYmd()));
        params.put("endDateText", formatKoreanDate(applicant.getSanghwYmd()));
        params.put("reportDateText", ymd.format(DATE_KO));
        params.put("incomePattern", "KRW".equals(fundCurrency) ? "#,##0" : "#,##0.00");

        List<Row> rows = new ArrayList<>();
        rows.add(new Row(true, null));
        var details = mapper.selectReportDetails(corpGr, fundCd, ymd);
        if (details.isEmpty()) {
            rows.add(new Row(false, null));
        } else {
            for (var detail : details) {
                rows.add(new Row(false, detail));
            }
        }

        String fundName = JasperReportEngine.sanitizeFilename(applicant.getFundNm(), "외국납부세액_환급신청");
        String baseName = ymd.format(DateTimeFormatter.BASIC_ISO_DATE) + "_" + fundName + "(" + fundCd + ")";
        return engine.fillAndExport("reports/ja036i_refund.jrxml", params, rows, baseName, request.getFormat());
    }

    private String formatKoreanDate(String value) {
        return value == null ? "" : LocalDate.parse(value, DATE_DOT).format(DATE_KO);
    }

    private String formatRegistrationNumber(String value) {
        if (value == null) {
            return "";
        }
        String digits = value.strip();
        return digits.matches("[0-9]{10}")
                ? digits.substring(0, 3) + "-" + digits.substring(3, 5) + "-" + digits.substring(5)
                : digits;
    }

    @Value
    public static class Row {
        Boolean application;
        Ja036iReportDto.Detail detail;
    }
}
