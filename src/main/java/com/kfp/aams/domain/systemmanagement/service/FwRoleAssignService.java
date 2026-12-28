package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.FwRoleMembDto;
import com.kfp.aams.domain.systemmanagement.dto.FwRoleMstDto;
import com.kfp.aams.domain.systemmanagement.dto.FwRoleSettingDto;
import com.kfp.aams.domain.systemmanagement.mapper.FwRoleAssignMapper;
import com.kfp.aams.domain.systemmanagement.mapper.FwRoleSettingMapper;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class FwRoleAssignService {

    private static final String DEFAULT_SYS_ID = "SY";
    private static final Pattern BIND_PARAM_PATTERN = Pattern.compile(":([A-Za-z_][A-Za-z0-9_]*)");
    private static final Pattern FORBIDDEN_SQL_PATTERN = Pattern.compile(
            "(?i)\\b(INSERT|UPDATE|DELETE|MERGE|DROP|ALTER|TRUNCATE|CREATE|GRANT|REVOKE|EXEC|EXECUTE|CALL)\\b");

    private final FwRoleAssignMapper fwRoleAssignMapper;
    private final FwRoleSettingMapper fwRoleSettingMapper;
    private final JdbcTemplate jdbcTemplate;

    @Data
    public static class RoleCatMeta {
        private Integer slotIndex;
        private String roleCatNo;
        private String roleCatNm;
        private String userTblCol;
        private String searchType;
        private List<Map<String, String>> options;
    }

    @Data
    public static class PgmChangeItem {
        private String pgmNo;
        private String pgmChk;
    }

    @Data
    public static class SaveRequest {
        private String selectedRoleNo;
        private List<FwRoleMstDto> roleMstList;
        private List<FwRoleMembDto> roleMembList;
        private List<PgmChangeItem> pgmChanges;
    }

    public Map<String, Object> getInitMeta(String sysId) {
        String effectiveSysId = normalizeSysId(sysId);
        List<FwRoleSettingDto> rawCategories = fwRoleSettingMapper.selectList(effectiveSysId);
        List<RoleCatMeta> categories = new ArrayList<>();

        if (rawCategories != null) {
            for (FwRoleSettingDto cat : rawCategories) {
                int slot = parseSlotIndex(cat.getRoleCatNo());
                if (slot < 1 || slot > 8) {
                    continue;
                }
                RoleCatMeta meta = new RoleCatMeta();
                meta.setSlotIndex(slot);
                meta.setRoleCatNo(cat.getRoleCatNo());
                meta.setRoleCatNm(cat.getRoleCatNm());
                meta.setUserTblCol(cat.getUserTblCol());
                meta.setSearchType(cat.getSearchType() != null ? cat.getSearchType().toLowerCase(Locale.ROOT) : "popup");
                if (isCorpGrCategory(cat)) {
                    meta.setOptions(loadCorpGrOptions());
                } else {
                    meta.setOptions(executeCategoryCodeSql(effectiveSysId, cat.getCodeListSql()));
                }
                categories.add(meta);
            }
        }

        List<Map<String, Object>> pgmLv2Options = fwRoleAssignMapper.selectPgmLv2Options(effectiveSysId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("categories", categories);
        result.put("pgmLv2Options", pgmLv2Options != null ? pgmLv2Options : Collections.emptyList());
        return result;
    }

    public List<FwRoleMstDto> getRoleMstList(String sysId, String pgmLv2) {
        String effectiveSysId = normalizeSysId(sysId);
        String effectivePgmLv2 = (pgmLv2 == null || pgmLv2.isBlank()) ? "%" : pgmLv2.trim();
        return fwRoleAssignMapper.selectRoleMstList(effectiveSysId, effectivePgmLv2);
    }

    public Map<String, Object> getRoleDetail(String sysId, String roleNo) {
        String effectiveSysId = normalizeSysId(sysId);
        Map<String, Object> result = new LinkedHashMap<>();
        if (roleNo == null || roleNo.isBlank()) {
            result.put("membList", Collections.emptyList());
            result.put("pgmTree", Collections.emptyList());
            return result;
        }
        result.put("membList", fwRoleAssignMapper.selectRoleMembList(effectiveSysId, roleNo));
        result.put("pgmTree", fwRoleAssignMapper.selectRolePgmTree(effectiveSysId, roleNo));
        return result;
    }

    @Transactional
    public Map<String, Object> saveAll(String sysId, SaveRequest request) {
        String effectiveSysId = normalizeSysId(sysId);
        int savedMst = 0;
        int savedMemb = 0;
        int savedPgm = 0;

        if (request != null && request.getRoleMstList() != null) {
            for (FwRoleMstDto row : request.getRoleMstList()) {
                if (row == null) {
                    continue;
                }
                row.setSysId(effectiveSysId);
                String status = resolveStatus(row.getRowStatus(), row.getIsNew(), row.getIsUpdated(), row.getIsDeleted());
                if ("D".equals(status)) {
                    if (row.getRoleNo() == null || row.getRoleNo().isBlank()) {
                        continue;
                    }
                    if ("00001".equals(row.getRoleNo().trim())) {
                        throw new IllegalArgumentException("관리자용 권한은 삭제할 수 없습니다.");
                    }
                    if (fwRoleAssignMapper.countRoleMemb(effectiveSysId, row.getRoleNo()) > 0) {
                        throw new IllegalArgumentException("먼저 권한 멤버를 삭제하세요. (권한 No.: " + row.getRoleNo() + ")");
                    }
                    fwRoleAssignMapper.deleteAllRolePgmByRole(effectiveSysId, row.getRoleNo());
                    savedMst += fwRoleAssignMapper.deleteRoleMst(effectiveSysId, row.getRoleNo());
                } else if ("C".equals(status)) {
                    if (row.getRoleNo() == null || row.getRoleNo().isBlank()) {
                        row.setRoleNo(fwRoleAssignMapper.selectNextRoleNo(effectiveSysId));
                    }
                    savedMst += fwRoleAssignMapper.insertRoleMst(row);
                } else if ("U".equals(status)) {
                    savedMst += fwRoleAssignMapper.updateRoleMst(row);
                }
            }
        }

        String targetRoleNo = request != null ? request.getSelectedRoleNo() : null;
        if (request != null && request.getRoleMembList() != null && targetRoleNo != null && !targetRoleNo.isBlank()) {
            for (FwRoleMembDto row : request.getRoleMembList()) {
                if (row == null) {
                    continue;
                }
                row.setSysId(effectiveSysId);
                if (row.getRoleNo() == null || row.getRoleNo().isBlank()) {
                    row.setRoleNo(targetRoleNo);
                }
                String status = resolveStatus(row.getRowStatus(), row.getIsNew(), row.getIsUpdated(), row.getIsDeleted());
                if ("D".equals(status)) {
                    if (row.getMembSeq() != null) {
                        savedMemb += fwRoleAssignMapper.deleteRoleMemb(effectiveSysId, row.getRoleNo(), row.getMembSeq());
                    }
                } else if ("C".equals(status)) {
                    if (row.getMembSeq() == null) {
                        row.setMembSeq(fwRoleAssignMapper.selectNextMembSeq(effectiveSysId, row.getRoleNo()));
                    }
                    savedMemb += fwRoleAssignMapper.insertRoleMemb(row);
                } else if ("U".equals(status)) {
                    savedMemb += fwRoleAssignMapper.updateRoleMemb(row);
                }
            }
        }

        if (request != null && request.getPgmChanges() != null && targetRoleNo != null && !targetRoleNo.isBlank()) {
            for (PgmChangeItem item : request.getPgmChanges()) {
                if (item == null || item.getPgmNo() == null || item.getPgmNo().isBlank()) {
                    continue;
                }
                if ("Y".equalsIgnoreCase(item.getPgmChk())) {
                    savedPgm += fwRoleAssignMapper.mergeRolePgm(effectiveSysId, targetRoleNo, item.getPgmNo());
                } else {
                    savedPgm += fwRoleAssignMapper.deleteRolePgm(effectiveSysId, targetRoleNo, item.getPgmNo());
                }
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("savedMst", savedMst);
        result.put("savedMemb", savedMemb);
        result.put("savedPgm", savedPgm);
        return result;
    }

    @Transactional
    public void deleteRole(String sysId, String roleNo) {
        String effectiveSysId = normalizeSysId(sysId);
        if (roleNo == null || roleNo.isBlank()) {
            throw new IllegalArgumentException("삭제할 권한 번호가 없습니다.");
        }
        if ("00001".equals(roleNo.trim())) {
            throw new IllegalArgumentException("관리자용 권한은 삭제할 수 없습니다.");
        }
        if (fwRoleAssignMapper.countRoleMemb(effectiveSysId, roleNo) > 0) {
            throw new IllegalArgumentException("먼저 권한 멤버를 삭제하세요.");
        }
        fwRoleAssignMapper.deleteAllRolePgmByRole(effectiveSysId, roleNo);
        fwRoleAssignMapper.deleteRoleMst(effectiveSysId, roleNo);
    }

    private boolean isCorpGrCategory(FwRoleSettingDto cat) {
        if (cat == null) {
            return false;
        }
        String col = cat.getUserTblCol() != null ? cat.getUserTblCol().trim() : "";
        if ("CORP_GR".equalsIgnoreCase(col)) {
            return true;
        }
        String nm = cat.getRoleCatNm() != null ? cat.getRoleCatNm().trim() : "";
        return nm.contains("운용");
    }

    private List<Map<String, String>> loadCorpGrOptions() {
        List<Map<String, String>> rows = fwRoleAssignMapper.selectCorpGrOptions();
        if (rows == null || rows.isEmpty()) {
            return Collections.emptyList();
        }
        List<Map<String, String>> result = new ArrayList<>(rows.size());
        for (Map<String, String> row : rows) {
            if (row == null) continue;
            String code = row.get("code") != null ? String.valueOf(row.get("code")).trim() : "";
            String name = row.get("name") != null ? String.valueOf(row.get("name")).trim() : code;
            Map<String, String> item = new LinkedHashMap<>();
            item.put("sys_id", row.get("sys_id") != null ? String.valueOf(row.get("sys_id")).trim() : DEFAULT_SYS_ID);
            item.put("code", code);
            item.put("name", name);
            result.add(item);
        }
        return result;
    }

    private List<Map<String, String>> executeCategoryCodeSql(String sysId, String rawSql) {
        if (rawSql == null || rawSql.isBlank()) {
            return Collections.emptyList();
        }
        String trimmed = rawSql.trim();
        if (trimmed.endsWith(";")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1).trim();
        }
        String upper = trimmed.toUpperCase(Locale.ROOT);
        if (!upper.startsWith("SELECT") || trimmed.contains(";") || FORBIDDEN_SQL_PATTERN.matcher(trimmed).find()) {
            log.warn("Blocked unsafe category codeListSql: {}", rawSql);
            return Collections.emptyList();
        }

        List<Object> params = new ArrayList<>();
        StringBuffer sb = new StringBuffer();
        Matcher matcher = BIND_PARAM_PATTERN.matcher(trimmed);
        while (matcher.find()) {
            String paramName = matcher.group(1).toLowerCase(Locale.ROOT);
            if ("as_sys_id".equals(paramName) || "sys_id".equals(paramName)) {
                matcher.appendReplacement(sb, "?");
                params.add(sysId);
            } else {
                matcher.appendReplacement(sb, "?");
                params.add("%");
            }
        }
        matcher.appendTail(sb);

        try {
            return jdbcTemplate.query(sb.toString(), (rs, rowNum) -> {
                ResultSetMetaData meta = rs.getMetaData();
                int colCount = meta.getColumnCount();
                boolean hasLeadingSysId = colCount >= 3
                        && "SYS_ID".equalsIgnoreCase(meta.getColumnLabel(1));
                int codeIdx = hasLeadingSysId ? 2 : 1;
                int nameIdx = hasLeadingSysId ? 3 : 2;
                String code = colCount >= codeIdx && rs.getObject(codeIdx) != null ? String.valueOf(rs.getObject(codeIdx)).trim() : "";
                String name = colCount >= nameIdx && rs.getObject(nameIdx) != null ? String.valueOf(rs.getObject(nameIdx)).trim() : code;
                Map<String, String> item = new LinkedHashMap<>();
                item.put("code", code);
                item.put("name", name);
                return item;
            }, params.toArray());
        } catch (Exception e) {
            log.warn("Failed to execute category codeListSql [{}]: {}", rawSql, e.getMessage());
            return Collections.emptyList();
        }
    }

    private int parseSlotIndex(String roleCatNo) {
        if (roleCatNo == null || roleCatNo.isBlank()) {
            return -1;
        }
        try {
            return Integer.parseInt(roleCatNo.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private String resolveStatus(String rowStatus, Boolean isNew, Boolean isUpdated, Boolean isDeleted) {
        if (Boolean.TRUE.equals(isDeleted) || "D".equalsIgnoreCase(rowStatus)) {
            return "D";
        }
        if (Boolean.TRUE.equals(isNew) || "C".equalsIgnoreCase(rowStatus)) {
            return "C";
        }
        if (Boolean.TRUE.equals(isUpdated) || "U".equalsIgnoreCase(rowStatus)) {
            return "U";
        }
        return "";
    }

    private String normalizeSysId(String sysId) {
        return (sysId == null || sysId.isBlank()) ? DEFAULT_SYS_ID : sysId.trim();
    }
}
