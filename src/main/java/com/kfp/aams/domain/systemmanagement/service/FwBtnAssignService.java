package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.FwBtnAssignPgmDto;
import com.kfp.aams.domain.systemmanagement.dto.FwRoleMstDto;
import com.kfp.aams.domain.systemmanagement.mapper.FwBtnAssignMapper;
import com.kfp.aams.domain.systemmanagement.mapper.FwRoleAssignMapper;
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
public class FwBtnAssignService {

    private static final String DEFAULT_SYS_ID = "SY";

    private final FwBtnAssignMapper fwBtnAssignMapper;
    private final FwRoleAssignMapper fwRoleAssignMapper;

    @Data
    public static class SaveRequest {
        private String roleNo;
        private List<FwBtnAssignPgmDto> pgmList;
    }

    public Map<String, Object> getInitMeta(String sysId) {
        String effectiveSysId = normalizeSysId(sysId);
        List<Map<String, Object>> pgmLv2Options = fwRoleAssignMapper.selectPgmLv2Options(effectiveSysId);

        Map<String, Object> result = new LinkedHashMap<>();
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
            result.put("pgmList", Collections.emptyList());
            return result;
        }
        result.put("membList", fwRoleAssignMapper.selectRoleMembList(effectiveSysId, roleNo));
        result.put("pgmList", fwBtnAssignMapper.selectBtnAssignPgmList(effectiveSysId, roleNo));
        return result;
    }

    @Transactional
    public Map<String, Object> saveBtnAuth(String sysId, SaveRequest request) {
        String effectiveSysId = normalizeSysId(sysId);
        int updatedCount = 0;

        if (request != null && request.getPgmList() != null) {
            String requestRoleNo = request.getRoleNo();
            for (FwBtnAssignPgmDto row : request.getPgmList()) {
                if (row == null || row.getPgmNo() == null || row.getPgmNo().isBlank()) {
                    continue;
                }
                if ("M".equalsIgnoreCase(row.getPgmKindCode())) {
                    continue;
                }
                String targetRoleNo = (row.getRoleNo() != null && !row.getRoleNo().isBlank())
                        ? row.getRoleNo()
                        : requestRoleNo;
                if (targetRoleNo == null || targetRoleNo.isBlank()) {
                    continue;
                }
                row.setSysId(effectiveSysId);
                row.setRoleNo(targetRoleNo);
                row.setCommBtnAuthYn(normalizeYn(row.getCommBtnAuthYn()));
                row.setCancelAuthYn(normalizeYn(row.getCancelAuthYn()));
                row.setRetrieveAuthYn(normalizeYn(row.getRetrieveAuthYn()));
                row.setInputAuthYn(normalizeYn(row.getInputAuthYn()));
                row.setExt1AuthYn(normalizeYn(row.getExt1AuthYn()));
                row.setDeleteAuthYn(normalizeYn(row.getDeleteAuthYn()));
                row.setUpdateAuthYn(normalizeYn(row.getUpdateAuthYn()));
                row.setPrintAuthYn(normalizeYn(row.getPrintAuthYn()));
                row.setExcelAuthYn(normalizeYn(row.getExcelAuthYn()));
                updatedCount += fwBtnAssignMapper.updateRolePgmBtnAuth(row);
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
