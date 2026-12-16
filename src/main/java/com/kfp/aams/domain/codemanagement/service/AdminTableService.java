package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.domain.codemanagement.dto.AdminTableColumnDto;
import com.kfp.aams.domain.codemanagement.dto.AdminTableDto;
import com.kfp.aams.domain.codemanagement.mapper.AdminTableMapper;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminTableService {
    private static final Pattern IDENTIFIER_PATTERN = Pattern.compile("^[A-Z0-9_$#]+$");

    private final AdminTableMapper mapper;
    private final JdbcTemplate jdbcTemplate;

    public String getCurrentUser() {
        String user = mapper.selectCurrentUser();
        return user != null ? user.trim().toUpperCase(Locale.ROOT) : "";
    }

    public List<AdminTableDto> getTableList(String tableName, String columnName, String columnComments) {
        String tbl = (tableName == null || tableName.isBlank()) ? "%" : tableName.trim().toUpperCase(Locale.ROOT);
        if (!tbl.contains("%")) {
            tbl = "%" + tbl + "%";
        }
        String col = (columnName == null || columnName.isBlank()) ? null : columnName.trim().toUpperCase(Locale.ROOT);
        String cmt = (columnComments == null || columnComments.isBlank()) ? null : columnComments.trim();
        return mapper.selectTableList(tbl, col, cmt);
    }

    public List<AdminTableColumnDto> getColumnList(String tableName) {
        if (tableName == null || tableName.isBlank()) return List.of();
        return mapper.selectColumnList(tableName.trim().toUpperCase(Locale.ROOT));
    }

    public List<String> getPkColumns(String tableName) {
        if (tableName == null || tableName.isBlank()) return List.of();
        return mapper.selectPkColumns(tableName.trim().toUpperCase(Locale.ROOT));
    }

    public String getSampleColumnComment(String columnName) {
        if (columnName == null || columnName.isBlank()) return "";
        String found = mapper.selectSampleColumnComment(columnName.trim().toUpperCase(Locale.ROOT));
        return found != null ? found : "";
    }

    @Transactional
    public int saveAll(String owner, List<AdminTableDto> tables, List<AdminTableColumnDto> columns) {
        String resolvedOwner = resolveOwner(owner);
        int count = 0;
        if (tables != null) {
            for (AdminTableDto row : tables) {
                if (row == null || row.getTableName() == null || row.getTableName().isBlank()) continue;
                saveTableComment(resolvedOwner, row.getTableName(), row.getComments());
                count++;
            }
        }
        if (columns != null) {
            for (AdminTableColumnDto col : columns) {
                if (col == null || col.getTableName() == null || col.getTableName().isBlank()
                    || col.getColumnName() == null || col.getColumnName().isBlank()) continue;
                saveColumnComment(resolvedOwner, col.getTableName(), col.getColumnName(), col.getComments());
                count++;
            }
        }
        return count;
    }

    @Transactional
    public void saveTableComment(String owner, String tableName, String comments) {
        String safeOwner = resolveOwner(owner);
        String safeTable = validateIdentifier(tableName, "테이블명");
        if (mapper.countUserTable(safeTable) == 0) {
            throw new IllegalArgumentException("존재하지 않는 테이블입니다: " + safeTable);
        }
        String safeComment = escapeComment(comments);
        String ddl = "COMMENT ON TABLE " + safeOwner + "." + safeTable + " IS '" + safeComment + "'";
        jdbcTemplate.execute(ddl);
    }

    @Transactional
    public void saveColumnComment(String owner, String tableName, String columnName, String comments) {
        String safeOwner = resolveOwner(owner);
        String safeTable = validateIdentifier(tableName, "테이블명");
        String safeColumn = validateIdentifier(columnName, "컬럼명");
        if (mapper.countUserColumn(safeTable, safeColumn) == 0) {
            throw new IllegalArgumentException("존재하지 않는 컬럼입니다: " + safeTable + "." + safeColumn);
        }
        String safeComment = escapeComment(comments);
        String ddl = "COMMENT ON COLUMN " + safeOwner + "." + safeTable + "." + safeColumn + " IS '" + safeComment + "'";
        jdbcTemplate.execute(ddl);
    }

    private String resolveOwner(String owner) {
        if (owner == null || owner.isBlank()) {
            return validateIdentifier(getCurrentUser(), "Owner");
        }
        return validateIdentifier(owner, "Owner");
    }

    private String validateIdentifier(String value, String label) {
        String normalized = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
        if (normalized.isEmpty() || !IDENTIFIER_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("유효하지 않은 " + label + "입니다: " + value);
        }
        return normalized;
    }

    private String escapeComment(String comments) {
        if (comments == null) return "";
        return comments.replace("'", "''");
    }
}
