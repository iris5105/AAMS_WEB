package com.kfp.aams.domain.internalcontrol.service;

import com.kfp.aams.domain.internalcontrol.dto.Ibs20aDto;
import com.kfp.aams.domain.internalcontrol.mapper.Ibs20aMapper;
import com.kfp.aams.security.UserPrincipal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 준법감시인 사전/단독 승인 내역(W_IBS20A / 00257) 서비스
 */
@Service
@RequiredArgsConstructor
public class Ibs20aService {

    private static final Set<String> VALID_GUS = Set.of("1", "2", "3", "4");
    private static final Set<String> DELETE_ALLOWED_USERS = Set.of("221", "256", "admin");

    private final Ibs20aMapper mapper;

    public boolean canDelete(UserPrincipal principal) {
        if (principal == null) {
            return false;
        }
        if ("Y".equalsIgnoreCase(trimToEmpty(principal.getAdminYn()))) {
            return true;
        }
        String uid = trimToEmpty(principal.getUserId()).toLowerCase(Locale.ROOT);
        return DELETE_ALLOWED_USERS.contains(uid);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getList(String corpGrParam, String yyyyParam, String guParam, UserPrincipal principal) {
        String corpGr = resolveCorpGr(corpGrParam, principal);
        String yyyy = normalizeYear(yyyyParam);
        String gu = normalizeGu(guParam);

        List<Ibs20aDto> list;
        Long maxSeq;
        if ("3".equals(gu)) {
            list = mapper.selectComp1maList(corpGr, yyyy);
            maxSeq = mapper.selectComp1maMaxSeq(corpGr, yyyy);
        } else {
            list = mapper.selectComp0maList(corpGr, yyyy, gu);
            maxSeq = mapper.selectComp0maMaxSeq(corpGr, yyyy, gu);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("corpGr", corpGr);
        result.put("yyyy", yyyy);
        result.put("gu", gu);
        result.put("maxSeq", maxSeq != null ? maxSeq : 0L);
        result.put("canDelete", canDelete(principal));
        result.put("list", list != null ? list : Collections.emptyList());
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> lookupComp1maBySeq(String corpGrParam, String yyyyParam, Long seq, UserPrincipal principal) {
        String corpGr = resolveCorpGr(corpGrParam, principal);
        String yyyy = normalizeYear(yyyyParam);

        Map<String, Object> res = new LinkedHashMap<>();
        if (seq == null) {
            res.put("found", false);
            return res;
        }

        Ibs20aDto sample = mapper.selectComp1maSampleBySeq(corpGr, yyyy, seq);
        if (sample == null) {
            res.put("found", false);
            return res;
        }

        Long maxNo = mapper.selectComp1maMaxNoBySeq(corpGr, yyyy, seq);
        res.put("found", true);
        res.put("nextNo", (maxNo != null ? maxNo : 0L) + 1L);
        res.put("fundNm", sample.getFundNm());
        res.put("adJa", sample.getAdJa());
        return res;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> lookupBySimNo(String corpGrParam, String gaSimNo, UserPrincipal principal) {
        String corpGr = resolveCorpGr(corpGrParam, principal);
        String cleanSimNo = trimToEmpty(gaSimNo);

        Map<String, Object> res = new LinkedHashMap<>();
        if (cleanSimNo.isEmpty()) {
            res.put("found", false);
            return res;
        }

        Ibs20aDto found = mapper.selectComp0maBySimNo(corpGr, cleanSimNo);
        if (found == null) {
            res.put("found", false);
            return res;
        }

        res.put("found", true);
        res.put("fundNm", found.getFundNm());
        res.put("adCd", found.getAdCd());
        res.put("adMedia", found.getAdMedia());
        res.put("adGb", found.getAdGb());
        res.put("local", found.getLocal());
        res.put("format", found.getFormat());
        res.put("toYmd", found.getToYmd());
        return res;
    }

    @Transactional
    public Map<String, Object> save(String corpGrParam, String guParam, List<Ibs20aDto> rows, UserPrincipal principal) {
        String corpGr = resolveCorpGr(corpGrParam, principal);
        String gu = normalizeGu(guParam);
        String actorId = principal != null ? trimToEmpty(principal.getUserId()) : "";

        if (rows == null || rows.isEmpty()) {
            throw new IllegalArgumentException("저장할 변경 내역이 없습니다.");
        }

        int inserted = 0;
        int updated = 0;
        int deleted = 0;

        for (Ibs20aDto row : rows) {
            if (row == null) continue;
            String status = resolveRowStatus(row);
            if (status.isEmpty()) continue;

            if ("D".equals(status) && !canDelete(principal)) {
                throw new AccessDeniedException("삭제 권한이 없습니다. (관리자 또는 지정 담당자만 삭제 가능)");
            }

            row.setCorpGr(corpGr);
            row.setGu(gu);
            row.setYmd(normalizeCompactYmd(row.getYmd()));
            row.setOrigYmd(normalizeCompactYmd(
                    row.getOrigYmd() != null && !row.getOrigYmd().isBlank() ? row.getOrigYmd() : row.getYmd()));
            row.setOrigSeq(row.getOrigSeq() != null ? row.getOrigSeq() : row.getSeq());
            row.setOrigNo(row.getOrigNo() != null ? row.getOrigNo() : row.getNo());
            row.setFrYmd(normalizeOptionalCompactYmd(row.getFrYmd()));
            row.setToYmd(normalizeOptionalCompactYmd(row.getToYmd()));
            if (trimToEmpty(row.getUseId()).isEmpty() && !actorId.isEmpty()) {
                row.setUseId(actorId);
            }
            if ("Y".equalsIgnoreCase(trimToEmpty(row.getNaKofiaYn()))) {
                row.setNaKofiaYn("Y");
            } else {
                row.setNaKofiaYn("N");
            }

            if ("D".equals(status)) {
                if (row.getOrigYmd() == null || row.getOrigSeq() == null) {
                    continue;
                }
                if ("3".equals(gu)) {
                    deleted += mapper.deleteComp1ma(row);
                } else {
                    deleted += mapper.deleteComp0ma(row);
                }
            } else if ("C".equals(status)) {
                validateKeyFields(row, gu);
                if ("3".equals(gu)) {
                    if (row.getNo() == null) row.setNo(1L);
                    inserted += mapper.insertComp1ma(row);
                } else {
                    inserted += mapper.insertComp0ma(row);
                }
            } else if ("U".equals(status)) {
                validateKeyFields(row, gu);
                if ("3".equals(gu)) {
                    if (row.getNo() == null) row.setNo(1L);
                    updated += mapper.updateComp1ma(row);
                } else {
                    updated += mapper.updateComp0ma(row);
                }
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("inserted", inserted);
        result.put("updated", updated);
        result.put("deleted", deleted);
        result.put("message", String.format("저장되었습니다. (신규 %d, 수정 %d, 삭제 %d)", inserted, updated, deleted));
        return result;
    }

    private void validateKeyFields(Ibs20aDto row, String gu) {
        if (row.getYmd() == null || row.getYmd().length() != 8) {
            throw new IllegalArgumentException("등록일(YYYYMMDD)을 정확히 입력하세요.");
        }
        if (row.getSeq() == null) {
            throw new IllegalArgumentException("순번(SEQ)을 입력하세요.");
        }
        if ("3".equals(gu) && row.getNo() == null) {
            row.setNo(1L);
        }
    }

    private String resolveRowStatus(Ibs20aDto row) {
        if (Boolean.TRUE.equals(row.getIsDeleted())) return "D";
        if (Boolean.TRUE.equals(row.getIsNew())) return "C";
        if (Boolean.TRUE.equals(row.getIsUpdated())) return "U";
        String st = trimToEmpty(row.getRowStatus()).toUpperCase(Locale.ROOT);
        if ("C".equals(st) || "U".equals(st) || "D".equals(st)) {
            return st;
        }
        return "";
    }

    private String resolveCorpGr(String corpGrParam, UserPrincipal principal) {
        String requested = trimToEmpty(corpGrParam);
        if (!requested.isEmpty()) {
            return requested;
        }
        String principalCorpGr = principal != null ? trimToEmpty(principal.getCorpGr()) : "";
        if (principalCorpGr.isEmpty()) {
            throw new AccessDeniedException("회사그룹 정보가 없어 조회할 수 없습니다.");
        }
        return principalCorpGr;
    }

    private String normalizeYear(String raw) {
        String digits = raw == null ? "" : raw.replaceAll("[^0-9]", "");
        if (digits.length() >= 4) {
            return digits.substring(0, 4);
        }
        return String.valueOf(LocalDate.now().getYear());
    }

    private String normalizeGu(String raw) {
        String gu = trimToEmpty(raw);
        return VALID_GUS.contains(gu) ? gu : "1";
    }

    private String normalizeCompactYmd(String raw) {
        if (raw == null) return null;
        String digits = raw.replaceAll("[^0-9]", "");
        return digits.length() >= 8 ? digits.substring(0, 8) : null;
    }

    private String normalizeOptionalCompactYmd(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String digits = raw.replaceAll("[^0-9]", "");
        return digits.length() >= 8 ? digits.substring(0, 8) : null;
    }

    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
