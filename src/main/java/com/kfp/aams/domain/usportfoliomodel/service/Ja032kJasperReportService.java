package com.kfp.aams.domain.usportfoliomodel.service;

import com.kfp.aams.common.jasper.JasperReportProvider;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.foreignassetmanagement.service.Ja036eJasperReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class Ja032kJasperReportService implements JasperReportProvider {

    private final Ja036eJasperReportService assetReport;

    @Override
    public String getReportKey() {
        return "ja032k";
    }

    @Override
    public String getRequiredProgramId() {
        return "W_JA032K";
    }

    @Override
    public RdReportService.ExportResult generate(JasperReportRequest request) throws Exception {
        return assetReport.generate(request);
    }
}
