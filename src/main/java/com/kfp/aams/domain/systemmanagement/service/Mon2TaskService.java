package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.Mon2TaskEventDto;
import com.kfp.aams.domain.systemmanagement.dto.Mon2TaskPlanWeekDto;
import com.kfp.aams.domain.systemmanagement.mapper.Mon2TaskMapper;
import com.kfp.aams.security.UserPrincipal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 회사별 일정보기(W_MON2TASK / 9552) 서비스
 * - 좌측: 월간 회사일정 달력 (FW_CALENDAR + FW_PLANUSER, user_id='all')
 * - 우측: 월간 권리·거래 발생 내역 (SJT0HK/SJT0H1, SJT0SK/SJM0JM, SJT0BK/SJT0BM)
 */
@Service
@RequiredArgsConstructor
public class Mon2TaskService {

    private static final String DEFAULT_SYS_ID = "SY";
    private static final String COMPANY_PLAN_USER_ID = "all";
    private static final DateTimeFormatter COMPACT_YM = DateTimeFormatter.ofPattern("yyyyMM");

    private final Mon2TaskMapper mapper;

    @Transactional(readOnly = true)
    public Map<String, Object> getMonthlyData(String corpGrParam, String ym, UserPrincipal principal) {
        String corpGr = resolveCorpGr(corpGrParam, principal);
        String cleanYm = normalizeCompactYm(ym);

        List<Mon2TaskPlanWeekDto> planWeeks = mapper.selectMonthlyPlan(
                corpGr, DEFAULT_SYS_ID, cleanYm, COMPANY_PLAN_USER_ID);
        List<Mon2TaskEventDto> events = mapper.selectMonthlyEvents(corpGr, cleanYm);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("corpGr", corpGr);
        result.put("ym", cleanYm);
        result.put("planWeeks", planWeeks != null ? planWeeks : Collections.emptyList());
        result.put("events", events != null ? events : Collections.emptyList());
        return result;
    }

    private String resolveCorpGr(String corpGrParam, UserPrincipal principal) {
        String requested = trimToEmpty(corpGrParam);
        if (!requested.isEmpty()) {
            return requested;
        }
        String principalCorpGr = principal != null ? trimToEmpty(principal.getCorpGr()) : "";
        if (principalCorpGr.isEmpty()) {
            throw new AccessDeniedException("회사그룹 정보가 없어 회사별 일정을 조회할 수 없습니다.");
        }
        return principalCorpGr;
    }

    private String normalizeCompactYm(String raw) {
        if (raw == null || raw.isBlank()) {
            return YearMonth.now().format(COMPACT_YM);
        }
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.length() >= 6) {
            return digits.substring(0, 6);
        }
        return YearMonth.now().format(COMPACT_YM);
    }

    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
