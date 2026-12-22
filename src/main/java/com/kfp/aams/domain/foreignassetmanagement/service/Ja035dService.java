package com.kfp.aams.domain.foreignassetmanagement.service;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.foreignassetmanagement.dto.Ja035dCodeDto;
import com.kfp.aams.domain.foreignassetmanagement.dto.Ja035dDto;
import com.kfp.aams.domain.foreignassetmanagement.mapper.Ja035dMapper;
import com.kfp.aams.domain.usportfoliomodel.repository.Syx2mmRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * W_JA035D 해외주식 권리(배당) 등록 서비스
 */
@Service
@RequiredArgsConstructor
public class Ja035dService {

    private final Ja035dMapper mapper;
    private final WorkDateService workDateService;
    private final Syx2mmRepository syx2mmRepository;

    @Transactional(readOnly = true)
    public List<Ja035dDto> getList(String corpGr, String ymd, String trCd, String rcd, String currency) {
        String yjCdParam = (rcd == null || rcd.isBlank()) ? "%" : rcd.trim();
        List<Ja035dDto> list = mapper.selectList(corpGr, ymd, trCd, yjCdParam);

        // w_ja035d.srw dw_list::retrieveend:
        // 영업일 >= workDate (manageData) 이고 조회결과 0건이며 G11/G12인 경우 SYM0YZ 보유잔고에서 자동 생성
        if (list.isEmpty() && ("G11".equals(trCd) || "G12".equals(trCd)) && rcd != null && !rcd.isBlank()) {
            String workDate = workDateService.getWorkDateOrDefault(corpGr);
            String normYmd = normalizeYmd(ymd);
            String normWork = normalizeYmd(workDate);
            if (!normYmd.isEmpty() && !normWork.isEmpty() && normYmd.compareTo(normWork) >= 0) {
                List<Ja035dDto> autoList = mapper.selectAutoPopulateFromSym0yz(corpGr, ymd, rcd.trim(), currency);
                long seq = 0L;
                for (Ja035dDto item : autoList) {
                    seq++;
                    item.setCorpGr(corpGr);
                    item.setPVisible(1);
                    item.setTrYmd(ymd);
                    item.setTrCd(trCd);
                    item.setTrSeq(seq);
                    item.setHwakjYmd(ymd);
                    item.setPyungaJoin(mapper.selectNextPyungaJoin(ymd));
                    item.setBsType(0L);
                    item.setIsNew(true);
                    item.setRowStatus("C");
                }
                return autoList;
            }
        }
        return list;
    }

    @Transactional(readOnly = true)
    public List<Ja035dCodeDto> getCodeList(String corpGr, String trCd, String ymd) {
        if (!"G16".equals(trCd) && !"G17".equals(trCd)) {
            return List.of();
        }
        return mapper.selectCodeList(corpGr, trCd, ymd);
    }

    @Transactional(readOnly = true)
    public List<String> getHighlightDates(String corpGr) {
        return mapper.selectHighlightDates(corpGr);
    }

    @Transactional(readOnly = true)
    public List<String> getPastTrCds(String corpGr, String ymd) {
        return mapper.selectPastTrCds(corpGr, ymd);
    }

    @Transactional(readOnly = true)
    public BigDecimal getTaxPer(String corpGr, String trustee) {
        if (trustee == null || trustee.isBlank()) {
            return BigDecimal.ZERO;
        }
        BigDecimal taxPer = syx2mmRepository.findFirstByCorpGrAndTrustee(corpGr, trustee.trim())
                .map(record -> record.getTaxPer())
                .orElse(null);
        return taxPer != null ? taxPer : BigDecimal.ZERO;
    }

    @Transactional(readOnly = true)
    public String nextPyungaJoin(String ymd) {
        return mapper.selectNextPyungaJoin(ymd);
    }

    @Transactional
    public int save(String corpGr, String ymd, String trCd, List<Ja035dDto> rows) {
        if (rows == null || rows.isEmpty()) {
            return 0;
        }

        int changed = 0;
        Long maxSeq = mapper.selectMaxTrSeq(corpGr, ymd, trCd);
        if (maxSeq == null) {
            maxSeq = 0L;
        }

        for (Ja035dDto row : rows) {
            if (row == null) continue;
            row.setCorpGr(corpGr);
            if (row.getTrYmd() == null || row.getTrYmd().isBlank()) {
                row.setTrYmd(ymd);
            }
            if (row.getTrCd() == null || row.getTrCd().isBlank()) {
                row.setTrCd(trCd);
            }

            boolean isDeleted = Boolean.TRUE.equals(row.getIsDeleted()) || "D".equalsIgnoreCase(row.getRowStatus());
            boolean isNew = Boolean.TRUE.equals(row.getIsNew()) || "C".equalsIgnoreCase(row.getRowStatus());
            boolean isUpdated = Boolean.TRUE.equals(row.getIsUpdated()) || "U".equalsIgnoreCase(row.getRowStatus());

            if (isDeleted) {
                if (!isNew) {
                    changed += mapper.deleteSyt0yg(row);
                }
            } else if (isNew) {
                if (row.getTrSeq() == null || row.getTrSeq() <= 0) {
                    maxSeq++;
                    row.setTrSeq(maxSeq);
                } else if (row.getTrSeq() > maxSeq) {
                    maxSeq = row.getTrSeq();
                }
                if (row.getPyungaJoin() == null || row.getPyungaJoin().isBlank()) {
                    row.setPyungaJoin(mapper.selectNextPyungaJoin(row.getTrYmd()));
                }
                if (row.getBsType() == null) {
                    row.setBsType(0L);
                }
                changed += mapper.insertSyt0yg(row);
            } else if (isUpdated) {
                changed += mapper.updateSyt0yg(row);
            }
        }

        // w_ja035d.srw dw_list::updateend: G16, G17 저장 시 END_TR_CD, END_YMD 업데이트
        if ("G16".equals(trCd) || "G17".equals(trCd)) {
            for (Ja035dDto row : rows) {
                if (row == null) continue;
                boolean isDeleted = Boolean.TRUE.equals(row.getIsDeleted()) || "D".equalsIgnoreCase(row.getRowStatus());
                if (!isDeleted) {
                    mapper.updateEndInfo(row);
                }
            }
        }

        return changed;
    }

    private String normalizeYmd(String ymd) {
        if (ymd == null) return "";
        return ymd.replace("-", "").replace(".", "").trim();
    }
}
