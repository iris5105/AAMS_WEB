package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.domain.codemanagement.dto.WdddwctlManageDto;
import com.kfp.aams.domain.codemanagement.mapper.WdddwctlManageMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WdddwctlManageService {
    private final WdddwctlManageMapper mapper;
    private final Wdcs01mService wdcs01mService;

    public List<WdddwctlManageDto> getList() {
        List<WdddwctlManageDto> list = mapper.selectList();
        for (WdddwctlManageDto row : list) {
            row.setOrigDddwId(row.getDddwId());
            row.setOrigSeq(row.getSeq());
        }
        return list;
    }

    @Transactional
    public int save(List<WdddwctlManageDto> rows) {
        if (rows == null || rows.isEmpty()) return 0;
        int count = 0;
        for (WdddwctlManageDto row : rows) {
            if (row == null) continue;
            boolean isDeleted = Boolean.TRUE.equals(row.getIsDeleted()) || "D".equalsIgnoreCase(row.getRowStatus());
            boolean isNew = Boolean.TRUE.equals(row.getIsNew()) || "C".equalsIgnoreCase(row.getRowStatus());
            boolean isUpdated = Boolean.TRUE.equals(row.getIsUpdated()) || "U".equalsIgnoreCase(row.getRowStatus());

            String dddwId = row.getDddwId() != null ? row.getDddwId().trim() : "";
            Integer seq = row.getSeq();

            if (isDeleted) {
                String delId = (row.getOrigDddwId() != null && !row.getOrigDddwId().isBlank()) ? row.getOrigDddwId().trim() : dddwId;
                Integer delSeq = row.getOrigSeq() != null ? row.getOrigSeq() : seq;
                if (!delId.isEmpty() && delSeq != null) {
                    count += mapper.deleteWdddwctl(delId, delSeq);
                }
            } else if (isNew) {
                if (dddwId.isEmpty() || seq == null) {
                    throw new IllegalArgumentException("컬럼ID와 순번을 입력하세요.");
                }
                row.setDddwId(dddwId);
                count += mapper.insertWdddwctl(row);
            } else if (isUpdated) {
                if (dddwId.isEmpty() || seq == null) {
                    throw new IllegalArgumentException("컬럼ID와 순번을 입력하세요.");
                }
                row.setDddwId(dddwId);
                if (row.getOrigDddwId() == null || row.getOrigDddwId().isBlank()) {
                    row.setOrigDddwId(dddwId);
                }
                if (row.getOrigSeq() == null) {
                    row.setOrigSeq(seq);
                }
                count += mapper.updateWdddwctl(row);
            }
        }
        return count;
    }

    public String buildDddwSql(String sqlColumns, String sqlTables, String sqlWhere) {
        String cols = sqlColumns != null ? sqlColumns.trim() : "";
        String tables = sqlTables != null ? sqlTables.trim() : "";
        String where = sqlWhere != null ? sqlWhere.trim() : "";
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT ").append(cols)
           .append("\nFROM ").append(tables);
        if (!where.isEmpty()) {
            sql.append("\nWHERE ").append(where);
        }
        return sql.toString();
    }

    public String validateDddwSql(String sqlColumns, String sqlTables, String sqlWhere) {
        if (sqlColumns == null || sqlColumns.isBlank() || sqlTables == null || sqlTables.isBlank()) {
            return "Select Columns와 Tables를 입력하세요.";
        }
        return wdcs01mService.validateSelectSql(buildDddwSql(sqlColumns, sqlTables, sqlWhere));
    }
}
