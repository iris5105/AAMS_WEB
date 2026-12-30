package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.jasper.JasperReportProvider;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.codemanagement.mapper.Ja990aMapper;
import java.util.HashMap;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class Ja990aJasperReportService implements JasperReportProvider {

    private static final String COMMON_CODES = "ja990a_common";
    private static final String COMPANY_CODES = "ja990a_corp";

    private final Ja990aMapper mapper;
    private final JasperReportEngine engine;

    @Override
    public String getReportKey() {
        return COMMON_CODES;
    }

    @Override
    public Set<String> getReportKeys() {
        return Set.of(COMMON_CODES, COMPANY_CODES);
    }

    @Override
    public String getRequiredProgramId() {
        return "W_JA990A";
    }

    @Override
    public RdReportService.ExportResult generate(JasperReportRequest request) throws Exception {
        String grCd = request.get("grCd");
        if (grCd == null || grCd.isBlank()) {
            throw new IllegalArgumentException("인쇄할 대분류 코드를 선택해 주세요.");
        }

        boolean companyCodes = COMPANY_CODES.equalsIgnoreCase(request.getReportKey());
        String template = companyCodes ? "reports/ja990a_corp.jrxml" : "reports/ja990a_common.jrxml";
        var rows = companyCodes ? mapper.selectCompanyReportRows(grCd) : mapper.selectCommonReportRows(grCd);
        String title = companyCodes ? "회사별그룹코드" : "공통그룹코드";
        String baseName = title + "_" + JasperReportEngine.sanitizeFilename(grCd, "group");
        return engine.fillAndExport(template, new HashMap<>(), rows, baseName, request.getFormat());
    }
}
