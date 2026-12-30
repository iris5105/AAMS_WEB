package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.jasper.JasperReportProvider;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.codemanagement.dto.Ja990fReportRowDto;
import com.kfp.aams.domain.codemanagement.mapper.Ja990fReportMapper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import lombok.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 거래코드별 회계분개 (W_JA990F) JasperReports Provider.
 * - reportKey: "ja990f"
 */
@Service
public class Ja990fJasperReportService implements JasperReportProvider {

    private static final String JRXML_PATH = "reports/ja990f_entries.jrxml";
    private static final int SHORTCUTS_PER_COLUMN = 46;

    private final Ja990fReportMapper mapper;
    private final PlatformTransactionManager transactionManager;
    private final JasperReportEngine engine;

    @Autowired
    public Ja990fJasperReportService(
            Ja990fReportMapper mapper,
            PlatformTransactionManager transactionManager,
            JasperReportEngine engine) {
        this.mapper = mapper;
        this.transactionManager = transactionManager;
        this.engine = engine;
    }

    /** 단위 테스트 호환 생성자 */
    public Ja990fJasperReportService(Ja990fReportMapper mapper, PlatformTransactionManager transactionManager) {
        this(mapper, transactionManager, JasperReportEngine.createStandalone(new KoreanReportFontResolver()));
    }

    @Override
    public String getReportKey() {
        return "ja990f";
    }

    @Override
    public String getRequiredProgramId() {
        return "W_JA990F";
    }

    @Override
    public RdReportService.ExportResult generate(JasperReportRequest request) throws Exception {
        String corpGr = request.getCorpGr();
        String trCd = request.getOrDefault("trCd", request.get("tr_cd"));
        return generateReport(corpGr, trCd, request.getFormat());
    }

    public byte[] preview(String corpGr, String trCd) throws Exception {
        return generateReport(corpGr, trCd, "html").getData();
    }

    public RdReportService.ExportResult generateReport(String corpGr, String trCd, String format) throws Exception {
        if (corpGr == null || corpGr.isBlank() || trCd == null || trCd.isBlank()) {
            throw new IllegalArgumentException("회사그룹과 거래코드를 선택하세요.");
        }
        var transaction = new TransactionTemplate(transactionManager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        var rows = transaction.execute(status -> {
            status.setRollbackOnly();
            String rtKey = UUID.randomUUID().toString();
            mapper.prepare(corpGr, rtKey, trCd);

            List<Row> result = new ArrayList<>();
            var entries = mapper.selectEntries(corpGr, rtKey);
            for (var entry : entries) {
                result.add(new Row(0, entry, null, null, false));
            }
            if (entries.isEmpty()) {
                result.add(new Row(0, null, null, null, false));
            }
            addShortcutPages(result, mapper.selectShortcuts(trCd));
            return result;
        });
        String baseName = "회계분개_" + JasperReportEngine.sanitizeFilename(trCd, "entries");
        return engine.fillAndExport(JRXML_PATH, new HashMap<>(), rows, baseName, format);
    }

    private void addShortcutPages(List<Row> rows, List<Ja990fReportRowDto> shortcuts) {
        if (shortcuts.isEmpty()) {
            rows.add(new Row(1, null, null, null, false));
            return;
        }
        int page = 0;
        for (int start = 0; start < shortcuts.size(); start += 2 * SHORTCUTS_PER_COLUMN) {
            page++;
            int rightStart = Math.min(start + SHORTCUTS_PER_COLUMN, shortcuts.size());
            int end = Math.min(rightStart + SHORTCUTS_PER_COLUMN, shortcuts.size());
            for (int left = start; left < rightStart; left++) {
                int right = rightStart + left - start;
                rows.add(new Row(page, null, shortcuts.get(left), right < end ? shortcuts.get(right) : null,
                        rightStart < end));
            }
        }
    }

    @Value
    public static class Row {
        int section;
        Ja990fReportRowDto entry;
        Ja990fReportRowDto leftShortcut;
        Ja990fReportRowDto rightShortcut;
        Boolean rightColumn;
    }
}
