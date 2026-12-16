package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.domain.codemanagement.dto.SqlrunDto;
import com.kfp.aams.domain.codemanagement.mapper.SqlrunMapper;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SqlrunService {
    private static final int MAX_RESULT_ROWS = 2000;

    private final SqlrunMapper mapper;
    private final JdbcTemplate jdbcTemplate;

    public List<SqlrunDto> getList() {
        return mapper.selectList();
    }

    public String generateSqlKey() {
        return mapper.selectNewSqlKey();
    }

    public String getPkColumns(String tableName) {
        if (tableName == null || tableName.isBlank()) {
            return "";
        }
        String cols = mapper.selectPkColumns(tableName.trim());
        return cols != null ? cols : "";
    }

    @Transactional
    public int save(List<SqlrunDto> rows) {
        if (rows == null || rows.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (SqlrunDto row : rows) {
            if (row == null) continue;
            boolean isDeleted = Boolean.TRUE.equals(row.getIsDeleted()) || "D".equalsIgnoreCase(row.getRowStatus());
            boolean isNew = Boolean.TRUE.equals(row.getIsNew()) || "C".equalsIgnoreCase(row.getRowStatus());
            boolean isUpdated = Boolean.TRUE.equals(row.getIsUpdated()) || "U".equalsIgnoreCase(row.getRowStatus());

            String sqlKey = row.getSqlKey() != null ? row.getSqlKey().trim() : "";

            if (isDeleted) {
                if (!sqlKey.isEmpty()) {
                    count += mapper.deleteSqlrun(sqlKey);
                }
            } else if (isNew) {
                if (sqlKey.isEmpty()) {
                    sqlKey = mapper.selectNewSqlKey();
                }
                row.setSqlKey(sqlKey);
                count += mapper.insertSqlrun(row);
            } else if (isUpdated) {
                if (sqlKey.isEmpty()) {
                    throw new IllegalArgumentException("SQL_KEY가 없습니다.");
                }
                row.setSqlKey(sqlKey);
                count += mapper.updateSqlrun(row);
            }
        }
        return count;
    }

    @Transactional
    public Map<String, Object> executeSql(String rawSql, String titleTable, String currentDdlSyntax,
                                          String corpGr, String workDate) {
        Map<String, Object> res = new LinkedHashMap<>();
        if (rawSql == null || rawSql.isBlank()) {
            res.put("success", false);
            res.put("errorMessage", "실행할 SQL문을 입력하세요.");
            res.put("executedSql", "");
            return res;
        }

        String ymdDot = normalizeYmdDot(workDate);
        String ymdCompact = ymdDot.replace(".", "");
        String sql = rawSql.trim();
        if (corpGr != null && !corpGr.isBlank()) {
            sql = sql.replace(":corp_gr", corpGr.trim());
        }
        if (!ymdDot.isEmpty()) {
            sql = sql.replace(":workdate", ymdDot);
        }
        if (!ymdCompact.isEmpty()) {
            sql = sql.replace(":yyyymmdd", ymdCompact);
        }

        String lowerTrimmed = sql.trim().toLowerCase(Locale.ROOT);
        String prefix6 = lowerTrimmed.length() >= 6 ? lowerTrimmed.substring(0, 6) : lowerTrimmed;
        boolean isSelect = prefix6.equals("select") || lowerTrimmed.startsWith("with ") || lowerTrimmed.startsWith("with\n") || lowerTrimmed.startsWith("with\t");
        boolean isDml = prefix6.equals("insert") || prefix6.equals("update") || prefix6.equals("delete");
        boolean isDeclare = prefix6.equals("declar") || lowerTrimmed.startsWith("begin");

        if (!isSelect && !isDml && !isDeclare) {
            res.put("success", false);
            res.put("errorMessage", "지원하지 않는 SQL 명령입니다. (SELECT, INSERT, UPDATE, DELETE, DECLARE만 실행 가능)");
            res.put("executedSql", sql);
            return res;
        }

        String execSql = (isSelect || isDml) ? stripTrailingSemicolon(sql) : sql;

        try {
            if (isSelect) {
                Map<String, String> commentMap = loadColumnComments(titleTable);
                Map<String, Object> queryResult = jdbcTemplate.execute((Connection con) -> {
                    try (Statement stmt = con.createStatement()) {
                        stmt.setQueryTimeout(30);
                        stmt.setMaxRows(MAX_RESULT_ROWS + 1);
                        try (ResultSet rs = stmt.executeQuery(execSql)) {
                            ResultSetMetaData meta = rs.getMetaData();
                            int colCount = meta.getColumnCount();
                            List<Map<String, Object>> columns = new ArrayList<>();
                            List<String> fieldKeys = new ArrayList<>();
                            Map<String, Integer> usedFieldCounts = new HashMap<>();

                            for (int i = 1; i <= colCount; i++) {
                                String colLabel = meta.getColumnLabel(i);
                                String upperCol = colLabel != null ? colLabel.toUpperCase(Locale.ROOT) : "COL_" + i;
                                int dupCount = usedFieldCounts.getOrDefault(upperCol, 0);
                                usedFieldCounts.put(upperCol, dupCount + 1);
                                String fieldKey = dupCount == 0 ? upperCol : upperCol + "_" + (dupCount + 1);
                                fieldKeys.add(fieldKey);

                                String title = commentMap.getOrDefault(upperCol, colLabel);
                                int sqlType = meta.getColumnType(i);
                                boolean isNumeric = isNumericType(sqlType);

                                Map<String, Object> colDef = new LinkedHashMap<>();
                                colDef.put("field", fieldKey);
                                colDef.put("title", title != null && !title.isBlank() ? title : fieldKey);
                                colDef.put("hozAlign", isNumeric ? "right" : "left");
                                colDef.put("numeric", isNumeric);
                                columns.add(colDef);
                            }

                            List<Map<String, Object>> rows = new ArrayList<>();
                            boolean truncated = false;
                            while (rs.next()) {
                                if (rows.size() >= MAX_RESULT_ROWS) {
                                    truncated = true;
                                    break;
                                }
                                Map<String, Object> rowMap = new LinkedHashMap<>();
                                for (int i = 1; i <= colCount; i++) {
                                    Object val = readColumnValue(rs, i);
                                    rowMap.put(fieldKeys.get(i - 1), val);
                                }
                                rows.add(rowMap);
                            }

                            Map<String, Object> data = new LinkedHashMap<>();
                            data.put("columns", columns);
                            data.put("rows", rows);
                            data.put("rowCount", rows.size());
                            data.put("truncated", truncated);
                            return data;
                        }
                    }
                });

                String detectedSyntax = currentDdlSyntax;
                if (lowerTrimmed.contains("@kfsdb") && sql.contains("AS rc")) {
                    detectedSyntax = "DBLINK";
                } else if (detectedSyntax == null || detectedSyntax.isBlank()) {
                    detectedSyntax = "SELECT";
                }

                res.put("success", true);
                res.put("mode", "SELECT");
                res.put("detectedSyntax", detectedSyntax);
                res.put("executedSql", execSql);
                if (queryResult != null) {
                    res.putAll(queryResult);
                }
                return res;
            } else if (isDml) {
                Integer affected = jdbcTemplate.execute((Connection con) -> {
                    try (Statement stmt = con.createStatement()) {
                        stmt.setQueryTimeout(30);
                        return stmt.executeUpdate(execSql);
                    }
                });
                String detectedSyntax = (currentDdlSyntax == null || currentDdlSyntax.isBlank())
                        ? prefix6.toUpperCase(Locale.ROOT)
                        : currentDdlSyntax;
                res.put("success", true);
                res.put("mode", "DML");
                res.put("affectedRows", affected != null ? affected : 0);
                res.put("detectedSyntax", detectedSyntax);
                res.put("executedSql", execSql);
                res.put("message", "SQL문 실행을 완료했습니다. (실행건수: " + (affected != null ? affected : 0) + "건)");
                return res;
            } else {
                jdbcTemplate.execute((Connection con) -> {
                    try (Statement stmt = con.createStatement()) {
                        stmt.setQueryTimeout(60);
                        stmt.execute(execSql);
                        return null;
                    }
                });
                String detectedSyntax = (currentDdlSyntax == null || currentDdlSyntax.isBlank())
                        ? "DECLARE"
                        : currentDdlSyntax;
                res.put("success", true);
                res.put("mode", "DECLARE");
                res.put("detectedSyntax", detectedSyntax);
                res.put("executedSql", execSql);
                res.put("message", "PL/SQL 블록 실행을 완료했습니다.");
                return res;
            }
        } catch (Exception ex) {
            res.put("success", false);
            res.put("errorMessage", unwrapRootCauseMessage(ex));
            res.put("executedSql", execSql);
            return res;
        }
    }

    private Map<String, String> loadColumnComments(String titleTable) {
        Map<String, String> map = new HashMap<>();
        if (titleTable == null || titleTable.isBlank()) {
            return map;
        }
        List<Map<String, Object>> list = mapper.selectTableColComments(titleTable.trim());
        if (list == null) {
            return map;
        }
        for (Map<String, Object> item : list) {
            Object colObj = item.get("columnName");
            Object cmtObj = item.get("comments");
            if (colObj == null || cmtObj == null) continue;
            String col = colObj.toString().trim().toUpperCase(Locale.ROOT);
            String cmt = cmtObj.toString().trim();
            int crIdx = cmt.indexOf('\r');
            int lfIdx = cmt.indexOf('\n');
            int cutIdx = (crIdx >= 0 && lfIdx >= 0) ? Math.min(crIdx, lfIdx) : Math.max(crIdx, lfIdx);
            if (cutIdx > 0) {
                cmt = cmt.substring(0, cutIdx).trim();
            }
            if (!cmt.isEmpty()) {
                map.put(col, cmt);
            }
        }
        return map;
    }

    private Object readColumnValue(ResultSet rs, int colIndex) throws SQLException {
        Object val = rs.getObject(colIndex);
        if (val == null) {
            return null;
        }
        if (val instanceof Clob clob) {
            long len = clob.length();
            return len > 0 ? clob.getSubString(1, (int) Math.min(len, 10000L)) : "";
        }
        if (val instanceof java.sql.Timestamp ts) {
            return ts.toLocalDateTime().toString().replace('T', ' ');
        }
        if (val instanceof java.sql.Date d) {
            return d.toLocalDate().toString();
        }
        return val;
    }

    private boolean isNumericType(int sqlType) {
        return sqlType == Types.NUMERIC
                || sqlType == Types.DECIMAL
                || sqlType == Types.INTEGER
                || sqlType == Types.BIGINT
                || sqlType == Types.SMALLINT
                || sqlType == Types.TINYINT
                || sqlType == Types.FLOAT
                || sqlType == Types.DOUBLE
                || sqlType == Types.REAL;
    }

    private String stripTrailingSemicolon(String sql) {
        String s = sql.trim();
        while (s.endsWith(";")) {
            s = s.substring(0, s.length() - 1).trim();
        }
        return s;
    }

    private String normalizeYmdDot(String workDate) {
        if (workDate == null || workDate.isBlank()) {
            return "";
        }
        String digits = workDate.replaceAll("[^0-9]", "");
        if (digits.length() == 8) {
            return digits.substring(0, 4) + "." + digits.substring(4, 6) + "." + digits.substring(6, 8);
        }
        return workDate.trim();
    }

    private String unwrapRootCauseMessage(Throwable ex) {
        Throwable cur = ex;
        while (cur.getCause() != null && cur.getCause() != cur) {
            cur = cur.getCause();
        }
        String msg = cur.getMessage();
        return (msg != null && !msg.isBlank()) ? msg : ex.toString();
    }
}
