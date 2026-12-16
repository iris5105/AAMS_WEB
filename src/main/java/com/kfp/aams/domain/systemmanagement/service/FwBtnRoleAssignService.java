package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.FwBtnRoleAssignMenuDto;
import com.kfp.aams.domain.systemmanagement.dto.FwBtnRoleAssignRoleDto;
import com.kfp.aams.domain.systemmanagement.mapper.FwBtnRoleAssignMapper;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FwBtnRoleAssignService {

    private static final String DEFAULT_SYS_ID = "SY";

    private final FwBtnRoleAssignMapper fwBtnRoleAssignMapper;

    @Data
    public static class SaveRequest {
        private String pgmNo;
        private List<FwBtnRoleAssignRoleDto> roleList;
    }

    public List<FwBtnRoleAssignMenuDto> getFullMenuTree(String sysId) {
        return fwBtnRoleAssignMapper.selectFullMenuTree(normalizeSysId(sysId));
    }

    public List<FwBtnRoleAssignRoleDto> getRoleBtnAuthList(String sysId, String pgmNo) {
        if (pgmNo == null || pgmNo.isBlank()) {
            return Collections.emptyList();
        }
        return fwBtnRoleAssignMapper.selectRoleBtnAuthByPgm(normalizeSysId(sysId), pgmNo.trim());
    }

    @Transactional
    public Map<String, Object> saveBtnRoleAuth(String sysId, SaveRequest request) {
        String effectiveSysId = normalizeSysId(sysId);
        int updatedCount = 0;

        if (request != null && request.getRoleList() != null) {
            String requestPgmNo = request.getPgmNo();
            for (FwBtnRoleAssignRoleDto row : request.getRoleList()) {
                if (row == null || row.getRoleNo() == null || row.getRoleNo().isBlank()) {
                    continue;
                }
                String targetPgmNo = (row.getPgmNo() != null && !row.getPgmNo().isBlank())
                        ? row.getPgmNo()
                        : requestPgmNo;
                if (targetPgmNo == null || targetPgmNo.isBlank()) {
                    continue;
                }
                row.setSysId(effectiveSysId);
                row.setPgmNo(targetPgmNo);
                row.setCommBtnAuthYn(normalizeYn(row.getCommBtnAuthYn()));
                row.setCancelAuthYn(normalizeYn(row.getCancelAuthYn()));
                row.setRetrieveAuthYn(normalizeYn(row.getRetrieveAuthYn()));
                row.setInputAuthYn(normalizeYn(row.getInputAuthYn()));
                row.setExt1AuthYn(normalizeYn(row.getExt1AuthYn()));
                row.setDeleteAuthYn(normalizeYn(row.getDeleteAuthYn()));
                row.setUpdateAuthYn(normalizeYn(row.getUpdateAuthYn()));
                row.setPrintAuthYn(normalizeYn(row.getPrintAuthYn()));
                row.setExcelAuthYn(normalizeYn(row.getExcelAuthYn()));
                updatedCount += fwBtnRoleAssignMapper.updateRolePgmBtnAuth(row);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("updatedCount", updatedCount);
        return result;
    }

    private String normalizeSysId(String sysId) {
        return (sysId == null || sysId.isBlank()) ? DEFAULT_SYS_ID : sysId.trim();
    }

    private String normalizeYn(String val) {
        return "Y".equalsIgnoreCase(val) ? "Y" : "N";
    }
}
