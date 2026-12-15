package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.common.service.WorkDateService;
import com.kfp.aams.domain.codemanagement.dto.Ja990jDto;
import com.kfp.aams.domain.codemanagement.mapper.Ja990jMapper;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class Ja990jService {
    private static final DateTimeFormatter ISO_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private final Ja990jMapper mapper;
    private final WorkDateService workDateService;

    public List<Ja990jDto> getList(String corpGr, String nationCd) {
        if (nationCd == null || nationCd.isBlank()) {
            return List.of();
        }
        String workDate = workDateService.getWorkDateOrDefault(corpGr);
        String year = (workDate != null && workDate.length() >= 4) ? workDate.substring(0, 4) : String.valueOf(LocalDate.now().getYear());
        return mapper.selectList(nationCd.trim(), year + "-01-01");
    }

    public List<Ja990jDto> getYearList(String nationCd, String yyyy) {
        if (nationCd == null || nationCd.isBlank() || yyyy == null || yyyy.isBlank()) {
            return List.of();
        }
        return mapper.selectYearList(nationCd.trim(), yyyy.trim());
    }

    @Transactional
    public int save(String nationCd, List<Ja990jDto> rows) {
        if (rows == null || rows.isEmpty()) return 0;
        int count = 0;
        for (Ja990jDto row : rows) {
            if (row == null) continue;
            if (row.getNationCd() == null || row.getNationCd().isBlank()) {
                row.setNationCd(nationCd);
            }
            if (row.getNationCd() == null || row.getNationCd().isBlank() || row.getHoliYmd() == null || row.getHoliYmd().isBlank()) {
                continue;
            }
            boolean isDeleted = Boolean.TRUE.equals(row.getIsDeleted()) || "D".equalsIgnoreCase(row.getRowStatus());
            boolean isNew = Boolean.TRUE.equals(row.getIsNew()) || "C".equalsIgnoreCase(row.getRowStatus());
            boolean isUpdated = Boolean.TRUE.equals(row.getIsUpdated()) || "U".equalsIgnoreCase(row.getRowStatus());

            if (isDeleted) {
                String keyYmd = (row.getOriginalHoliYmd() != null && !row.getOriginalHoliYmd().isBlank())
                        ? row.getOriginalHoliYmd() : row.getHoliYmd();
                count += mapper.deleteHoliday(row.getNationCd(), keyYmd);
            } else if (isNew) {
                count += mapper.insertHoliday(row);
            } else if (isUpdated) {
                count += mapper.updateHoliday(row);
            }
        }
        return count;
    }

    @Transactional
    public Map<String, Object> generateHolidays(String nationCd, String yyyy) {
        if (nationCd == null || nationCd.isBlank() || yyyy == null || !yyyy.trim().matches("\\d{4}")) {
            throw new IllegalArgumentException("국가코드와 4자리 연도를 확인하세요.");
        }
        String code = nationCd.trim().toUpperCase();
        String yearStr = yyyy.trim();
        int year = Integer.parseInt(yearStr);

        List<Ja990jDto> existing = mapper.selectYearList(code, yearStr);
        Set<String> existingDates = new HashSet<>();
        for (Ja990jDto item : existing) {
            if (item.getHoliYmd() != null) existingDates.add(item.getHoliYmd());
        }

        Map<String, String> toInsert = new LinkedHashMap<>();
        if ("KR".equals(code)) {
            addIfMissing(toInsert, existingDates, yearStr + "-01-01", "신정");
            addIfMissing(toInsert, existingDates, yearStr + "-03-01", "삼일절");
            addIfMissing(toInsert, existingDates, yearStr + "-05-01", "근로자의날");
            addIfMissing(toInsert, existingDates, yearStr + "-05-05", "어린이날");
            addIfMissing(toInsert, existingDates, yearStr + "-06-06", "현충일");
            addIfMissing(toInsert, existingDates, yearStr + "-07-17", "제헌절");
            addIfMissing(toInsert, existingDates, yearStr + "-08-15", "광복절");
            addIfMissing(toInsert, existingDates, yearStr + "-10-03", "개천절");
            addIfMissing(toInsert, existingDates, yearStr + "-10-09", "한글날");
        }
        addIfMissing(toInsert, existingDates, yearStr + "-12-25", "성탄절");

        LocalDate cur = LocalDate.of(year, 1, 1);
        LocalDate end = LocalDate.of(year, 12, 31);
        while (!cur.isAfter(end)) {
            if (cur.getDayOfWeek() == DayOfWeek.SATURDAY) {
                addIfMissing(toInsert, existingDates, cur.format(ISO_FMT), "토요휴무");
            } else if (cur.getDayOfWeek() == DayOfWeek.SUNDAY) {
                addIfMissing(toInsert, existingDates, cur.format(ISO_FMT), "일요일");
            }
            cur = cur.plusDays(1);
        }

        int inserted = 0;
        for (Map.Entry<String, String> entry : toInsert.entrySet()) {
            Ja990jDto dto = new Ja990jDto();
            dto.setNationCd(code);
            dto.setHoliYmd(entry.getKey());
            dto.setHoliNm(entry.getValue());
            inserted += mapper.insertHoliday(dto);
        }

        return Map.of(
                "success", true,
                "inserted", inserted,
                "items", mapper.selectYearList(code, yearStr)
        );
    }

    private void addIfMissing(Map<String, String> target, Set<String> existingDates, String ymd, String name) {
        if (!existingDates.contains(ymd) && !target.containsKey(ymd)) {
            target.put(ymd, name);
        }
    }
}
