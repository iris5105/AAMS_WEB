package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.Wlog01mLogTableDto;
import com.kfp.aams.domain.systemmanagement.mapper.Wlog01mLogTableMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * LOG 테이블 관리(W_WLOG01M_LOG_TABLE / 9315) 서비스
 */
@Service
@RequiredArgsConstructor
public class Wlog01mLogTableService {

    private final Wlog01mLogTableMapper mapper;

    public List<Wlog01mLogTableDto> getList() {
        return mapper.selectLogTableList();
    }

    public List<Wlog01mLogTableDto> getUserTables() {
        return mapper.selectUserTables();
    }

    @Transactional
    public Map<String, Object> saveAll(List<Wlog01mLogTableDto> rows) {
        List<Wlog01mLogTableDto> toDelete = new ArrayList<>();
        List<Wlog01mLogTableDto> toUpdate = new ArrayList<>();
        List<Wlog01mLogTableDto> toInsert = new ArrayList<>();

        if (rows != null) {
            for (Wlog01mLogTableDto row : rows) {
                if (row == null) continue;
                String status = resolveStatus(row);
                if ("D".equals(status)) {
                    toDelete.add(row);
                } else if ("C".equals(status)) {
                    toInsert.add(row);
                } else if ("U".equals(status)) {
                    toUpdate.add(row);
                }
            }
        }

        int deleted = 0;
        int updated = 0;
        int inserted = 0;

        for (Wlog01mLogTableDto row : toDelete) {
            String key = normalizeTableId(
                    (row.getOrigTableId() != null && !row.getOrigTableId().isBlank())
                            ? row.getOrigTableId()
                            : row.getTableId());
            if (!key.isEmpty()) {
                deleted += mapper.deleteLogTable(key);
            }
        }

        for (Wlog01mLogTableDto row : toUpdate) {
            normalizeRow(row);
            String origKey = normalizeTableId(
                    (row.getOrigTableId() != null && !row.getOrigTableId().isBlank())
                            ? row.getOrigTableId()
                            : row.getTableId());
            row.setOrigTableId(origKey);
            if (mapper.countByTableId(origKey) > 0) {
                updated += mapper.updateLogTable(row);
            } else {
                inserted += mapper.insertLogTable(row);
            }
        }

        for (Wlog01mLogTableDto row : toInsert) {
            normalizeRow(row);
            if (mapper.countByTableId(row.getTableId()) > 0) {
                row.setOrigTableId(row.getTableId());
                updated += mapper.updateLogTable(row);
            } else {
                inserted += mapper.insertLogTable(row);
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

    private void normalizeRow(Wlog01mLogTableDto row) {
        String tableId = normalizeTableId(row.getTableId());
        if (tableId.isEmpty()) {
            throw new IllegalArgumentException("Table Name은 필수 입력 항목입니다.");
        }
        row.setTableId(tableId);
        row.setXxTableId(row.getXxTableId() == null ? "" : row.getXxTableId().trim());
        row.setInsertYn(normalizeYn(row.getInsertYn()));
        row.setUpdateYn(normalizeYn(row.getUpdateYn()));
        row.setDeleteYn(normalizeYn(row.getDeleteYn()));
    }

    private String normalizeTableId(String raw) {
        return raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeYn(String raw) {
        return "Y".equalsIgnoreCase(raw == null ? "" : raw.trim()) ? "Y" : "N";
    }

    private String resolveStatus(Wlog01mLogTableDto row) {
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
