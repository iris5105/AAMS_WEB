package com.kfp.aams.domain.foreignassetmanagement.service;

import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.jasper.JasperReportProvider;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.foreignassetmanagement.mapper.Ja036eMapper;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class Ja036eJasperReportService implements JasperReportProvider {

    private static final DateTimeFormatter KOREAN_DATE = DateTimeFormatter.ofPattern("uuuu 년 MM 월 dd 일");

    private final Ja036eMapper mapper;
    private final JasperReportEngine engine;
    private final PlatformTransactionManager transactionManager;

    @Override
    public String getReportKey() {
        return "ja036e";
    }

    @Override
    public String getRequiredProgramId() {
        return "W_JA036E";
    }

    @Override
    public RdReportService.ExportResult generate(JasperReportRequest request) throws Exception {
        String corpGr = request.getCorpGr();
        String fundCd = request.get("fund_cd");
        LocalDate ymd = request.getDate("ymd");
        if (corpGr.isBlank() || fundCd == null || fundCd.isBlank() || ymd == null) {
            throw new IllegalArgumentException("기준일과 조회할 계좌를 확인해 주세요.");
        }

        String rtKey = UUID.randomUUID().toString();
        var tx = new TransactionTemplate(transactionManager);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        var rows = tx.execute(status -> {
            // SR_JA036E starts with COMMIT. Isolate the report work before it populates GZZX0RT.
            status.setRollbackOnly();
            mapper.prepareReport(corpGr, rtKey, ymd, fundCd);
            return mapper.selectReportRows(corpGr, rtKey);
        });

        String fundName = request.getOrDefault("fund_nm", "");
        var params = new HashMap<String, Object>();
        params.put("reportTitle", "[" + fundCd + "] " + fundName + " 신탁재산 명세부");
        params.put("reportDate", "(" + ymd.format(KOREAN_DATE) + ")");
        params.put("company", mapper.selectReportCompanyName(corpGr));
        String safeName = JasperReportEngine.sanitizeFilename(fundName, "외화배당내역");
        String baseName = ymd.format(DateTimeFormatter.BASIC_ISO_DATE) + "_" + safeName + "(" + fundCd + ")";
        return engine.fillAndExport("reports/ja036e_assets.jrxml", params, rows, baseName, request.getFormat());
    }
}
