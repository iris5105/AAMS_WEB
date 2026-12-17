package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.FwNoticeConfigDto;
import com.kfp.aams.domain.systemmanagement.mapper.FwNoticeConfigMapper;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 공지사항관리(FW_W_NOTICE_CONFIG / 9500) 서비스
 */
@Service
@RequiredArgsConstructor
public class FwNoticeConfigService {

    private static final String DEFAULT_SYS_ID = "SY";

    private final FwNoticeConfigMapper mapper;

    public List<FwNoticeConfigDto> getList() {
        return mapper.selectBoardList(DEFAULT_SYS_ID);
    }

    @Transactional
    public Map<String, Object> saveAll(List<FwNoticeConfigDto> rows, String userId) {
        String safeUserId = (userId == null || userId.isBlank()) ? "SYSTEM" : userId.trim();
        int inserted = 0;
        int updated = 0;
        int deleted = 0;

        long nextSeq = resolveNextBoardSeq();

        if (rows != null) {
            for (FwNoticeConfigDto row : rows) {
                if (row == null) continue;
                String status = resolveStatus(row);
                String sysId = (row.getSysId() == null || row.getSysId().isBlank()) ? DEFAULT_SYS_ID : row.getSysId().trim();
                row.setSysId(sysId);

                if ("D".equals(status)) {
                    if (row.getBoardNo() != null && !row.getBoardNo().isBlank()) {
                        deleted += mapper.deleteBoard(sysId, row.getBoardNo().trim());
                    }
                } else if ("C".equals(status)) {
                    validateBoardNm(row);
                    row.setBoardNo(String.format("%07d", nextSeq++));
                    row.setBoardNm(row.getBoardNm().trim());
                    row.setBoardType(normalizeBoardType(row.getBoardType()));
                    row.setMakeLogYn(normalizeMakeLogYn(row.getMakeLogYn()));
                    row.setBoardDesc(row.getBoardDesc() == null ? "" : row.getBoardDesc().trim());
                    row.setRegId(safeUserId);
                    inserted += mapper.insertBoard(row);
                } else if ("U".equals(status)) {
                    validateBoardNm(row);
                    if (row.getBoardNo() == null || row.getBoardNo().isBlank()) {
                        continue;
                    }
                    row.setBoardNo(row.getBoardNo().trim());
                    row.setBoardNm(row.getBoardNm().trim());
                    row.setBoardType(normalizeBoardType(row.getBoardType()));
                    row.setMakeLogYn(normalizeMakeLogYn(row.getMakeLogYn()));
                    row.setBoardDesc(row.getBoardDesc() == null ? "" : row.getBoardDesc().trim());
                    row.setUpdId(safeUserId);
                    updated += mapper.updateBoard(row);
                }
            }
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("insertedCount", inserted);
        res.put("updatedCount", updated);
        res.put("deletedCount", deleted);
        res.put("savedCount", inserted + updated + deleted);
        res.put("message", "저장되었습니다.");
        return res;
    }

    @Transactional
    public Map<String, Object> deleteOne(String sysId, String boardNo) {
        if (boardNo == null || boardNo.isBlank()) {
            throw new IllegalArgumentException("삭제할 보드 NO가 필요합니다.");
        }
        String cleanSysId = (sysId == null || sysId.isBlank()) ? DEFAULT_SYS_ID : sysId.trim();
        int deleted = mapper.deleteBoard(cleanSysId, boardNo.trim());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("deletedCount", deleted);
        res.put("message", "삭제되었습니다.");
        return res;
    }

    private long resolveNextBoardSeq() {
        String maxNo = mapper.selectMaxBoardNo(DEFAULT_SYS_ID);
        if (maxNo == null || maxNo.isBlank()) {
            return 1L;
        }
        try {
            return Long.parseLong(maxNo.trim()) + 1L;
        } catch (NumberFormatException e) {
            return 1L;
        }
    }

    private void validateBoardNm(FwNoticeConfigDto row) {
        if (row.getBoardNm() == null || row.getBoardNm().trim().isEmpty()) {
            throw new IllegalArgumentException("보드 명칭을 입력하세요.");
        }
    }

    private String normalizeBoardType(String raw) {
        if (raw == null) return "";
        String t = raw.trim().toLowerCase();
        if ("notice".equals(t) || "qna".equals(t)) {
            return t;
        }
        return t;
    }

    private String normalizeMakeLogYn(String raw) {
        if (raw == null || raw.isBlank()) return "N";
        return "Y".equalsIgnoreCase(raw.trim()) ? "Y" : "N";
    }

    private String resolveStatus(FwNoticeConfigDto row) {
        if (Boolean.TRUE.equals(row.getIsDeleted()) || "D".equalsIgnoreCase(row.getRowStatus())) {
            return "D";
        }
        if (Boolean.TRUE.equals(row.getIsNew()) || "C".equalsIgnoreCase(row.getRowStatus())) {
            return "C";
        }
        if (Boolean.TRUE.equals(row.getIsUpdated()) || "U".equalsIgnoreCase(row.getRowStatus())) {
            return "U";
        }
        return "";
    }
}
