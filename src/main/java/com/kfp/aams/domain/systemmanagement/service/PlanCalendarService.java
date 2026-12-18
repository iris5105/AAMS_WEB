package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.PlanCalendarDto;
import com.kfp.aams.domain.systemmanagement.mapper.PlanCalendarMapper;
import java.time.Year;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 달력관리(W_PLAN4CALENDAR / 9531) 서비스
 */
@Service
@RequiredArgsConstructor
public class PlanCalendarService {

    private static final String DEFAULT_SYS_ID = "SY";

    private final PlanCalendarMapper mapper;

    @Transactional(readOnly = true)
    public List<PlanCalendarDto> getCalendarList(String yyyy) {
        String cleanYear = normalizeYear(yyyy);
        List<PlanCalendarDto> rows = mapper.selectCalendarList(DEFAULT_SYS_ID, cleanYear);
        return rows != null ? rows : Collections.emptyList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> generateYearDraft(String yyyy, String userId) {
        String cleanYear = normalizeYear(yyyy);
        String safeUserId = (userId == null || userId.isBlank()) ? "SYSTEM" : userId.trim();
        int existingCount = mapper.countCalendarByYear(DEFAULT_SYS_ID, cleanYear);
        List<PlanCalendarDto> generated = mapper.selectGeneratedYearCalendar(DEFAULT_SYS_ID, cleanYear, safeUserId);
        if (generated == null || generated.isEmpty()) {
            throw new IllegalStateException("달력 데이터를 생성하지 못했습니다.");
        }
        for (PlanCalendarDto row : generated) {
            row.setIsNew(true);
            row.setIsUpdated(false);
            row.setIsDeleted(false);
            row.setRowStatus("C");
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("yyyy", cleanYear);
        res.put("existingCount", existingCount);
        res.put("rows", generated);
        res.put("message", cleanYear + "년도 달력 " + generated.size() + "일이 생성되었습니다. 확인 후 저장하세요.");
        return res;
    }

    @Transactional
    public Map<String, Object> saveCalendarRows(List<PlanCalendarDto> rows, String userId) {
        String safeUserId = (userId == null || userId.isBlank()) ? "SYSTEM" : userId.trim();
        int saved = 0;

        if (rows != null) {
            for (PlanCalendarDto row : rows) {
                if (row == null) continue;
                String ymd = row.getYmd() == null ? "" : row.getYmd().replaceAll("[^0-9]", "");
                if (ymd.length() != 8) continue;

                String sysId = (row.getSysId() == null || row.getSysId().isBlank()) ? DEFAULT_SYS_ID : row.getSysId().trim();
                String remark = row.getRemark() == null ? "" : row.getRemark().trim();
                String dayType = "HOL".equalsIgnoreCase(row.getDayType() == null ? "" : row.getDayType().trim())
                        ? "HOL"
                        : "NOR";

                row.setSysId(sysId);
                row.setYmd(ymd);
                row.setDayType(dayType);
                row.setRemark(remark);
                row.setRegId(safeUserId);
                row.setUpdId(safeUserId);
                saved += mapper.mergeCalendarRow(row);
            }
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("savedCount", saved);
        res.put("message", saved + "건이 저장되었습니다.");
        return res;
    }

    /**
     * PB cb_szx0hl clicked: 해당 연도 FW_CALENDAR의 HOL 항목을 SZX0HL(KR)에 반영
     */
    @Transactional
    public Map<String, Object> syncToSzx0hl(String yyyy, List<PlanCalendarDto> rows) {
        String cleanYear = normalizeYear(yyyy);
        List<PlanCalendarDto> source = (rows != null && !rows.isEmpty())
                ? rows
                : mapper.selectCalendarList(DEFAULT_SYS_ID, cleanYear);

        int updated = 0;
        int inserted = 0;
        if (source != null) {
            for (PlanCalendarDto row : source) {
                if (row == null) continue;
                if (!"HOL".equalsIgnoreCase(row.getDayType() == null ? "" : row.getDayType().trim())) {
                    continue;
                }
                String ymd = row.getYmd() == null ? "" : row.getYmd().replaceAll("[^0-9]", "");
                if (ymd.length() != 8) continue;
                String holiNm = row.getRemark() == null ? "" : row.getRemark().trim();

                int u = mapper.updateSzx0hlHoliday(ymd, holiNm);
                if (u > 0) {
                    updated += u;
                } else {
                    inserted += mapper.insertSzx0hlHoliday(ymd, holiNm);
                }
            }
        }

        int cleaned = mapper.deleteStaleSzx0hlHolidays(cleanYear);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("updatedCount", updated);
        res.put("insertedCount", inserted);
        res.put("cleanedCount", cleaned);
        res.put("message", "SZX0HL 반영 완료 (수정 " + updated + "건, 신규 " + inserted + "건, 정리 " + cleaned + "건)");
        return res;
    }

    private String normalizeYear(String raw) {
        String digits = raw == null ? "" : raw.replaceAll("[^0-9]", "");
        if (digits.length() >= 4) {
            return digits.substring(0, 4);
        }
        return String.valueOf(Year.now().getValue());
    }
}
