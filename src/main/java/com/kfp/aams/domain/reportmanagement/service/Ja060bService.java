package com.kfp.aams.domain.reportmanagement.service;

import com.kfp.aams.domain.reportmanagement.dto.Ja060bDto;
import com.kfp.aams.domain.reportmanagement.mapper.Ja060bMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * W_JA060B 운용보고서 생성 서비스
 */
@Service
@RequiredArgsConstructor
public class Ja060bService {

    private final Ja060bMapper mapper;

    @Transactional(readOnly = true)
    public String getMaxSicsFundYmd(String corpGr) {
        return mapper.selectMaxSicsFundYmd(corpGr);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> retrieveData(String corpGr, String ymParam, String mgCdParam) {
        String ymDigits = (ymParam == null ? "" : ymParam.replaceAll("[^0-9]", ""));
        if (ymDigits.length() < 6) {
            throw new IllegalArgumentException("보고서생성년월 형식이 올바르지 않습니다.");
        }
        YearMonth ym = YearMonth.of(Integer.parseInt(ymDigits.substring(0, 4)), Integer.parseInt(ymDigits.substring(4, 6)));
        LocalDate toDate = ym.atEndOfMonth();
        String toYmd = toDate.format(DateTimeFormatter.ISO_LOCAL_DATE);

        String lastYmd = mapper.selectMaxSicsFundYmd(corpGr);
        String bfYmd = mapper.selectPrevSicsFundYmd(corpGr, toYmd);
        String infoText;
        if (bfYmd == null || bfYmd.isBlank()) {
            String minFst = mapper.selectMinFstSeoljYmd(corpGr);
            if (lastYmd == null || lastYmd.isBlank()) lastYmd = minFst;
            infoText = formatKoreanYm(minFst, "최초설정") + "에서 부터 생성년월 구간 운용보고서 생성";
        } else {
            infoText = formatKoreanYm(bfYmd, "최종생성") + "에서 부터 생성년월 구간 운용보고서 생성";
        }

        boolean canCreate = true;
        if (lastYmd != null && !lastYmd.isBlank()) {
            LocalDate lastDate = LocalDate.parse(lastYmd);
            canCreate = !lastDate.isAfter(toDate);
        }

        String mgCd = (mgCdParam == null || mgCdParam.isBlank()) ? "%" : mgCdParam.trim();
        List<Ja060bDto> list = mapper.selectList(corpGr, toYmd, mgCd);

        Map<String, Object> result = new HashMap<>();
        result.put("toYmd", toYmd);
        result.put("infoText", infoText);
        result.put("canCreate", canCreate);
        result.put("list", list);
        return result;
    }

    @Transactional
    public List<Map<String, Object>> generateReports(String corpGr, String ymParam, String mode,
                                                     List<String> fundCds, String userNm) {
        String ymDigits = (ymParam == null ? "" : ymParam.replaceAll("[^0-9]", ""));
        if (ymDigits.length() < 6) {
            throw new IllegalArgumentException("보고서생성년월 형식이 올바르지 않습니다.");
        }
        YearMonth ym = YearMonth.of(Integer.parseInt(ymDigits.substring(0, 4)), Integer.parseInt(ymDigits.substring(4, 6)));
        LocalDate toDate = ym.atEndOfMonth();
        String last = mapper.selectMaxSicsFundYmd(corpGr);
        if (last == null || last.isBlank()) last = mapper.selectMinFstSeoljYmd(corpGr);
        if (last != null && !last.isBlank() && LocalDate.parse(last).isAfter(toDate)) {
            throw new IllegalArgumentException("최종 생성일 이전에는 생성할 수 없습니다.");
        }
        Date sqlToDate = Date.valueOf(toDate);

        String reGu = (mode == null || mode.isBlank()) ? "all" : mode.trim();
        if (!List.of("all", "force", "check").contains(reGu)) throw new IllegalArgumentException("생성 구분을 확인하세요.");
        String sbnm = (userNm == null || userNm.isBlank()) ? "SYSTEM" : userNm.trim();

        List<Map<String, Object>> results = new ArrayList<>();
        if (fundCds == null || fundCds.isEmpty()) return results;

        for (String fundCd : fundCds) {
            if (fundCd == null || fundCd.isBlank()) continue;
            Map<String, Object> spParams = new HashMap<>();
            spParams.put("corpGr", corpGr);
            spParams.put("fundCd", fundCd.trim());
            spParams.put("tymd", sqlToDate);
            spParams.put("reGu", reGu);
            spParams.put("sbnm", sbnm);
            spParams.put("msg", null);

            mapper.callSrJa060b(spParams);
            String msg = spParams.get("msg") != null ? String.valueOf(spParams.get("msg")) : "";

            Map<String, Object> item = new HashMap<>();
            item.put("fundCd", fundCd.trim());
            item.put("msg", msg);
            item.put("noUpdate", msg.contains("no update"));
            results.add(item);
        }
        return results;
    }

    private String formatKoreanYm(String ymdStr, String prefix) {
        if (ymdStr == null || ymdStr.length() < 7) return prefix;
        String clean = ymdStr.replace(".", "-");
        String[] parts = clean.split("-");
        if (parts.length < 2) return prefix;
        return prefix + " " + parts[0] + "년 " + parts[1] + "월";
    }
}
