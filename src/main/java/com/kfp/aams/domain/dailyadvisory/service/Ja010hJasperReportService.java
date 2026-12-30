package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.jasper.JasperReportProvider;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010hIoRowDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010hJasanBlockDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010hReportRowDto;
import com.kfp.aams.domain.dailyadvisory.mapper.Ja010hMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 자산명세표 (W_JA010H) JasperReports Provider.
 * - reportKey: "ja010h" (일반), "ja010h_coll" (담보포함)
 */
@Slf4j
@Service
public class Ja010hJasperReportService implements JasperReportProvider {

    private static final String ASSET_JRXML_PATH = "reports/ja010h_asset.jrxml";
    private static final String COLL_JRXML_PATH = "reports/ja010h_coll.jrxml";
    private static final DateTimeFormatter PRINTED_AT_FMT = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm:ss");

    private final Ja010hMapper ja010hMapper;
    private final JasperReportEngine engine;

    @Autowired
    public Ja010hJasperReportService(Ja010hMapper ja010hMapper, JasperReportEngine engine) {
        this.ja010hMapper = ja010hMapper;
        this.engine = engine;
    }

    /** 단위 테스트 호환 생성자 */
    public Ja010hJasperReportService(Ja010hMapper ja010hMapper, KoreanReportFontResolver fontResolver) {
        this(ja010hMapper, JasperReportEngine.createStandalone(fontResolver));
    }

    @Override
    public String getReportKey() {
        return "ja010h";
    }

    @Override
    public Set<String> getReportKeys() {
        return Set.of("ja010h", "ja010h_coll");
    }

    @Override
    public RdReportService.ExportResult generate(JasperReportRequest request) throws Exception {
        String corpGr = request.getCorpGr();
        LocalDate ymd = request.getDate("ymd");
        LocalDate bfYmd = request.getDate("bfYmd");
        String fundCd = request.get("fundCd");
        String fundNm = request.getOrDefault("fundNm", "자산명세표");
        boolean isColl = "ja010h_coll".equalsIgnoreCase(request.getReportKey())
                || request.getBoolean("isColl")
                || request.getBoolean("coll")
                || (ja010hMapper != null && ymd != null && fundCd != null && !fundCd.isBlank()
                    && ja010hMapper.checkCollCount(corpGr, ymd, fundCd) > 0);
        return generateReport(isColl, corpGr, ymd, bfYmd, fundCd, fundNm, request.getFormat());
    }

    public RdReportService.ExportResult generateReport(
            boolean isColl,
            String corpGr,
            LocalDate ymd,
            LocalDate bfYmd,
            String fundCd,
            String fundNm,
            String format) throws Exception {

        List<Ja010hReportRowDto> rows = ja010hMapper.selectJa010hReportRows(corpGr, ymd, fundCd);
        if (rows == null) rows = Collections.emptyList();

        Map<String, Object> summary = ja010hMapper.selectJa010hSummary(corpGr, ymd, fundCd);
        BigDecimal sunJasanAek = extractBigDecimal(summary, "SUN_JASAN_AEK");
        if (sunJasanAek.compareTo(BigDecimal.ZERO) == 0 && !rows.isEmpty() && rows.get(0).getSunJasanAek() != null) {
            sunJasanAek = rows.get(0).getSunJasanAek();
        }
        BigDecimal pyungJan = extractBigDecimal(summary, "PYUNG_JAN");
        BigDecimal seoljAek = extractBigDecimal(summary, "SEOLJ_AEK");

        List<Ja010hIoRowDto> ioList = ja010hMapper.selectJa010hIoList(corpGr, ymd, fundCd);
        if (ioList == null) ioList = Collections.emptyList();

        String acctNo = "";
        String trCoNm = "";
        for (Ja010hReportRowDto row : rows) {
            if (acctNo.isEmpty() && row.getAcctNo() != null && !row.getAcctNo().isBlank()) {
                acctNo = row.getAcctNo().trim();
            }
            if (trCoNm.isEmpty() && row.getTrCoNm() != null && !row.getTrCoNm().isBlank()) {
                trCoNm = row.getTrCoNm().trim();
            }
            if (!acctNo.isEmpty() && !trCoNm.isEmpty()) break;
        }

        String companyName = ja010hMapper.selectCompanyName(corpGr);

        log.info("[JA010H-JASPER] isColl={}, corpGr={}, ymd={}, fundCd={}, rows={}, ioRows={}, format={}",
                isColl, corpGr, ymd, fundCd, rows.size(), ioList.size(), format);

        return renderReport(
                isColl, corpGr, companyName, fundCd, fundNm, acctNo, trCoNm,
                ymd != null ? ymd.toString() : "", bfYmd != null ? bfYmd.toString() : "",
                sunJasanAek, pyungJan, seoljAek, rows, ioList, format);
    }

