package com.kfp.aams.domain.assetmanagement.service;

import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.jasper.JasperReportProvider;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.assetmanagement.mapper.Ja031eMapper;
import com.kfp.aams.domain.dailyadvisory.mapper.Uzm0hyMapper;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class Ja031eJasperReportService implements JasperReportProvider {

    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("uuuu.MM.dd");

    private final Ja031eMapper mapper;
    private final Uzm0hyMapper companyMapper;
    private final JasperReportEngine engine;

    @Override
    public String getReportKey() {
        return "ja031e";
    }

    @Override
    public String getRequiredProgramId() {
        return "W_JA031E";
    }

    @Override
    public RdReportService.ExportResult generate(JasperReportRequest request) throws Exception {
        LocalDate fymd = request.getDate("fymd");
        LocalDate tymd = request.getDate("tymd");
        String corpGr = request.getCorpGr();
        if (corpGr.isBlank() || fymd == null || tymd == null || fymd.isAfter(tymd)) {
            throw new IllegalArgumentException("영업일자 조회 구간을 확인해 주세요.");
        }

        var params = new HashMap<String, Object>();
        params.put("periodLabel", "(" + fymd.format(DISPLAY_DATE) + " ~ " + tymd.format(DISPLAY_DATE) + ")");
        params.put("company", companyMapper.selectCompanyName(corpGr));
        var rows = mapper.selectReportRows(corpGr, fymd, tymd);
        String baseName = fymd.format(DateTimeFormatter.BASIC_ISO_DATE) + "_"
                + tymd.format(DateTimeFormatter.BASIC_ISO_DATE) + "_타사수익증권매매내역";
        return engine.fillAndExport("reports/ja031e_trades.jrxml", params, rows, baseName, request.getFormat());
    }
}
