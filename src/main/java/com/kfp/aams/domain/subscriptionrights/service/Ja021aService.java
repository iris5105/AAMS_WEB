package com.kfp.aams.domain.subscriptionrights.service;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.dailyadvisory.repository.Sjx0jbRepository;
import com.kfp.aams.domain.subscriptionrights.dto.Ja021aDetailDto;
import com.kfp.aams.domain.subscriptionrights.dto.Ja021aMasterDto;
import com.kfp.aams.domain.subscriptionrights.dto.Ja021aSaveDto;
import com.kfp.aams.domain.subscriptionrights.mapper.Ja021aMapper;
import com.kfp.aams.home.repository.Szx0aaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kfp.aams.config.WebConfig;
import com.kfp.aams.security.SecurityPrincipalResolver;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class Ja021aService {

    private final Ja021aMapper ja021aMapper;
    private final WorkDateService workDateService;
    private final Sjx0jbRepository sjx0jbRepository;
    private final Szx0aaRepository szx0aaRepository;

    /**
     * 작업일자 조회 (SZX0AA.HYUN_YMD)
     */
    @Transactional(readOnly = true)
    public String getWorkDate(String corpGr) {
        return workDateService.getWorkDate(corpGr);
    }

    /**
     * 마스터 목록 조회 (d_ja021a1)
     */
    @Transactional(readOnly = true)
    public List<Ja021aMasterDto> getMasterList(String workCorp, String corpGr, String ymd, String trCd) {
        if (ymd == null || ymd.isBlank() || trCd == null || trCd.isBlank()) {
            return Collections.emptyList();
        }
        String workDate = validateDate(workCorp, ymd, false);
        String queryCorpGr = target(workCorp, corpGr);
        return ja021aMapper.selectMasterList(queryCorpGr, ymd, trCd, workDate);
    }

    /**
     * 디테일 목록 조회 (d_ja021a2)
     */
    @Transactional(readOnly = true)
    public List<Ja021aDetailDto> getDetailList(String workCorp, String corpGr, String ymd, String trCd, String balhCo) {
        if (ymd == null || ymd.isBlank() || trCd == null || trCd.isBlank() || balhCo == null || balhCo.isBlank()) {
            return Collections.emptyList();
        }
        String workDate = validateDate(workCorp, ymd, false);
        String queryCorpGr = target(workCorp, corpGr);
        return ja021aMapper.selectDetailList(queryCorpGr, ymd, trCd, balhCo, workDate);
    }

    /**
     * 발행기관 액면가 조회
     */
    @Transactional(readOnly = true)
    public BigDecimal getBalhAekm(String balhCo) {
        if (balhCo == null || balhCo.isBlank()) {
            return BigDecimal.ZERO;
        }
        BigDecimal aekm = sjx0jbRepository.findById(balhCo)
                .map(record -> record.getAekm())
                .orElse(null);
        return aekm != null ? aekm : BigDecimal.ZERO;
    }

    /**
     * 우선주 구분 조회 (3 or 1)
     */
    @Transactional(readOnly = true)
    public String getWoosStockMethod(String balhCo) {
        if (balhCo == null || balhCo.isBlank()) {
            return "1";
        }
        String result = ja021aMapper.selectWoosStockMethod(balhCo);
        return (result != null && !result.isBlank()) ? result : "1";
    }

    private String target(String workCorp, String target) {
        if (workCorp == null || workCorp.isBlank() || "%".equals(workCorp)
                || (!workCorp.equals(target) && !"%".equals(target))) {
            throw new IllegalArgumentException("배당적용대상을 확인하세요.");
        }
        return target;
    }

    @Transactional(readOnly = true)
    public String validateDate(String workCorp, String ymd, boolean editing) {
        LocalDate date = WebConfig.parseLocalDate(ymd);
        if (date == null) throw new IllegalArgumentException("공시적용일을 확인하세요.");
        if ("1".equals(ja021aMapper.selectStockHoliday(date))) {
            throw new IllegalArgumentException("휴장일을 입력하셨습니다.");
        }
        String workDate = getWorkDate(workCorp);
        if (editing && !SecurityPrincipalResolver.isAdmin()
                && (workDate == null || workDate.isBlank() || date.isBefore(WebConfig.parseLocalDate(workDate)))) {
            throw new IllegalArgumentException("작업일 이전의 공시는 수정할 수 없습니다.");
        }
        return workDate;
    }

    private void checkKey(String corpGr, String trCd, String rowCorp, String rowCode, String balhCo) {
        if (!corpGr.equals(rowCorp) || trCd == null || trCd.isBlank() || !trCd.equals(rowCode)
                || balhCo == null || balhCo.isBlank()) {
            throw new IllegalArgumentException("배당적용대상, 거래코드 및 발행기관을 확인하세요.");
        }
    }

    /**
     * 일괄 CUD 저장
     */
    @Transactional
    public void save(String workCorp, Ja021aSaveDto saveDto) {
        if (saveDto == null) return;

        String corpGr = target(workCorp, saveDto.getCorpGr());
        String ymd = saveDto.getYmd();
        validateDate(workCorp, ymd, true);
        String trCd = saveDto.getTrCd();

        List<Ja021aMasterDto> moved = new java.util.ArrayList<>();
        // 1. 마스터 저장 처리
        if (saveDto.getMasterList() != null) {
            for (Ja021aMasterDto m : saveDto.getMasterList()) {
                WorkDateService.checkRowDate(ymd, m.getTrYmd());
                checkKey(corpGr, trCd, m.getCorpGr(), m.getTrCd(), m.getBalhCo());
                m.setTrYmd(ymd);
                if (m.getOriginalBalhCo() == null || m.getOriginalBalhCo().isBlank()) m.setOriginalBalhCo(m.getBalhCo());

                // dw_list.itemchanged_next의 백분율과 저장 비율을 동기화한다.
                m.setCashIlbanRt(ratio(m.getCashIlbanPer()));
                m.setCashWoosRt(ratio(m.getCashWoosPer()));
                m.setStockIlbanRt(ratio(m.getStockIlbanPer()));
                m.setStockWoosRt(ratio(m.getStockWoosPer()));
                if (Boolean.TRUE.equals(m.getIsDeleted()) || "D".equalsIgnoreCase(m.getRowStatus())) {
                    m.setBalhCo(m.getOriginalBalhCo());
                    ja021aMapper.deleteDetailsByMaster(m);
                    ja021aMapper.deleteMaster(m);
                } else if (Boolean.TRUE.equals(m.getIsNew()) || "C".equalsIgnoreCase(m.getRowStatus())) {
                    ja021aMapper.insertMaster(m);
                } else if (Boolean.TRUE.equals(m.getIsUpdated()) || "U".equalsIgnoreCase(m.getRowStatus())) {
                    if (ja021aMapper.updateMaster(m) != 1) throw new IllegalArgumentException("변경할 발행기관을 다시 조회하세요.");
                    if (!m.getOriginalBalhCo().equals(m.getBalhCo())) {
                        ja021aMapper.moveDetails(m);
                        moved.add(m);
                    }
                }
            }
        }

        // 2. 디테일 저장 처리
        if (saveDto.getDetailList() != null) {
            for (Ja021aDetailDto d : saveDto.getDetailList()) {
                WorkDateService.checkRowDate(ymd, d.getTrYmd());
                checkKey(corpGr, trCd, d.getCorpGr(), d.getTrCd(), d.getBalhCo());
                d.setTrYmd(ymd);
                if (d.getOriginalJjCd() == null || d.getOriginalJjCd().isBlank()) d.setOriginalJjCd(d.getJjCd());
                boolean deleting = Boolean.TRUE.equals(d.getIsDeleted()) || "D".equalsIgnoreCase(d.getRowStatus());
                if (!deleting && (d.getJjCd() == null || d.getJjCd().isBlank()
                        || ja021aMapper.countEligibleStock(d.getBalhCo(), d.getJjCd()) == 0)) {
                    throw new IllegalArgumentException("발행기관에 해당하는 우선주를 선택하세요.");
                }

                if (deleting) {
                    d.setJjCd(d.getOriginalJjCd());
                    ja021aMapper.deleteDetail(d);
                } else if (Boolean.TRUE.equals(d.getIsNew()) || "C".equalsIgnoreCase(d.getRowStatus())) {
                    ja021aMapper.insertDetail(d);
                } else if (Boolean.TRUE.equals(d.getIsUpdated()) || "U".equalsIgnoreCase(d.getRowStatus())) {
                    if (ja021aMapper.updateDetail(d) != 1) throw new IllegalArgumentException("변경할 종목을 다시 조회하세요.");
                }
            }
        }
        for (Ja021aMasterDto issuer : moved) {
            if (ja021aMapper.countInvalidDetails(issuer) != 0) {
                throw new IllegalArgumentException("변경한 발행기관에 맞게 상세 종목도 수정하세요.");
            }
        }
    }

    private static BigDecimal ratio(BigDecimal percent) {
        return percent == null ? null : percent.movePointLeft(2);
    }

    /**
     * 달력 하이라이트용 공시일자 목록 조회 (SJT0BK)
     */
    @Transactional(readOnly = true)
    public List<String> getHighlightDates(String corpGr) {
        String queryCorpGr = (corpGr != null && !corpGr.isBlank() && !"%".equals(corpGr.trim())) ? corpGr.trim() : null;
        return ja021aMapper.selectHighlightDates(queryCorpGr);
    }

    /**
     * 운용사명 조회 (SZX0AA.COMPANY_NAME)
     */
    @Transactional(readOnly = true)
    public String getCompanyName(String corpGr) {
        if (corpGr == null || corpGr.isBlank()) {
            return "";
        }
        String name = szx0aaRepository.findById(corpGr.trim())
                .map(company -> company.getCompanyName())
                .orElse(null);
        return name != null ? name.trim() : "";
    }
}
