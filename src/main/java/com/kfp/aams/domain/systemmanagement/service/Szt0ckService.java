package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.Szt0ckDto;
import com.kfp.aams.domain.systemmanagement.mapper.Szt0ckMapper;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * SZT0CK 점검관리(W_SZT0CK / 9398) 서비스
 */
@Service
@RequiredArgsConstructor
public class Szt0ckService {

    private final Szt0ckMapper mapper;

    public List<Szt0ckDto> getList(String ymd, String checkGb) {
        String cleanYmd = normalizeDigits(ymd);
        if (cleanYmd.length() != 8) {
            return Collections.emptyList();
        }
        String cleanGb = (checkGb == null || checkGb.isBlank()) ? "%" : checkGb.trim();
        return mapper.selectSzt0ckList(cleanYmd, cleanGb);
    }

    @Transactional
    public Map<String, Object> saveAll(List<Szt0ckDto> rows) {
        int updated = 0;
        int deleted = 0;

        if (rows != null) {
            for (Szt0ckDto row : rows) {
                if (row == null) continue;
                String status = resolveStatus(row);
                String cleanYmd = normalizeDigits(row.getYmd());
                if (cleanYmd.length() != 8) {
                    continue;
                }
                row.setYmd(cleanYmd);

                if ("D".equals(status)) {
                    deleted += mapper.deleteSzt0ck(row);
                } else if ("U".equals(status)) {
                    String checkYn = "Y".equalsIgnoreCase(row.getCheckYn()) ? "Y" : "N";
                    row.setCheckYn(checkYn);
                    String sayu = row.getCheckSayu() == null ? "" : row.getCheckSayu().trim();
                    if ("Y".equals(checkYn) && (sayu.isEmpty() || "미등록".equals(sayu))) {
                        throw new IllegalArgumentException("점검 체크 시 사유를 입력해야 합니다. (펀드번호: " + row.getFundCd() + ")");
                    }
                    row.setCheckSayu(sayu);
                    String cleanCheckYmd = normalizeDigits(row.getCheckYmd());
                    row.setCheckYmd(cleanCheckYmd.length() == 8 ? cleanCheckYmd : null);
                    String pgmid = row.getCheckPgmid() == null ? null : row.getCheckPgmid().trim();
                    row.setCheckPgmid((pgmid == null || pgmid.isEmpty()) ? null : pgmid);
                    updated += mapper.updateSzt0ck(row);
                }
            }
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("updatedCount", updated);
        res.put("deletedCount", deleted);
        res.put("savedCount", updated + deleted);
        res.put("message", "저장되었습니다.");
        return res;
    }

    private String normalizeDigits(String raw) {
        return raw == null ? "" : raw.replaceAll("[^0-9]", "");
    }

    private String resolveStatus(Szt0ckDto row) {
        if (Boolean.TRUE.equals(row.getIsDeleted()) || "D".equalsIgnoreCase(row.getRowStatus())) {
            return "D";
        }
        if (Boolean.TRUE.equals(row.getIsUpdated()) || "U".equalsIgnoreCase(row.getRowStatus())) {
            return "U";
        }
        return "";
    }
}
