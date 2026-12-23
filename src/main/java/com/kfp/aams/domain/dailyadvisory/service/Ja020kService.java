package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.common.service.WorkDateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class Ja020kService {

    private final WorkDateService workDateService;
    private final Ja020kJasperReportService jasperReportService;

    /**
     * 회사그룹별 기준일자 조회 (공통 WorkDateService 위임)
     */
    public String getWorkDate(String corpGr) {
        return workDateService.getWorkDate(corpGr);
    }

    /**
     * 일(종목)별 운용현황 (W_JA020K) JasperReports 리포트 생성
     * - 자료구분 1110: 공모주 우선배정 고위험고수익투자신탁 운용현황 (ja020k_1110.jrxml)
     * - 자료구분 1120: 고위험고수익채권투자신탁 운용 현황 (ja020k_1120.jrxml)
     * - 그 외 자료구분: 기관일임 운용 현황 (ja020k_1120.jrxml)
     */
    public RdReportService.ExportResult generateReport(
            String corpGr,
            String seriesGb,
            String ymd,
            String format) throws Exception {
        if ("1110".equals(seriesGb)) {
            return jasperReportService.generate1110Report(corpGr, seriesGb, ymd, format);
        }
        if ("1120".equals(seriesGb)) {
            return jasperReportService.generate1120Report(corpGr, seriesGb, ymd, format);
        }
        return jasperReportService.generateOtherReport(corpGr, seriesGb, ymd, format);
    }
}
