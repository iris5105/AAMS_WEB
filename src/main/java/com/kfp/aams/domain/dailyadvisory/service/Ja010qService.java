package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010qDto;
import com.kfp.aams.domain.dailyadvisory.mapper.Ja010qMapper;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class Ja010qService {

    private final Ja010qMapper ja010qMapper;
    private final Ja010qJasperReportService jasperReportService;
    private final com.kfp.aams.common.service.WorkDateService workDateService;

    /**
     * 회사그룹별 기준일자 조회 (SZX0AA.JUNYONG_YMD 또는 HYUN_YMD)
     */
    public String getWorkDate(String corpGr) {
        return workDateService.getWorkDate(corpGr);
    }

    public List<Ja010qDto> selectJa010qList(String corpGr, java.time.LocalDate ymd) {
        if (corpGr == null || corpGr.isBlank() || ymd == null) {
            return Collections.emptyList();
        }
        return ja010qMapper.selectJa010qList(corpGr, ymd);
    }

    public RdReportService.ExportResult generateReport(String corpGr, String fundCd, String ymd,
            String haejiYmd, String afGyulYmd, String bfStart, String af, String format) throws Exception {
        if (corpGr == null || corpGr.isBlank() || fundCd == null || fundCd.isBlank()) {
            throw new IllegalArgumentException("회사 및 계좌를 선택해 주세요.");
        }
        LocalDate asOf = parseDate(ymd);
        if (asOf == null) {
            throw new IllegalArgumentException("조회 기준일을 입력해 주세요.");
        }
        LocalDate termination = parseDate(haejiYmd);
        // PB ole_rd::ue_retrieve: 해지 시 해지 전일, 그 외 기준일과 결산일 중 이른 날짜.
        if (termination != null) {
            LocalDate afDate = parseDate(af);
            asOf = afDate != null ? afDate : termination.minusDays(1);
        } else {
            LocalDate endDate = parseDate(afGyulYmd);
            if (endDate != null && endDate.isBefore(asOf)) {
                asOf = endDate;
            }
        }

        return jasperReportService.generateReport(corpGr.trim(), fundCd.trim(), parseDate(bfStart), asOf, format);
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim().replace("-", "").replace(".", ""), DateTimeFormatter.BASIC_ISO_DATE);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("보고서 날짜 형식을 확인해 주세요.", e);
        }
    }
}
