package com.kfp.aams.domain.foreignassetmanagement.service;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.foreignassetmanagement.dto.Ja035eCodeDto;
import com.kfp.aams.domain.foreignassetmanagement.dto.Ja035eDto;
import com.kfp.aams.domain.foreignassetmanagement.mapper.Ja035eMapper;
import com.kfp.aams.domain.usportfoliomodel.repository.Syx2mmRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * W_JA035E 해외주식 권리(증자/분할/기타) 등록 서비스
 */
@Service
@RequiredArgsConstructor
public class Ja035eService {

    private final Ja035eMapper mapper;
    private final WorkDateService workDateService;
    private final Syx2mmRepository syx2mmRepository;

    @Transactional(readOnly = true)
    public List<Ja035eDto> getList(String corpGr, String ymd, String trCd, String rcd, String currency) {
        String yjCdParam = (rcd == null || rcd.isBlank()) ? "%" : rcd.trim();
        if ("G92".equals(trCd)) {
            return mapper.selectG92List(corpGr, ymd, trCd, yjCdParam);
        }

        List<Ja035eDto> list = mapper.selectList(corpGr, ymd, trCd, yjCdParam);

        // w_ja035e.srw dw_list::retrieveend:
        // 영업일 >= workDate (manageData) 이고 조회결과 0건이며 G31/G35인 경우 SYM0YZ 보유잔고에서 자동 생성
        if (list.isEmpty() && ("G31".equals(trCd) || "G35".equals(trCd)) && rcd != null && !rcd.isBlank()) {
            String workDate = workDateService.getWorkDateOrDefault(corpGr);
            String normYmd = normalizeYmd(ymd);
            String normWork = normalizeYmd(workDate);
            if (!normYmd.isEmpty() && !normWork.isEmpty() && normYmd.compareTo(normWork) >= 0) {
                List<Ja035eDto> autoList = mapper.selectAutoPopulateFromSym0yz(corpGr, ymd, rcd.trim(), currency, null);
                long seq = 0L;
                for (Ja035eDto item : autoList) {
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
    public List<Ja035eDto> getSym0yzByJm(String corpGr, String ymd, String trCd, String jmCd, String excludeFundCd) {
        if (jmCd == null || jmCd.isBlank()) {
            return List.of();
        }
        List<Ja035eDto> list = mapper.selectAutoPopulateFromSym0yz(corpGr, ymd, jmCd.trim(), null, excludeFundCd);
        for (Ja035eDto item : list) {
            item.setCorpGr(corpGr);
            item.setPVisible(1);
            item.setTrYmd(ymd);
            item.setTrCd(trCd);
            item.setTrSeq(1L);
            item.setHwakjYmd(ymd);
            item.setPyungaJoin(mapper.selectNextPyungaJoin(ymd));
            item.setBsType(0L);
            item.setIsNew(true);
            item.setRowStatus("C");
        }
        return list;
    }

    @Transactional(readOnly = true)
    public List<Ja035eCodeDto> getCodeList(String corpGr, String trCd, String ymd) {
        if (!"G32".equals(trCd) && !"G36".equals(trCd)) {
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
    public int save(String corpGr, String ymd, String trCd, List<Ja035eDto> rows) {
        if (rows == null || rows.isEmpty()) {
            return 0;
        }

        int changed = 0;
        Long maxSeq = mapper.selectMaxTrSeq(corpGr, ymd, trCd);
        if (maxSeq == null) {
            maxSeq = 0L;
        }

        for (Ja035eDto row : rows) {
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
                if ("G92".equals(trCd)) {
                    if (row.getFundCd() == null || row.getFundCd().isBlank()) row.setFundCd("%");
                    if (row.getTrustee() == null || row.getTrustee().isBlank()) row.setTrustee("%");
                }
                changed += mapper.insertSyt0yg(row);
            } else if (isUpdated) {
                changed += mapper.updateSyt0yg(row);
            }
        }

        // w_ja035e.srw dw_list::updateend: G32, G36 저장 시 END_TR_CD, END_YMD 업데이트
        if ("G32".equals(trCd) || "G36".equals(trCd)) {
            for (Ja035eDto row : rows) {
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
