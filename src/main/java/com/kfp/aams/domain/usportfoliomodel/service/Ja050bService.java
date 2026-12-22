package com.kfp.aams.domain.usportfoliomodel.service;

import com.kfp.aams.domain.usportfoliomodel.dto.Ja050bDto;
import com.kfp.aams.domain.usportfoliomodel.mapper.Ja050bMapper;
import com.kfp.aams.domain.dailyadvisory.repository.Szm0iaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * W_JA050B 수기분개입력 서비스
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class Ja050bService {

    private final Ja050bMapper mapper;
    private final Szm0iaRepository szm0iaRepository;

    public Map<String, Object> retrieve(String corpGr, String trYmd, String workGb,
                                        String fundCd, String upmuGb, String trCd, Long seqNo) {
        if (trCd == null || trCd.isBlank()) {
            throw new IllegalArgumentException("거래코드를 입력하십시오.");
        }
        if (fundCd == null || fundCd.isBlank()) {
            throw new IllegalArgumentException("펀드코드를 입력하십시오.");
        }
        String resolvedWorkGb = (workGb == null || workGb.isBlank()) ? "1" : workGb.trim();
        String resolvedUpmuGb = (upmuGb == null || upmuGb.isBlank()) ? "1" : upmuGb.trim();
        Long resolvedSeqNo = seqNo;
        if (resolvedSeqNo == null || resolvedSeqNo == 0L) {
            Long maxSeq = mapper.selectMaxSeqNo(corpGr, trYmd, resolvedWorkGb, fundCd.trim(), resolvedUpmuGb, trCd.trim());
            resolvedSeqNo = (maxSeq != null ? maxSeq : 0L) + 1L;
        }
        String fundCurrency = findFundCurrency(corpGr, fundCd.trim());
        List<Ja050bDto> rows = mapper.selectList(corpGr, trYmd, resolvedWorkGb, fundCd.trim(), resolvedUpmuGb, trCd.trim(), resolvedSeqNo);

        Map<String, Object> result = new HashMap<>();
        result.put("seqNo", resolvedSeqNo);
        result.put("fundCurrency", fundCurrency != null && !fundCurrency.isBlank() ? fundCurrency.trim() : "KRW");
        result.put("rows", rows);
        return result;
    }

    public List<String> getHighlightDates(String corpGr) {
        return mapper.selectHighlightDates(corpGr);
    }

    public String getFundCurrency(String corpGr, String fundCd) {
        if (fundCd == null || fundCd.isBlank()) {
            return "KRW";
        }
        String cur = findFundCurrency(corpGr, fundCd.trim());
        return (cur != null && !cur.isBlank()) ? cur.trim() : "KRW";
    }

    private String findFundCurrency(String corpGr, String fundCd) {
        return szm0iaRepository.findByCorpGrAndFundCd(corpGr, fundCd)
                .map(entity -> entity.getFundCurrency())
                .orElse(null);
    }

    @Transactional
    public int save(String corpGr, String trYmd, String workGb, String fundCd,
                    String upmuGb, String trCd, Long seqNo, String fundCurrency, List<Ja050bDto> rows) {
        if (rows == null || rows.isEmpty()) {
            return 0;
        }

        // w_ja050b.srw dw_list::updatestart: 대차 금액차이 검증 (삭제 행 제외)
        BigDecimal dSum = BigDecimal.ZERO;
        BigDecimal cSum = BigDecimal.ZERO;
        for (Ja050bDto r : rows) {
            if (r == null) continue;
            boolean isDeleted = Boolean.TRUE.equals(r.getIsDeleted()) || "D".equalsIgnoreCase(r.getRowStatus());
            if (isDeleted) continue;
            dSum = dSum.add(r.getDAek() != null ? r.getDAek() : BigDecimal.ZERO);
            cSum = cSum.add(r.getCAek() != null ? r.getCAek() : BigDecimal.ZERO);
        }
        if (dSum.compareTo(cSum) != 0) {
            throw new IllegalArgumentException("대차 금액차이 오류");
        }

        String resolvedCurrency = (fundCurrency != null && !fundCurrency.isBlank()) ? fundCurrency.trim() : "KRW";
        int changed = 0;
        for (Ja050bDto r : rows) {
            if (r == null) continue;
            com.kfp.aams.common.service.WorkDateService.checkRowDate(trYmd, r.getTrYmd());
            r.setCorpGr(corpGr);
            if (r.getTrYmd() == null || r.getTrYmd().isBlank()) r.setTrYmd(trYmd);
            if (r.getWorkGb() == null || r.getWorkGb().isBlank()) r.setWorkGb(workGb);
            if (r.getFundCd() == null || r.getFundCd().isBlank()) r.setFundCd(fundCd);
            if (r.getUpmuGb() == null || r.getUpmuGb().isBlank()) r.setUpmuGb(upmuGb);
            if (r.getTrCd() == null || r.getTrCd().isBlank()) r.setTrCd(trCd);
            if (r.getSeqNo() == null || r.getSeqNo() == 0L) r.setSeqNo(seqNo);
            if (r.getFundCurrency() == null || r.getFundCurrency().isBlank()) r.setFundCurrency(resolvedCurrency);
            if (r.getChasu() == null) r.setChasu(0);
            if (r.getProcStep() == null) r.setProcStep(9);

            // 차변/대변 금액 동기화 (w_ja050b itemchanged 로직)
            BigDecimal d = r.getDAek() != null ? r.getDAek() : BigDecimal.ZERO;
            BigDecimal c = r.getCAek() != null ? r.getCAek() : BigDecimal.ZERO;
            if (d.compareTo(BigDecimal.ZERO) != 0) {
                r.setChadaeGb("D");
                r.setAek(d);
            } else if (c.compareTo(BigDecimal.ZERO) != 0) {
                r.setChadaeGb("C");
                r.setAek(c);
            } else {
                if (r.getChadaeGb() == null || r.getChadaeGb().isBlank()) r.setChadaeGb("C");
                if (r.getAek() == null) r.setAek(BigDecimal.ZERO);
            }

            boolean isDeleted = Boolean.TRUE.equals(r.getIsDeleted()) || "D".equalsIgnoreCase(r.getRowStatus());
            boolean isNew = Boolean.TRUE.equals(r.getIsNew()) || "C".equalsIgnoreCase(r.getRowStatus());
            boolean isUpdated = Boolean.TRUE.equals(r.getIsUpdated()) || "U".equalsIgnoreCase(r.getRowStatus());

            if (isDeleted) {
                if (!isNew) {
                    changed += mapper.deleteRow(r);
                }
            } else if (isNew) {
                changed += mapper.insertRow(r);
            } else if (isUpdated) {
                changed += mapper.updateRow(r);
            }
        }
        return changed;
    }
}
