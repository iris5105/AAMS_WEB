package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.jasper.JasperReportProvider;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.codemanagement.mapper.ManualMapper;
import java.util.HashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ManualJasperReportService implements JasperReportProvider {

    private final ManualMapper mapper;
    private final JasperReportEngine engine;

    @Override
    public String getReportKey() {
        return "manual";
    }

    @Override
    public String getRequiredProgramId() {
        return "W_MANUAL_REPORT";
    }

    @Override
    public RdReportService.ExportResult generate(JasperReportRequest request) throws Exception {
        String rtKey = request.get("rt_key");
        String corpGr = request.getCorpGr();
        if (corpGr.isBlank() || rtKey == null || !rtKey.startsWith(corpGr)) {
            throw new IllegalArgumentException("출력할 업무를 선택하세요.");
        }

        var rows = mapper.selectReportRows(corpGr, rtKey);
        return engine.fillAndExport("reports/manual.jrxml", new HashMap<>(), rows, "업무매뉴얼", request.getFormat());
    }
}
