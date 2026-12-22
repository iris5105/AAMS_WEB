package com.kfp.aams.domain.foreignassetmanagement.service;

import com.kfp.aams.domain.foreignassetmanagement.dto.Ja036Dto;
import com.kfp.aams.domain.foreignassetmanagement.dto.Ja036GuganDto;
import com.kfp.aams.domain.foreignassetmanagement.mapper.Ja036Mapper;
import com.kfp.aams.domain.usportfoliomodel.repository.Szx0waRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * W_JA036 외화 채권 종목등록 및 구간이자 서비스
 */
@Service
@RequiredArgsConstructor
public class Ja036Service {

    private final Ja036Mapper mapper;
    private final Szx0waRepository szx0waRepository;

    @Transactional(readOnly = true)
    public List<Ja036Dto> getList(String corpGr) {
        if (corpGr == null || corpGr.isBlank()) {
            return Collections.emptyList();
        }
        return mapper.selectList(corpGr.trim());
    }

    @Transactional(readOnly = true)
    public List<Ja036GuganDto> getGuganList(String corpGr, String jmCd, Integer nowNo) {
        if (corpGr == null || corpGr.isBlank() || jmCd == null || jmCd.isBlank()) {
            return Collections.emptyList();
        }
        return mapper.selectGuganList(corpGr.trim(), jmCd.trim(), nowNo);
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
    public Integer calcDays(String bfYmd, String afYmd, String daysCalcGb, String ijaDcf) {
        if (bfYmd == null || bfYmd.isBlank() || afYmd == null || afYmd.isBlank()) {
            return 0;
        }
        String gb = (daysCalcGb == null || daysCalcGb.isBlank()) ? "1" : daysCalcGb.trim();
        if (ijaDcf != null && !ijaDcf.isBlank()) {
            return mapper.selectCalcDcfIlsu(ijaDcf.trim(), bfYmd.trim(), afYmd.trim(), gb);
        }
        return mapper.selectCalcDays(bfYmd.trim(), afYmd.trim(), gb);
    }

    @Transactional
    public int saveAll(String corpGr, List<Ja036Dto> items) {
        if (corpGr == null || corpGr.isBlank() || items == null || items.isEmpty()) {
            return 0;
        }
        String resolvedCorpGr = corpGr.trim();
        int count = 0;

        for (Ja036Dto item : items) {
            if (item == null) continue;
            item.setCorpGr(resolvedCorpGr);
            if (item.getJasanGb() == null || item.getJasanGb().isBlank()) {
                item.setJasanGb("2");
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

    @Transactional
    public int saveGuganAll(String corpGr, String jmCd, String userId, List<Ja036GuganDto> items) {
        if (corpGr == null || corpGr.isBlank() || jmCd == null || jmCd.isBlank() || items == null || items.isEmpty()) {
            return 0;
        }
        String resolvedCorpGr = corpGr.trim();
        String resolvedJmCd = jmCd.trim();
        int count = 0;

        for (Ja036GuganDto item : items) {
            if (item == null) continue;
            item.setCorpGr(resolvedCorpGr);
            if (item.getJmCd() == null || item.getJmCd().isBlank()) {
                item.setJmCd(resolvedJmCd);
            }
            if (item.getIpUser() == null || item.getIpUser().isBlank()) {
                item.setIpUser(userId != null ? userId : "system");
            }

            boolean isDeleted = Boolean.TRUE.equals(item.getIsDeleted()) || "D".equalsIgnoreCase(item.getRowStatus());
            boolean isNew = Boolean.TRUE.equals(item.getIsNew()) || "C".equalsIgnoreCase(item.getRowStatus());
            boolean isUpdated = Boolean.TRUE.equals(item.getIsUpdated()) || "U".equalsIgnoreCase(item.getRowStatus());

            if (isDeleted) {
                if (item.getGuganNo() != null) {
                    count += mapper.deleteGugan(resolvedCorpGr, item.getJmCd().trim(), item.getGuganNo().intValue());
                }
            } else if (isNew) {
                if (item.getGuganNo() != null) {
                    count += mapper.insertGugan(item);
                }
            } else if (isUpdated) {
                if (item.getGuganNo() != null) {
                    count += mapper.updateGugan(item);
                }
            }
        }
        return count;
    }

    @Transactional
    public void generateGugan(String corpGr, String ymd, String jmCd) {
        if (corpGr == null || corpGr.isBlank() || jmCd == null || jmCd.isBlank()) {
            throw new IllegalArgumentException("회사그룹과 종목코드가 필요합니다.");
        }
        String formattedYmd = (ymd != null) ? ymd.trim().replace("-", ".") : "";
        Map<String, Object> params = new HashMap<>();
        params.put("corpGr", corpGr.trim());
        params.put("ymd", formattedYmd);
        params.put("jmCd", jmCd.trim());
        mapper.callSrSyj0ig(params);
    }
}
