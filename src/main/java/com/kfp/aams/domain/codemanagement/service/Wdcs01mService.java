package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.domain.codemanagement.dto.Wdcs01mDto;
import com.kfp.aams.domain.codemanagement.mapper.Wdcs01mMapper;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import javax.sql.DataSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class Wdcs01mService {
    private static final Pattern DISALLOWED_SQL_KEYWORDS = Pattern.compile(
        "\\b(INSERT|UPDATE|DELETE|MERGE|DROP|ALTER|CREATE|TRUNCATE|GRANT|REVOKE|EXEC|EXECUTE|CALL)\\b",
        Pattern.CASE_INSENSITIVE
    );

    private final Wdcs01mMapper mapper;
    private final DataSource dataSource;

    public List<Wdcs01mDto> getList() {
        List<Wdcs01mDto> list = mapper.selectList();
        for (Wdcs01mDto row : list) {
            row.setOrigColumnNm(row.getColumnNm());
            row.setOrigColumnSeq(row.getColumnSeq());
        }
        return list;
    }

    @Transactional
    public int save(List<Wdcs01mDto> rows) {
        if (rows == null || rows.isEmpty()) return 0;
        int count = 0;
        for (Wdcs01mDto row : rows) {
            if (row == null) continue;
            boolean isDeleted = Boolean.TRUE.equals(row.getIsDeleted()) || "D".equalsIgnoreCase(row.getRowStatus());
            boolean isNew = Boolean.TRUE.equals(row.getIsNew()) || "C".equalsIgnoreCase(row.getRowStatus());
            boolean isUpdated = Boolean.TRUE.equals(row.getIsUpdated()) || "U".equalsIgnoreCase(row.getRowStatus());

            String colNm = row.getColumnNm() != null ? row.getColumnNm().trim().toLowerCase(Locale.ROOT) : "";
            Integer colSeq = row.getColumnSeq();

            if (isDeleted) {
                String delNm = (row.getOrigColumnNm() != null && !row.getOrigColumnNm().isBlank()) ? row.getOrigColumnNm().trim() : colNm;
                Integer delSeq = row.getOrigColumnSeq() != null ? row.getOrigColumnSeq() : colSeq;
                if (!delNm.isEmpty() && delSeq != null) {
                    count += mapper.deleteWdcs(delNm, delSeq);
                }
            } else if (isNew) {
                if (colNm.isEmpty() || colSeq == null) {
                    throw new IllegalArgumentException("컬럼ID와 순번을 입력하세요.");
                }
                row.setColumnNm(colNm);
                if (row.getColumnSize() == null || row.getColumnSize().isBlank()) {
                    row.setColumnSize("10:80");
                }
                count += mapper.insertWdcs(row);
            } else if (isUpdated) {
                if (colNm.isEmpty() || colSeq == null) {
                    throw new IllegalArgumentException("컬럼ID와 순번을 입력하세요.");
                }
                row.setColumnNm(colNm);
                if (row.getOrigColumnNm() == null || row.getOrigColumnNm().isBlank()) {
                    row.setOrigColumnNm(colNm);
                }
                if (row.getOrigColumnSeq() == null) {
                    row.setOrigColumnSeq(colSeq);
                }
                count += mapper.updateWdcs(row);
            }
        }
        return count;
    }

    public String validateSelectSql(String sql) {
        if (sql == null || sql.isBlank()) {
            return "SQL문이 비어 있습니다.";
        }
        String trimmed = sql.trim();
        if (trimmed.endsWith(";")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1).trim();
        }
        String upper = trimmed.toUpperCase(Locale.ROOT);
        if (!upper.startsWith("SELECT") && !upper.startsWith("WITH")) {
            return "SELECT 또는 WITH 문만 검증할 수 있습니다.";
        }
        if (DISALLOWED_SQL_KEYWORDS.matcher(trimmed).find()) {
            return "조회(SELECT) 이외의 구문은 허용되지 않습니다.";
        }

        // PowerBuilder 바인드 변수(':var', p_corp_gr, :var)를 리터럴로 치환해 구문 파싱 검증
        String normalized = trimmed
            .replaceAll("':[a-zA-Z0-9_]+'", "'0'")
            .replaceAll("(?i)\\bp_corp_gr\\b", "'0'")
            .replaceAll(":[a-zA-Z0-9_]+", "'0'");

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(normalized)) {
            ps.getMetaData();
            return null;
        } catch (Exception e) {
            return extractRootErrorMessage(e);
        }
    }

    private String extractRootErrorMessage(Throwable ex) {
        Throwable cur = ex;
        Throwable deepest = ex;
        while (cur != null) {
            if (cur instanceof java.lang.reflect.InvocationTargetException ite && ite.getTargetException() != null) {
                cur = ite.getTargetException();
            } else if (cur instanceof java.lang.reflect.UndeclaredThrowableException ute && ute.getUndeclaredThrowable() != null) {
                cur = ute.getUndeclaredThrowable();
            } else if (cur.getCause() != null && cur.getCause() != cur) {
                cur = cur.getCause();
            } else {
                break;
            }
            deepest = cur;
        }
        String msg = deepest.getMessage();
        return (msg != null && !msg.isBlank()) ? msg.trim() : deepest.toString();
    }
}
