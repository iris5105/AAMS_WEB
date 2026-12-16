package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.FwRoleSettingDto;
import com.kfp.aams.domain.systemmanagement.mapper.FwRoleSettingMapper;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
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
public class FwRoleSettingService {
    private final FwRoleSettingMapper mapper;
    private final JdbcTemplate jdbcTemplate;

    public List<FwRoleSettingDto> getList(String sysId) {
        String sId = (sysId != null && !sysId.isBlank()) ? sysId.trim() : "SY";
        return mapper.selectList(sId);
    }

    @Transactional
    public FwRoleSettingDto saveOne(FwRoleSettingDto dto) {
        if (dto == null) {
            throw new IllegalArgumentException("저장할 데이터가 없습니다.");
        }
        if (dto.getRoleCatNm() == null || dto.getRoleCatNm().isBlank()) {
            throw new IllegalArgumentException("권한 유형 명칭을 입력하세요.");
        }
        boolean noDwo = dto.getCodeListDwo() == null || dto.getCodeListDwo().isBlank();
        boolean noSql = dto.getCodeListSql() == null || dto.getCodeListSql().isBlank();
        if (noDwo && noSql) {
            throw new IllegalArgumentException("코드리스트 조회용 DWObject 또는 SQL을 입력하세요.");
        }

        String sysId = (dto.getSysId() != null && !dto.getSysId().isBlank()) ? dto.getSysId().trim() : "SY";
        dto.setSysId(sysId);

        boolean isNew = Boolean.TRUE.equals(dto.getIsNew())
                || dto.getRoleCatNo() == null
                || dto.getRoleCatNo().isBlank();
        if (isNew) {
            String nextNo = mapper.selectNextRoleCatNo(sysId);
            if (nextNo == null || nextNo.isBlank()) nextNo = "00001";
            dto.setRoleCatNo(nextNo);
            mapper.insertRoleCat(dto);
        } else {
            mapper.updateRoleCat(dto);
        }
        return dto;
    }

    @Transactional
    public void delete(String sysId, String roleCatNo) {
        String sId = (sysId != null && !sysId.isBlank()) ? sysId.trim() : "SY";
        if (roleCatNo == null || roleCatNo.isBlank()) {
            throw new IllegalArgumentException("삭제할 권한 유형 No.가 없습니다.");
        }
        mapper.deleteRoleCat(sId, roleCatNo.trim());
    }

    public Map<String, Object> previewSql(String sql) {
        Map<String, Object> res = new LinkedHashMap<>();
        if (sql == null || sql.isBlank()) {
            res.put("success", false);
            res.put("message", "코드 리스트 조회용 쿼리를 입력하세요.");
            return res;
        }
        String trimmed = sql.trim();
        while (trimmed.endsWith(";")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1).trim();
        }
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (!lower.startsWith("select") && !lower.startsWith("with")) {
            res.put("success", false);
            res.put("message", "SELECT 쿼리만 미리보기가 가능합니다.");
            return res;
        }
        try {
            final String execSql = trimmed;
            Map<String, Object> data = jdbcTemplate.execute((Connection con) -> {
                try (Statement stmt = con.createStatement()) {
                    stmt.setQueryTimeout(15);
                    stmt.setMaxRows(50);
                    try (ResultSet rs = stmt.executeQuery(execSql)) {
                        ResultSetMetaData meta = rs.getMetaData();
                        int colCount = meta.getColumnCount();
                        List<String> cols = new ArrayList<>();
                        for (int i = 1; i <= colCount; i++) {
                            cols.add(meta.getColumnLabel(i));
                        }
                        List<Map<String, Object>> rows = new ArrayList<>();
                        while (rs.next()) {
                            Map<String, Object> row = new LinkedHashMap<>();
                            for (int i = 1; i <= colCount; i++) {
                                row.put(cols.get(i - 1), rs.getObject(i));
                            }
                            rows.add(row);
                        }
                        Map<String, Object> out = new LinkedHashMap<>();
                        out.put("columns", cols);
                        out.put("rows", rows);
                        return out;
                    }
                }
            });
            res.put("success", true);
            if (data != null) res.putAll(data);
            return res;
        } catch (Exception ex) {
            Throwable cur = ex;
            while (cur.getCause() != null && cur.getCause() != cur) {
                cur = cur.getCause();
            }
            res.put("success", false);
            res.put("message", cur.getMessage() != null ? cur.getMessage() : ex.toString());
            return res;
        }
    }
}
