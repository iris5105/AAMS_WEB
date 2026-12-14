package com.kfp.aams.domain.foreignassetmanagement.service;

import com.kfp.aams.domain.foreignassetmanagement.dto.Ja036dDto;
import com.kfp.aams.domain.foreignassetmanagement.entity.Syt0Tax;
import com.kfp.aams.domain.foreignassetmanagement.entity.Syt0TaxId;
import com.kfp.aams.domain.foreignassetmanagement.mapper.Ja036dMapper;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class Ja036dService {
    private final Ja036dMapper mapper;
    private final EntityManager entityManager;

    @Transactional(readOnly = true)
    public List<Ja036dDto> getList(String corpGr, String ymd) {
        if (corpGr == null || corpGr.isBlank() || ymd == null || ymd.isBlank()) return Collections.emptyList();
        return mapper.selectList(corpGr.trim(), ymd);
    }

    @Transactional(readOnly = true)
    public List<String> getHighlightDates(String corpGr) {
        if (corpGr == null || corpGr.isBlank()) return Collections.emptyList();
        return mapper.selectHighlightDates(corpGr.trim());
    }

    @Transactional
    public int save(String corpGr, List<Ja036dDto> items) {
        if (corpGr == null || corpGr.isBlank() || items == null || items.isEmpty()) return 0;
        int count = 0;
        for (Ja036dDto item : items) {
            if (item == null) continue;
            boolean isDeleted = Boolean.TRUE.equals(item.getIsDeleted()) || "D".equalsIgnoreCase(item.getRowStatus());
            boolean isUpdated = Boolean.TRUE.equals(item.getIsUpdated()) || "U".equalsIgnoreCase(item.getRowStatus());
            if (!isDeleted && !isUpdated) continue;

            Syt0Tax tax = entityManager.find(Syt0Tax.class, toId(corpGr.trim(), item));
            if (tax == null) throw new IllegalArgumentException("환급 대상 거래를 찾을 수 없습니다.");
            if (isDeleted) {
                entityManager.remove(tax);
            } else {
                tax.applyRefund(parseDate(item.getRequestYmd()), item.getRequestAek(),
                        parseDate(item.getReturnYmd()), item.getReturnAek());
            }
            count++;
        }
        return count;
    }

    private Syt0TaxId toId(String corpGr, Ja036dDto item) {
        Syt0TaxId id = new Syt0TaxId();
        id.setCorpGr(corpGr);
        id.setYmd(parseDate(item.getYmd()));
        id.setTrYmd(parseDate(item.getTrYmd()));
        id.setTrCd(item.getTrCd());
        id.setFundCd(item.getFundCd());
        id.setTrSeq(item.getTrSeq());
        id.setTrCoCd(item.getTrCoCd());
        return id;
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) return null;
        String digits = value.replaceAll("[^0-9]", "");
        if (digits.length() != 8) throw new IllegalArgumentException("날짜 형식이 올바르지 않습니다.");
        return LocalDate.of(Integer.parseInt(digits.substring(0, 4)), Integer.parseInt(digits.substring(4, 6)), Integer.parseInt(digits.substring(6, 8)));
    }
}
