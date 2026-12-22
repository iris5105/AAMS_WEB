package com.kfp.aams.common.service;

import com.kfp.aams.common.mapper.WorkDateMapper;
import com.kfp.aams.security.SecurityPrincipalResolver;
import com.kfp.aams.config.WebConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * 회사그룹별 기준 작업일자 공통 서비스
 * (파워빌더 wue_lastopen 명세: SZX0AA.JUNYONG_YMD(2402) 또는 HYUN_YMD(기타))
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkDateService {

    private final WorkDateMapper workDateMapper;

    // PB w_winpage.uf_initdate('inputdate'). Never substitute the system date.
    public LocalDate getInputDate(String corpGr) {
        return corpGr == null || corpGr.isBlank() ? null : workDateMapper.selectInputDate(corpGr.trim());
    }

    public boolean canManage(String corpGr, LocalDate date) {
        if (date == null) return false;
        if (SecurityPrincipalResolver.isAdmin()) return true;
        LocalDate from = getInputDate(corpGr);
        return from != null && !date.isBefore(from);
    }

    public void requireInputDate(String corpGr, LocalDate date) {
        if (!canManage(corpGr, date)) throw new IllegalArgumentException("입력 기준일을 확인하세요. 작업일 7영업일 전부터 편집 가능합니다.");
    }

    public void requireInputDate(String corpGr, String date) {
        requireInputDate(corpGr, WebConfig.parseLocalDate(date));
    }

    public static void checkRowDate(String expected, String actual) {
        if (actual != null && !actual.isBlank()
                && !WebConfig.parseLocalDate(actual).equals(WebConfig.parseLocalDate(expected))) {
            throw new IllegalArgumentException("조회일자와 저장할 행의 기준일자가 다릅니다. 다시 조회해 주세요.");
        }
    }

    public <T> void requireRowDates(String corpGr, List<T> rows, java.util.function.Function<T, String> dateField) {
        if (rows == null || rows.isEmpty()) return;
        LocalDate earliest = null;
        for (T row : rows) {
            LocalDate date = row == null ? null : WebConfig.parseLocalDate(dateField.apply(row));
            if (date == null) throw new IllegalArgumentException("저장할 행의 기준일자가 누락되었습니다.");
            if (earliest == null || date.isBefore(earliest)) earliest = date;
        }
        requireInputDate(corpGr, earliest);
    }

    /**
     * 회사그룹별 기준 작업일자 조회 (YYYY-MM-DD)
     * 파워빌더 idt_workdate 표준: 모든 회사의 현재 작업일자(HYUN_YMD)를 조회한다.
     * 일반 화면들(w_ja031a, w_ja031d 등)의 기본 작업일자에 적용된다.
     */
    public String getWorkDate(String corpGr) {
        if (corpGr == null || corpGr.isBlank()) {
            return null;
        }
        return workDateMapper.selectWorkDate(corpGr.trim());
    }

    /**
     * 기준일자 조회 시 null/blank인 경우 오늘 날짜(YYYY-MM-DD)로 대체 반환
     */
    public String getWorkDateOrDefault(String corpGr) {
        String workDate = getWorkDate(corpGr);
        if (workDate == null || workDate.isBlank()) {
            return LocalDate.now().toString();
        }
        return workDate;
    }

    /**
     * PB wue_lastopen에서 corp_gr='2402'인 경우 JUNYONG_YMD, 그 외 회사는 HYUN_YMD를 사용하는 화면 전용 조회
     * (적용 화면: w_ja010f, w_ja010g, w_ja010h1, w_ja020n, w_ja020r)
     */
    public String getWorkDateFor2402Junyong(String corpGr) {
        if (corpGr == null || corpGr.isBlank()) {
            return null;
        }
        return workDateMapper.selectWorkDateFor2402Junyong(corpGr.trim());
    }

    /**
     * 국가코드별 휴무일 목록 조회 (SZX0HL.HOLI_YMD, YYYY-MM-DD)
     */
    public List<String> getHolidays(String nationCd) {
        String resolvedNation = (nationCd != null && !nationCd.isBlank()) ? nationCd.trim().toUpperCase() : "KR";
        return workDateMapper.selectHolidays(resolvedNation);
    }

    /**
     * PB 2402 JUNYONG_YMD 화면 전용 조회 (null/blank 시 오늘 날짜 대체)
     */
    public String getWorkDateFor2402JunyongOrDefault(String corpGr) {
        String workDate = getWorkDateFor2402Junyong(corpGr);
        if (workDate == null || workDate.isBlank()) {
            return LocalDate.now().toString();
        }
        return workDate;
    }

    /**
     * 회사그룹별 전영업일 조회 (YYYY-MM-DD)
     */
    public String getJunyongDate(String corpGr) {
        if (corpGr == null || corpGr.isBlank()) {
            return null;
        }
        return workDateMapper.selectJunyongDate(corpGr.trim());
    }

    /**
     * 전영업일 조회 시 null/blank인 경우 오늘 날짜(YYYY-MM-DD)로 대체 반환
     */
    public String getJunyongDateOrDefault(String corpGr) {
        String jDate = getJunyongDate(corpGr);
        if (jDate == null || jDate.isBlank()) {
            return LocalDate.now().toString();
        }
        return jDate;
    }

    /**
     * 회사그룹별 최종 기준가계산일 조회 (SZX0AA.GIJUNGA_YMD, PB f_gijunga_ymd 대응)
     */
    public String getGijungaDate(String corpGr) {
        if (corpGr == null || corpGr.isBlank()) {
            return null;
        }
        return workDateMapper.selectGijungaDate(corpGr.trim());
    }

    /**
     * 최종 기준가계산일 조회 시 null/blank인 경우 오늘 날짜(YYYY-MM-DD)로 대체 반환
     */
    public String getGijungaDateOrDefault(String corpGr) {
        String gDate = getGijungaDate(corpGr);
        if (gDate == null || gDate.isBlank()) {
            return LocalDate.now().toString();
        }
        return gDate;
    }
}
