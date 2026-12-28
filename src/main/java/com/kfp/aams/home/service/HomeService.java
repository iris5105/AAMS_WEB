package com.kfp.aams.home.service;

import com.kfp.aams.home.dto.*;

import com.kfp.aams.home.mapper.HomeMapper;
import com.kfp.aams.home.mapper.querydsl.HomeQueryDslRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HomeService {

    private final HomeQueryDslRepository queryDslRepository;
    private final HomeMapper homeMapper;

    public java.util.Map<String,String> getPointColors() {
        var colors = new java.util.HashMap<String,String>();
        try {
            for (var color : homeMapper.selectPointColors()) {
                colors.put(color.name(), "rgb(%d,%d,%d)".formatted(color.red(), color.green(), color.blue()));
            }
        } catch (org.springframework.dao.DataAccessException ex) {
            log.warn("FW_SYS_COLOR_TO 조회 실패, 기본 색상을 사용합니다.", ex);
        }
        return colors;
    }

    /**
     * Tab 1 (dw_1 / d_home01): Single Table query via QueryDSL
     */
    public List<DayTrDto> getDayTrList(String corpGr) {
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        return queryDslRepository.findDayTrList(corpGr, today);
    }

    /**
     * Tab 2 - DW 2 (dw_2 / d_home02): Multi-table JOIN via MyBatis
     */
    public List<GyulAccountDto> getGyulAccountList(String corpGr) {
        return homeMapper.selectHome02List(corpGr);
    }

    /**
     * Tab 2 - DW 3 (dw_3 / d_home03): Multi-table JOIN via MyBatis
     */
    public List<RateChangeDto> getRateChangeList(String corpGr) {
        return homeMapper.selectHome03List(corpGr);
    }

    /**
     * Tab 3 (dw_4 / d_home04): Multi-table Subquery via MyBatis
     */
    public List<PublicStockDto> getPublicStockList(String corpGr) {
        return homeMapper.selectHome04List(corpGr);
    }

    /**
     * Tab 4 (dw_5 / d_home05): Multi-table JOIN via MyBatis
     */
    public List<SubscriptionDto> getSubscriptionList(String corpGr) {
        return homeMapper.selectHome05List(corpGr);
    }

    /**
     * Tab 5 (dw_6 / d_home06): Single Table query via QueryDSL
     */
    public List<ProposalDto> getProposalList(String corpGr) {
        return queryDslRepository.findProposalList(corpGr);
    }

    /**
     * Company List (SZX0AA): Single Table query via QueryDSL with DB fallback
     */
    public List<CompanyDto> getCompanyList() {
        try {
            List<CompanyDto> list = queryDslRepository.findCompanyList();
            if (list != null && !list.isEmpty()) {
                return list;
            }
        } catch (Exception e) {
            log.warn("Failed to fetch SZX0AA company list from DB: {}", e.getMessage());
        }

        // Fallback default companies when DB query fails or table is empty
        return List.of(
                CompanyDto.builder().corpGr(" ").companyName("데이터가 없습니다.").build());
    }

    /**
     * Notice Component (uo_allnotice / d_home5_notice_1): Multi-table Subquery via
     * MyBatis
     */
    public List<NoticeDto> getNoticeList(String userId) {
        return homeMapper.selectHome5NoticeList(userId != null ? userId : "GUEST");
    }

    /**
     * Dual-Axis Chart Component (uo_cht1 / dw_cht9): fw_day_chtdata via MyBatis
     */
    public List<ChtDataDto> getChtDataList(String corpGr, String ymd) {
        String targetYmd = (ymd != null && !ymd.isBlank()) ? ymd
                : LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        return homeMapper.selectChtDataList(corpGr, targetYmd);
    }
}