    public RdReportService.ExportResult renderReport(
            boolean isColl,
            String corpGr,
            String companyName,
            String fundCd,
            String fundNm,
            String acctNo,
            String trCoNm,
            String ymdStr,
            String bfYmdStr,
            BigDecimal sunJasanAek,
            BigDecimal pyungJan,
            BigDecimal seoljAek,
            List<Ja010hReportRowDto> rows,
            List<Ja010hIoRowDto> ioList,
            String format) throws Exception {

        String ymdClean = JasperReportEngine.cleanCompactYmd(ymdStr);
        String bfYmdClean = JasperReportEngine.cleanCompactYmd(bfYmdStr);
        List<Ja010hIoRowDto> safeIoList = ioList != null ? ioList : Collections.emptyList();

        Map<String, Object> params = new HashMap<>();
        params.put("REPORT_TITLE", isColl ? "자 산 현 황 (담보포함)" : "자 산 현 황");
        params.put("COMPANY_NAME", companyName != null && !companyName.isBlank() ? companyName : "AAMS");
        params.put("CORP_GR", corpGr != null ? corpGr : "");
        params.put("FUND_CD", fundCd != null ? fundCd : "");
        params.put("FUND_NM", fundNm != null ? fundNm : "");
        params.put("ACCT_NO", acctNo != null ? acctNo : "");
        params.put("TR_CO_NM", trCoNm != null ? trCoNm : "");
        params.put("YMD_TEXT", JasperReportEngine.formatKoreanYmd(ymdClean));
        params.put("BF_YMD_TEXT", JasperReportEngine.formatDotYmd(bfYmdClean));
        params.put("SUN_JASAN_AEK", sunJasanAek != null ? sunJasanAek : BigDecimal.ZERO);
        params.put("PYUNG_JAN", pyungJan != null ? pyungJan : BigDecimal.ZERO);
        params.put("SEOLJ_AEK", seoljAek != null ? seoljAek : BigDecimal.ZERO);
        params.put("IO_DATA_SOURCE", new JRBeanCollectionDataSource(safeIoList));
        params.put("HAS_IO_LIST", !safeIoList.isEmpty());
        params.put("PRINTED_AT", LocalDateTime.now().format(PRINTED_AT_FMT));

        List<Ja010hJasanBlockDto> blocks = groupByJasan(rows);
        String safeFundNm = JasperReportEngine.sanitizeFilename(fundNm, "자산명세표");
        String baseName = ymdClean + "_" + safeFundNm + "(" + (fundCd != null ? fundCd : "") + ")";

        return engine.fillAndExport(isColl ? COLL_JRXML_PATH : ASSET_JRXML_PATH, params, blocks, baseName, format);
    }

    private List<Ja010hJasanBlockDto> groupByJasan(List<Ja010hReportRowDto> rows) {
        if (rows == null || rows.isEmpty()) return Collections.emptyList();
        List<Ja010hJasanBlockDto> blocks = new ArrayList<>();
        String currentKey = rows.get(0).getJasanNm();
        List<Ja010hReportRowDto> currentList = new ArrayList<>();
        for (Ja010hReportRowDto row : rows) {
            if (!Objects.equals(currentKey, row.getJasanNm())) {
                blocks.add(Ja010hJasanBlockDto.fromRows(currentKey, currentList));
                currentKey = row.getJasanNm();
                currentList = new ArrayList<>();
            }
            currentList.add(row);
        }
        if (!currentList.isEmpty()) {
            blocks.add(Ja010hJasanBlockDto.fromRows(currentKey, currentList));
        }
        return blocks;
    }

    private BigDecimal extractBigDecimal(Map<String, Object> map, String key) {
        if (map == null || map.get(key) == null) return BigDecimal.ZERO;
        Object val = map.get(key);
        if (val instanceof BigDecimal bd) return bd;
        if (val instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        try {
            return new BigDecimal(val.toString().trim());
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }
}
