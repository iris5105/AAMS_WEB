package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.Mon2TaskWeekDto;
import com.kfp.aams.domain.systemmanagement.mapper.Mon2TaskListMapper;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 월별업무공지(W_MON2TASKLIIST / 9511) 서비스
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class Mon2TaskListService {

    private static final String DEFAULT_SYS_ID = "SY";
    private static final DateTimeFormatter COMPACT_YM = DateTimeFormatter.ofPattern("yyyyMM");

    private final Mon2TaskListMapper mapper;

    public List<Mon2TaskWeekDto> getMonthlyCalendar(String ym) {
        String cleanYm = normalizeCompactYm(ym);
        List<Mon2TaskWeekDto> rows = mapper.selectMonthlyCalendar(DEFAULT_SYS_ID, cleanYm);
        return rows != null ? rows : Collections.emptyList();
    }

    private String normalizeCompactYm(String raw) {
        String digits = raw == null ? "" : raw.replaceAll("[^0-9]", "");
        if (digits.length() >= 6) {
            return digits.substring(0, 6);
        }
        return YearMonth.now().format(COMPACT_YM);
    }
}
