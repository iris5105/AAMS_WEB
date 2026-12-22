package com.kfp.aams.domain.foreignassetmanagement.service;

import com.kfp.aams.domain.foreignassetmanagement.dto.Ja035cDto;
import com.kfp.aams.domain.foreignassetmanagement.mapper.Ja035cMapper;
import com.kfp.aams.domain.foreignassetmanagement.repository.Szx2mmRepository;
import com.kfp.aams.domain.usportfoliomodel.repository.Syx2mmRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class Ja035cService {
    private final Ja035cMapper mapper;
    private final Syx2mmRepository syx2mmRepository;
    private final Szx2mmRepository szx2mmRepository;

    @Transactional(readOnly = true)
    public List<Ja035cDto> getList(String corpGr, String ymd, String trCd) {
        return mapper.selectList(corpGr, ymd, trCd);
    }

    @Transactional(readOnly = true)
    public List<String> getHighlightDates(String corpGr) {
        return mapper.selectHighlightDates(corpGr);
    }

    @Transactional(readOnly = true)
    public BigDecimal getCurrencyRate(String corpGr, String ymd, String currency) {
        return mapper.selectCurrencyRate(corpGr, ymd, currency);
    }

    @Transactional(readOnly = true)
    public String getTrusteeCurrency(String corpGr, String trustee) {
        return syx2mmRepository.findFirstByCorpGrAndTrustee(corpGr, trustee)
                .map(record -> record.getCurrency())
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public String getTrusteeBankCurrency(String corpGr, String trustee) {
        return szx2mmRepository.findFirstByCorpGrAndTrCoCd(corpGr, trustee)
                .map(record -> record.getBankCd())
                .orElse(null);
    }

    @Transactional
    public int save(String corpGr, String ymd, String trCd, List<Ja035cDto> rows) {
        if (rows == null) return 0;
        Long maxSequence = mapper.selectMaxTrSeq(corpGr, ymd, trCd);
        long sequence = maxSequence == null ? 0L : maxSequence;
        int changed = 0;
        for (Ja035cDto row : rows) {
            if (row == null) continue;
            row.setCorpGr(corpGr);
            row.setTrYmd(ymd);
            row.setTrCd(trCd);
            if (row.getGyuljeYmd() == null || row.getGyuljeYmd().isBlank()) row.setGyuljeYmd(ymd);
            boolean deleted = Boolean.TRUE.equals(row.getIsDeleted()) || "D".equalsIgnoreCase(row.getRowStatus());
            boolean created = Boolean.TRUE.equals(row.getIsNew()) || "C".equalsIgnoreCase(row.getRowStatus());
            boolean updated = Boolean.TRUE.equals(row.getIsUpdated()) || "U".equalsIgnoreCase(row.getRowStatus());
            if (deleted) changed += mapper.delete(row);
            else if (created) { row.setTrSeq(++sequence); changed += mapper.insert(row); }
            else if (updated) changed += mapper.update(row);
        }
        return changed;
    }
}
