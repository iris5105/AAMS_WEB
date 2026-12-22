package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.domain.dailyadvisory.dto.Ja010gDto;
import com.kfp.aams.domain.dailyadvisory.mapper.Ja010gMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010gFilterDto.RowKey;

@Slf4j
@Service
@RequiredArgsConstructor
public class Ja010gService {

    private final Ja010gMapper ja010gMapper;
    private final com.kfp.aams.domain.dailyadvisory.mapper.querydsl.Ja010gQueryDslRepository ja010gQueryDslRepository;
    private final com.kfp.aams.common.service.WorkDateService workDateService;

    @Transactional(readOnly = true)
    public List<Ja010gDto> selectJa010gList(String corpGr, java.time.LocalDate ymd) {
        List<Ja010gDto> list = ja010gMapper.selectJa010gList(corpGr, ymd);
        for (Ja010gDto dto : list) {
            BigDecimal yeStock = dto.getYeStockAek() != null ? dto.getYeStockAek() : BigDecimal.ZERO;
            BigDecimal uhStock = dto.getUhStockAek() != null ? dto.getUhStockAek() : BigDecimal.ZERO;
            BigDecimal uhStockGongmo = dto.getUhStockGongmo() != null ? dto.getUhStockGongmo() : BigDecimal.ZERO;
            BigDecimal gaek = dto.getGaek() != null ? dto.getGaek() : BigDecimal.ZERO;

            BigDecimal yeBond = dto.getYeBondAek() != null ? dto.getYeBondAek() : BigDecimal.ZERO;
            BigDecimal uhBond = dto.getUhBondAek() != null ? dto.getUhBondAek() : BigDecimal.ZERO;

            BigDecimal yeTot = dto.getYeTotAek() != null ? dto.getYeTotAek() : BigDecimal.ZERO;
            BigDecimal misuBaed = dto.getMisuBaedAek() != null ? dto.getMisuBaedAek() : BigDecimal.ZERO;
            BigDecimal gsonik = dto.getGsonik() != null ? dto.getGsonik() : BigDecimal.ZERO;
            BigDecimal uhNav = dto.getUhNav() != null ? dto.getUhNav() : BigDecimal.ZERO;
            BigDecimal mijigub = dto.getMijigubAek() != null ? dto.getMijigubAek() : BigDecimal.ZERO;

            // 주식차액: ye_stock_aek - uh_stock_aek + uh_stock_gongmo + gaek
            BigDecimal stockCha = yeStock.subtract(uhStock).add(uhStockGongmo).add(gaek);
            dto.setStockCha(stockCha);

            // 채권차액: ye_bond_aek - uh_bond_aek
            BigDecimal bondCha = yeBond.subtract(uhBond);
            dto.setBondCha(bondCha);

            // 순자산차액: (ye_tot_aek + misu_baed_aek + gsonik + uh_stock_gongmo) - (uh_nav + mijigub_aek)
            BigDecimal navCha = yeTot.add(misuBaed).add(gsonik).add(uhStockGongmo).subtract(uhNav.add(mijigub));
            dto.setNavCha(navCha);
        }
        return list;
    }

    @Transactional
    public int updateConfirmYmd(String corpGr, java.time.LocalDate ymd, List<RowKey> rows) {
        if (corpGr == null || corpGr.isBlank() || ymd == null || !ymd.toString().equals(getActionWorkDate(corpGr))) {
            throw new IllegalArgumentException("점검일자가 작업일자와 일치할 때만 차액반영이 가능합니다.");
        }
        if (rows == null || rows.isEmpty() || rows.stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalArgumentException("차액반영할 자료를 먼저 조회해주세요.");
        }
        Set<RowKey> targets = Set.copyOf(rows);
        var current = ja010gMapper.selectJa010gList(corpGr, ymd).stream()
                .map(row -> new RowKey(row.getFundCd(), row.getTrCoCd())).collect(java.util.stream.Collectors.toSet());
        if (!targets.equals(current)) throw new IllegalArgumentException("반영 대상이 변경되었습니다. 다시 조회해주세요.");
        int count = ja010gQueryDslRepository.updateConfirmYmd(corpGr, ymd, targets);
        if (count != targets.size()) throw new IllegalArgumentException("반영 대상이 변경되었습니다. 다시 조회해주세요.");
        return count;
    }

    public String getActionWorkDate(String corpGr) {
        return workDateService.getWorkDate(corpGr);
    }

    @Transactional(readOnly = true)
    public String getWorkDate(String corpGr) {
        return workDateService.getWorkDateFor2402Junyong(corpGr);
    }
}
