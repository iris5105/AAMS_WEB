package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.Plan4uItemDto;
import com.kfp.aams.domain.systemmanagement.dto.Plan4uWeekDto;
import com.kfp.aams.domain.systemmanagement.mapper.Plan4uMapper;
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
 * 회사일정(W_PLAN4U / 9551) 서비스
 * - PB w_plan4u: user_id = 'all', 등록/수정/삭제는 관리자(adminYn='Y')만 허용
 */
@Service
@RequiredArgsConstructor
public class Plan4uService {

    private static final String DEFAULT_SYS_ID = "SY";
    private static final String COMPANY_PLAN_USER_ID = "all";
    private static final DateTimeFormatter COMPACT_YM = DateTimeFormatter.ofPattern("yyyyMM");

    private final Plan4uMapper mapper;

    public boolean isAdmin(UserPrincipal principal) {
        return principal != null && "Y".equalsIgnoreCase(trimToEmpty(principal.getAdminYn()));
    }

    @Transactional(readOnly = true)
    public List<Plan4uWeekDto> getMonthlyPlan(String ym, UserPrincipal principal) {
        String corpGr = requireCorpGr(principal);
        String cleanYm = normalizeCompactYm(ym);

        List<Plan4uWeekDto> rows = mapper.selectMonthlyPlan(corpGr, DEFAULT_SYS_ID, cleanYm, COMPANY_PLAN_USER_ID);
        return rows != null ? rows : Collections.emptyList();
    }

    @Transactional
    public Map<String, Object> savePlanItem(Plan4uItemDto dto, UserPrincipal principal) {
        assertAdmin(principal);
        if (dto == null) {
            throw new IllegalArgumentException("저장할 회사일정 정보가 없습니다.");
        }
        String corpGr = requireCorpGr(principal);
        String actorId = requireUserId(principal);

        String ymd = dto.getYmd() == null ? "" : dto.getYmd().replaceAll("[^0-9]", "");
        if (ymd.length() != 8) {
            throw new IllegalArgumentException("유효한 일자(YYYYMMDD)가 필요합니다.");
        }
        String desc = trimToEmpty(dto.getDescription());
        if (desc.isEmpty()) {
            throw new IllegalArgumentException("회사일정 내용을 입력하세요.");
        }
        String imp = normalizeImportance(dto.getImportance());

        Plan4uItemDto entity = Plan4uItemDto.builder()
                .corpGr(corpGr)
                .sysId(DEFAULT_SYS_ID)
                .userId(COMPANY_PLAN_USER_ID)
                .ymd(ymd)
                .description(desc)
                .importance(imp)
                .regId(actorId)
                .updId(actorId)
                .build();
        mapper.mergePlanItem(entity);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("ymd", ymd);
        res.put("message", "회사일정이 저장되었습니다.");
        return res;
    }

    @Transactional
    public Map<String, Object> deletePlanItem(String ymdRaw, UserPrincipal principal) {
        assertAdmin(principal);
        String corpGr = requireCorpGr(principal);
        String ymd = ymdRaw == null ? "" : ymdRaw.replaceAll("[^0-9]", "");
        if (ymd.length() != 8) {
            throw new IllegalArgumentException("삭제할 일자가 필요합니다.");
        }

        int deleted = mapper.deletePlanItem(corpGr, DEFAULT_SYS_ID, COMPANY_PLAN_USER_ID, ymd);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("deletedCount", deleted);
        res.put("message", "회사일정이 삭제되었습니다.");
        return res;
    }

    private void assertAdmin(UserPrincipal principal) {
        if (!isAdmin(principal)) {
            throw new AccessDeniedException("회사일정은 관리자만 등록/수정/삭제할 수 있습니다.");
        }
    }

    private String requireUserId(UserPrincipal principal) {
        if (principal == null || trimToEmpty(principal.getUserId()).isEmpty()) {
            throw new AccessDeniedException("인증된 사용자 정보가 필요합니다.");
        }
        return principal.getUserId().trim();
    }

    private String requireCorpGr(UserPrincipal principal) {
        if (principal == null || trimToEmpty(principal.getCorpGr()).isEmpty()) {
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
        String t = trimToEmpty(raw);
        if ("3".equals(t) || "2".equals(t) || "1".equals(t)) {
            return t;
        }
        return "1";
    }

    private String trimToEmpty(String v) {
        return v == null ? "" : v.trim();
    }
}
