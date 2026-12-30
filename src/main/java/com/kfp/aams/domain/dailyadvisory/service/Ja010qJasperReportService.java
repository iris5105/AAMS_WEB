package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.jasper.JasperReportProvider;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010qReportData;
import com.kfp.aams.domain.dailyadvisory.mapper.Ja010qMapper;
import com.kfp.aams.domain.dailyadvisory.mapper.Uzm0hyMapper;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

/**
 * 투자일임계약 만기(중도해지) 성과수수료 (W_JA010Q) JasperReports Provider.
 * - reportKey: "ja010q"
 */
@Service
public class Ja010qJasperReportService implements JasperReportProvider {

    private static final String TITLE = "투자일임계약 만기(중도해지) 성과수수료";
    private static final String TEMPLATE = "reports/ja010q_commission.jrxml";
    private static final DateTimeFormatter PRINT_TIME = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm:ss");

    private final Ja010qMapper mapper;
    private final Uzm0hyMapper companyMapper;
    private final JasperReportEngine engine;

    @Autowired
    public Ja010qJasperReportService(Ja010qMapper mapper, Uzm0hyMapper companyMapper, JasperReportEngine engine) {
        this.mapper = mapper;
        this.companyMapper = companyMapper;
        this.engine = engine;
    }

    /** 단위 테스트 호환 생성자 */
    public Ja010qJasperReportService(
            Ja010qMapper mapper, Uzm0hyMapper companyMapper, KoreanReportFontResolver fontResolver) {
        this(mapper, companyMapper, JasperReportEngine.createStandalone(fontResolver));
    }

    @Override
    public String getReportKey() {
        return "ja010q";
    }

    @Override
    public RdReportService.ExportResult generate(JasperReportRequest request) throws Exception {
        LocalDate startDate = request.getDate("startDate");
        if (startDate == null) startDate = request.getDate("fymd");
        LocalDate asOf = request.getDate("asOf");
        if (asOf == null) asOf = request.getDate("ymd");
        return generateReport(request.getCorpGr(), request.get("fundCd"), startDate, asOf, request.getFormat());
    }

    public RdReportService.ExportResult generateReport(String corpGr, String fundCd, LocalDate startDate,
            LocalDate asOf, String format) throws Exception {
        Ja010qReportData.Contract contract = mapper.selectReportContract(corpGr, fundCd, asOf);
        boolean ipo = contract != null && "+J".equals(contract.getTargetJasan());
        Ja010qReportData.Commission commission = ipo ? mapper.selectReportCommission(corpGr, fundCd, asOf) : null;
        List<Ja010qReportData.Trade> trades = ipo
                ? mapper.selectReportTrades(corpGr, fundCd,
                        startDate != null ? startDate : LocalDate.parse(contract.getContractDate()), asOf)
                : List.of();

        Map<String, Object> params = new HashMap<>();
        params.put("TITLE", TITLE);
        params.put("CONTRACT", contract);
        params.put("IS_GENERAL", contract != null && "++".equals(contract.getTargetJasan()));
        params.put("IS_IPO", ipo);
        params.put("HAS_TRADES", !trades.isEmpty());
        params.put("COMMISSION", commission);
        params.put("COMPANY_NAME", companyMapper.selectCompanyName(corpGr));
        params.put("COMPANY_STAMP", readCompanyStamp(corpGr));
        params.put("PRINTED_AT", LocalDateTime.now().format(PRINT_TIME));
        BigDecimal excess = excess(contract);
        params.put("EXCESS", excess);
        params.put("GENERAL_FEE", fee(excess, contract == null ? null : contract.getSuccessPer()));
        // 원본 MRD 최종정산액은 계약 수수료율과 별도로 초과수익에 15%를 적용한다.
        params.put("FINAL_FEE", fee(excess, BigDecimal.valueOf(15)));

        List<Ja010qReportData.Trade> rows = ipo && trades.isEmpty() ? List.of(new Ja010qReportData.Trade()) : trades;
        String fundName = contract != null && contract.getFundNm() != null ? contract.getFundNm() : "성과보수상세";
        String base = asOf.format(DateTimeFormatter.BASIC_ISO_DATE) + "_"
                + JasperReportEngine.sanitizeFilename(fundName, "성과보수상세")
                + "(" + JasperReportEngine.sanitizeFilename(fundCd, "") + ")";
        return engine.fillAndExport(TEMPLATE, params, rows, base, format);
    }

    private BigDecimal excess(Ja010qReportData.Contract contract) {
        if (contract == null || contract.getNav() == null || contract.getPrincipal() == null) {
            return null;
        }
        return contract.getNav().subtract(contract.getPrincipal());
    }

    private byte[] readCompanyStamp(String corpGr) throws Exception {
        if (corpGr == null || !corpGr.matches("[0-9]{4}")) {
            return null;
        }
        var resource = new ClassPathResource("static/img/report/stamp_" + corpGr + ".png");
        if (!resource.exists()) {
            return null;
        }
        try (InputStream input = resource.getInputStream()) {
            return input.readAllBytes();
        }
    }

    private BigDecimal fee(BigDecimal excess, BigDecimal rate) {
        if (excess == null) return null;
        if (excess.signum() <= 0) return BigDecimal.ZERO;
        return rate == null ? null : excess.multiply(rate).movePointLeft(2).setScale(-4, RoundingMode.DOWN);
    }
}
