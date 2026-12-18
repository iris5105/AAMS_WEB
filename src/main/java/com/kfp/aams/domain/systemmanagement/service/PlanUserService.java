package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.PlanUserItemDto;
import com.kfp.aams.domain.systemmanagement.dto.PlanUserWeekDto;
import com.kfp.aams.domain.systemmanagement.mapper.PlanUserMapper;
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
 * 개인일정(W_PLANUSER / 9541) 서비스
 */
@Service
@RequiredArgsConstructor
public class PlanUserService {

    private static final String DEFAULT_SYS_ID = "SY";
    private static final DateTimeFormatter COMPACT_YM = DateTimeFormatter.ofPattern("yyyyMM");

    private final PlanUserMapper mapper;

    @Transactional(readOnly = true)
    public List<PlanUserWeekDto> getMonthlyPlan(String ym, UserPrincipal principal) {
        String corpGr = requireCorpGr(principal);
        String userId = requireUserId(principal);
        String cleanYm = normalizeCompactYm(ym);

        List<PlanUserWeekDto> rows = mapper.selectMonthlyPlan(corpGr, DEFAULT_SYS_ID, cleanYm, userId);
        return rows != null ? rows : Collections.emptyList();
    }

    @Transactional
    public Map<String, Object> savePlanItem(PlanUserItemDto dto, UserPrincipal principal) {
        if (dto == null) {
            throw new IllegalArgumentException("저장할 일정 정보가 없습니다.");
        }
        String corpGr = requireCorpGr(principal);
        String userId = requireUserId(principal);

        String ymd = dto.getYmd() == null ? "" : dto.getYmd().replaceAll("[^0-9]", "");
        if (ymd.length() != 8) {
            throw new IllegalArgumentException("유효한 일자(YYYYMMDD)가 필요합니다.");
        }
        String desc = dto.getDescription() == null ? "" : dto.getDescription().trim();
        if (desc.isEmpty()) {
            throw new IllegalArgumentException("일정 내용을 입력하세요.");
        }
        String imp = normalizeImportance(dto.getImportance());

        PlanUserItemDto entity = PlanUserItemDto.builder()
                .corpGr(corpGr)
                .sysId(DEFAULT_SYS_ID)
                .userId(userId)
                .ymd(ymd)
                .description(desc)
                .importance(imp)
                .regId(userId)
                .updId(userId)
                .build();
        mapper.mergePlanItem(entity);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("ymd", ymd);
        res.put("message", "개인일정이 저장되었습니다.");
        return res;
    }

    @Transactional
    public Map<String, Object> deletePlanItem(String ymdRaw, UserPrincipal principal) {
        String corpGr = requireCorpGr(principal);
        String userId = requireUserId(principal);
        String ymd = ymdRaw == null ? "" : ymdRaw.replaceAll("[^0-9]", "");
        if (ymd.length() != 8) {
            throw new IllegalArgumentException("삭제할 일자가 필요합니다.");
        }

        int deleted = mapper.deletePlanItem(corpGr, DEFAULT_SYS_ID, userId, ymd);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("deletedCount", deleted);
        res.put("message", "개인일정이 삭제되었습니다.");
        return res;
    }

    private String requireUserId(UserPrincipal principal) {
        if (principal == null || principal.getUserId() == null || principal.getUserId().isBlank()) {
            throw new AccessDeniedException("인증된 사용자 정보가 필요합니다.");
        }
        return principal.getUserId().trim();
    }

    private String requireCorpGr(UserPrincipal principal) {
        if (principal == null || principal.getCorpGr() == null || principal.getCorpGr().isBlank()) {
            throw new AccessDeniedException("사용자의 회사그룹(corpGr) 정보가 필요합니다.");
        }
        return principal.getCorpGr().trim();
    }

    private String normalizeCompactYm(String raw) {
        String digits = raw == null ? "" : raw.replaceAll("[^0-9]", "");
        if (digits.length() >= 6) {
            return digits.substring(0, 6);
        }
        return YearMonth.now().format(COMPACT_YM);
    }

    private String normalizeImportance(String raw) {
        String t = raw == null ? "" : raw.trim();
        if ("3".equals(t) || "2".equals(t) || "1".equals(t)) {
            return t;
        }
        return "1";
    }
}
