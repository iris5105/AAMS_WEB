package com.kfp.aams.domain.foreignassetmanagement.service;

import com.kfp.aams.domain.foreignassetmanagement.dto.Ja035Dto;
import com.kfp.aams.domain.foreignassetmanagement.mapper.Ja035Mapper;
import com.kfp.aams.domain.usportfoliomodel.repository.Sym0yaRepository;
import com.kfp.aams.domain.usportfoliomodel.repository.Szx0grRepository;
import com.kfp.aams.domain.usportfoliomodel.repository.Szx0waRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * W_JA035 외화파생(9) / 해외선물·옵션(A) 종목등록 서비스
 */
@Service
@RequiredArgsConstructor
public class Ja035Service {

    private final Ja035Mapper mapper;
    private final Sym0yaRepository sym0yaRepository;
    private final Szx0waRepository szx0waRepository;
    private final Szx0grRepository szx0grRepository;

    @Transactional(readOnly = true)
    public List<Ja035Dto> getList(String corpGr, String jasanGb) {
        if (corpGr == null || corpGr.isBlank()) {
            return Collections.emptyList();
        }
        String gb = (jasanGb == null || jasanGb.isBlank()) ? "9" : jasanGb.trim().toUpperCase();
        return mapper.selectList(corpGr.trim(), gb);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPage(String corpGr, String jasanGb, String keyword, int page, int size) {
        Map<String, Object> result = new HashMap<>();
        if (corpGr == null || corpGr.isBlank()) {
            result.put("data", Collections.emptyList());
            result.put("last_page", 1);
            result.put("last_row", 0);
            result.put("totalCount", 0L);
            return result;
        }
        String resolvedCorp = corpGr.trim();
        String gb = (jasanGb == null || jasanGb.isBlank()) ? "9" : jasanGb.trim().toUpperCase();
        String kw = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, Math.min(1000, size));
        int offset = (safePage - 1) * safeSize;

        long totalCount = sym0yaRepository.countTotal(resolvedCorp, gb, kw);
        List<Ja035Dto> data = totalCount > 0
                ? mapper.selectPageList(resolvedCorp, gb, kw, offset, safeSize)
                : Collections.emptyList();
        int lastPage = Math.max(1, (int) Math.ceil((double) totalCount / safeSize));

        result.put("data", data);
        result.put("last_page", lastPage);
        result.put("last_row", totalCount);
        result.put("totalCount", totalCount);
        return result;
    }

    @Transactional(readOnly = true)
    public String getCurrencyByNation(String nationCd) {
        if (nationCd == null || nationCd.isBlank()) {
            return "";
        }
        String cur = szx0waRepository.findFirstByNationCd(nationCd.trim().toUpperCase())
                .map(record -> record.getCurrency())
                .orElse(null);
        return cur != null ? cur.trim() : "";
    }

    @Transactional(readOnly = true)
    public String getNationByCurrency(String currency) {
        if (currency == null || currency.isBlank()) {
            return "";
        }
        String nation = szx0waRepository.findFirstByCurrency(currency.trim().toUpperCase())
                .map(record -> record.getNationCd())
                .orElse(null);
        return nation != null ? nation.trim() : "";
    }

    @Transactional(readOnly = true)
    public Map<String, String> resolveExchangeInfo(String stockGb) {
        Map<String, String> result = new HashMap<>();
        if (stockGb == null || stockGb.isBlank()) {
            result.put("balhNation", "");
            result.put("currency", "");
            return result;
        }
        String nation = szx0grRepository.findFirstByGrCdAndSebuCd("Q0", stockGb.trim().toUpperCase())
                .map(record -> record.getSebuCdEfnm())
                .orElse(null);
        String resolvedNation = nation != null ? nation.trim() : "";
        String resolvedCurrency = "";
        if (!resolvedNation.isEmpty()) {
            resolvedCurrency = getCurrencyByNation(resolvedNation);
        }
        result.put("balhNation", resolvedNation);
        result.put("currency", resolvedCurrency);
        return result;
    }

    @Transactional
    public int saveAll(String corpGr, String jasanGb, List<Ja035Dto> items) {
        if (corpGr == null || corpGr.isBlank() || items == null || items.isEmpty()) {
            return 0;
        }
        String resolvedCorpGr = corpGr.trim();
        String defaultGb = (jasanGb == null || jasanGb.isBlank()) ? "9" : jasanGb.trim().toUpperCase();
        int count = 0;

        for (Ja035Dto item : items) {
            if (item == null) continue;
            item.setCorpGr(resolvedCorpGr);
            if (item.getJasanGb() == null || item.getJasanGb().isBlank()) {
                item.setJasanGb(defaultGb);
            }
            if (item.getJsJongryu() == null || item.getJsJongryu().isBlank()) {
                item.setJsJongryu("1");
            }

            boolean isDeleted = Boolean.TRUE.equals(item.getIsDeleted()) || "D".equalsIgnoreCase(item.getRowStatus());
            boolean isNew = Boolean.TRUE.equals(item.getIsNew()) || "C".equalsIgnoreCase(item.getRowStatus());
            boolean isUpdated = Boolean.TRUE.equals(item.getIsUpdated()) || "U".equalsIgnoreCase(item.getRowStatus());

            if (isDeleted) {
                if (item.getJmCd() != null && !item.getJmCd().isBlank()) {
                    count += mapper.deleteItem(resolvedCorpGr, item.getJmCd().trim(), item.getJasanGb());
                }
            } else if (isNew) {
                if (item.getJmCd() != null && !item.getJmCd().isBlank()) {
                    item.setJmCd(item.getJmCd().trim());
                    count += mapper.insertItem(item);
                }
            } else if (isUpdated) {
                if (item.getJmCd() != null && !item.getJmCd().isBlank()) {
                    item.setJmCd(item.getJmCd().trim());
                    count += mapper.updateItem(item);
                }
            }
        }
        return count;
    }
}
