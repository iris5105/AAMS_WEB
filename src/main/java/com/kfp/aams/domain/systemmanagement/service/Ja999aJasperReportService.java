package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.jasper.JasperReportProvider;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.JasperReportExportSupport;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.dailyadvisory.mapper.Uzm0hyMapper;
import com.kfp.aams.domain.systemmanagement.mapper.Ja999aMapper;
import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 원장생성작업내역 (W_JA999A) JasperReports Provider.
 * - reportKey: "ja999a"
 */
@Service
public class Ja999aJasperReportService implements JasperReportProvider {

    private static final String JRXML_PATH = "reports/ja999a_ledger.jrxml";
    private static final DateTimeFormatter PRINT_DATE = DateTimeFormatter.ofPattern("yyyy년 MM월 dd일");

    private final Ja999aMapper mapper;
    private final Uzm0hyMapper companyMapper;
    private final PlatformTransactionManager transactionManager;
    private final JasperReportEngine engine;

    @Autowired
    public Ja999aJasperReportService(
            Ja999aMapper mapper,
            Uzm0hyMapper companyMapper,
            PlatformTransactionManager transactionManager,
            JasperReportEngine engine) {
        this.mapper = mapper;
        this.companyMapper = companyMapper;
        this.transactionManager = transactionManager;
        this.engine = engine;
    }

    /** 단위 테스트 호환 생성자 */
    public Ja999aJasperReportService(
            Ja999aMapper mapper,
            Uzm0hyMapper companyMapper,
            PlatformTransactionManager transactionManager,
            JasperReportExportSupport exportSupport) {
        this(mapper, companyMapper, transactionManager, new JasperReportEngine(exportSupport));
    }

    @Override
    public String getReportKey() {
        return "ja999a";
    }

    @Override
    public String getRequiredProgramId() {
        return "W_JA999A";
    }

    @Override
    public RdReportService.ExportResult generate(JasperReportRequest request) throws Exception {
        String mgCd = request.getOrDefault("mgCd", request.get("mg_cd"));
        return generate(request.getCorpGr(), request.getDate("ymd"), mgCd, request.getFormat());
    }

    public RdReportService.ExportResult generate(String corpGr, LocalDate ymd, String mgCd, String format)
            throws Exception {
        if (corpGr == null || corpGr.isBlank() || mgCd == null || mgCd.isBlank() || ymd == null) {
            throw new IllegalArgumentException("운용사와 증권사 조건을 확인하세요.");
        }
        var transaction = new TransactionTemplate(transactionManager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        var rows = transaction.execute(status -> {
            // GZZX0RT는 같은 세션에서 읽고, 프로시저가 ROWID_IN에 쓴 행도 함께 롤백한다.
            status.setRollbackOnly();
            String rtKey = UUID.randomUUID().toString();
            mapper.prepareLedgerReport(corpGr, rtKey, Date.valueOf(ymd), mgCd);
            return mapper.selectLedgerReport(rtKey);
        });

        String company = companyMapper.selectCompanyName(corpGr);
        if (company == null || company.isBlank()) {
            company = corpGr;
        }
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("HEADING", ymd.format(PRINT_DATE) + " 기준가 재계산 내역");
        String filename = "원장생성작업내역_" + ymd.format(DateTimeFormatter.BASIC_ISO_DATE)
                + "_" + JasperReportEngine.sanitizeFilename(company, corpGr);
        return engine.fillAndExport(JRXML_PATH, parameters, rows, filename, format);
    }
}
