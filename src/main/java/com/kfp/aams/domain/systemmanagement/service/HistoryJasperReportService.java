package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.jasper.JasperReportProvider;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.JasperReportExportSupport;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.systemmanagement.mapper.HistoryManageMapper;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 시스템 이력관리 (History) JasperReports Provider.
 * - reportKey: "history_prt"
 */
@Service
public class HistoryJasperReportService implements JasperReportProvider {

    private static final String JRXML_PATH = "reports/history_prt.jrxml";
    private static final DateTimeFormatter REPORT_DATE = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private final HistoryManageMapper mapper;
    private final JasperReportEngine engine;

    @Autowired
    public HistoryJasperReportService(HistoryManageMapper mapper, JasperReportEngine engine) {
        this.mapper = mapper;
        this.engine = engine;
    }

    /** 단위 테스트 호환 생성자 */
    public HistoryJasperReportService(HistoryManageMapper mapper, JasperReportExportSupport exportSupport) {
        this(mapper, new JasperReportEngine(exportSupport));
    }

    @Override
    public String getReportKey() {
        return "history_prt";
    }

    @Override
    public String getRequiredProgramId() {
        return "W_HISTORY_PRT";
    }

    @Override
    @Transactional(readOnly = true)
    public RdReportService.ExportResult generate(JasperReportRequest request) throws Exception {
        if (request.getCorpGr().isBlank()) {
            throw new IllegalArgumentException("회사그룹을 선택하세요.");
        }
        LocalDate fromYmd = request.getDate("fromYmd");
        if (fromYmd == null) fromYmd = request.getDate("fymd");
        if (fromYmd == null) fromYmd = request.getDate("fr_ymd");
        LocalDate toYmd = request.getDate("toYmd");
        if (toYmd == null) toYmd = request.getDate("tymd");
        if (toYmd == null) toYmd = request.getDate("to_ymd");
        String sebuCd = request.getOrDefault("sebuCd", request.get("sebu_cd"));
        return generate(fromYmd, toYmd, sebuCd, request.getFormat());
    }

    @Transactional(readOnly = true)
    public RdReportService.ExportResult generate(LocalDate fromYmd, LocalDate toYmd, String sebuCd, String format)
            throws Exception {
        if (fromYmd == null || toYmd == null || fromYmd.isAfter(toYmd) || sebuCd == null || sebuCd.isBlank()) {
            throw new IllegalArgumentException("작업구간과 작업구분을 확인하세요.");
        }
        String start = fromYmd.format(REPORT_DATE);
        String end = toYmd.format(REPORT_DATE);
        var rows = mapper.selectHistoryReport(start, end, sebuCd);
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("PERIOD", start + " - " + end);

        String category = "%".equals(sebuCd) ? "전체" : rows.isEmpty() ? sebuCd : rows.getFirst().getSebuCdNm();
        if (category == null || category.isBlank()) {
            category = sebuCd;
        }
        String filename = "시스템이력관리_" + start.replace(".", "") + "_" + end.replace(".", "")
                + "_" + JasperReportEngine.sanitizeFilename(category, sebuCd);
        return engine.fillAndExport(JRXML_PATH, parameters, rows, filename, format);
    }
}
