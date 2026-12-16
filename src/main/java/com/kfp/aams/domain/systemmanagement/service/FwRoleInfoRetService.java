package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.FwBtnRoleAssignMenuDto;
import com.kfp.aams.domain.systemmanagement.dto.FwRoleInfoRetRoleDto;
import com.kfp.aams.domain.systemmanagement.dto.FwRoleInfoRetUserDto;
import com.kfp.aams.domain.systemmanagement.dto.FwRoleMembDto;
import com.kfp.aams.domain.systemmanagement.dto.FwRoleMstDto;
import com.kfp.aams.domain.systemmanagement.mapper.FwBtnRoleAssignMapper;
import com.kfp.aams.domain.systemmanagement.mapper.FwRoleAssignMapper;
import com.kfp.aams.domain.systemmanagement.mapper.FwRoleInfoRetMapper;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FwRoleInfoRetService {

    private static final String DEFAULT_SYS_ID = "SY";
    private static final DateTimeFormatter YMD_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final FwRoleInfoRetMapper fwRoleInfoRetMapper;
    private final FwRoleAssignMapper fwRoleAssignMapper;
    private final FwBtnRoleAssignMapper fwBtnRoleAssignMapper;
    private final FwRoleAssignService fwRoleAssignService;

    @Data
    public static class PersonalRoleRequest {
        private String roleNo;
        private String userId;
        private String userNm;
    }

    public Map<String, Object> getInitMeta(String sysId) {
        String effectiveSysId = normalizeSysId(sysId);
        Map<String, Object> roleMeta = fwRoleAssignService.getInitMeta(effectiveSysId);
        List<FwRoleMstDto> allRoles = fwRoleAssignMapper.selectRoleMstList(effectiveSysId, "%");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("categories", roleMeta.getOrDefault("categories", Collections.emptyList()));
        result.put("allRoles", allRoles != null ? allRoles : Collections.emptyList());
        return result;
    }

    public List<FwRoleInfoRetUserDto> getUserList(String sysId, String userId, String userNm) {
        String effectiveSysId = normalizeSysId(sysId);
        String idPattern = toLikePattern(userId);
        String nmPattern = toLikePattern(userNm);
        return fwRoleInfoRetMapper.selectUserList(effectiveSysId, idPattern, nmPattern);
    }

    public Map<String, Object> getUserRoleDetail(String sysId, String corpGr, String userId) {
        String effectiveSysId = normalizeSysId(sysId);
        Map<String, Object> result = new LinkedHashMap<>();
        if (userId == null || userId.isBlank()) {
            result.put("roles", Collections.emptyList());
            result.put("menuTree", Collections.emptyList());
            return result;
        }
        String today = LocalDate.now().format(YMD_FMT);
        String effectiveCorpGr = corpGr == null ? "" : corpGr.trim();
        String effectiveUserId = userId.trim();

        List<FwRoleInfoRetRoleDto> roles = fwRoleInfoRetMapper.selectUserRoles(
                effectiveSysId, today, effectiveCorpGr, effectiveUserId);
        List<FwBtnRoleAssignMenuDto> menuTree = (roles != null && !roles.isEmpty())
                ? fwRoleInfoRetMapper.selectUserMenuTree(effectiveSysId, today, effectiveCorpGr, effectiveUserId)
                : Collections.emptyList();

        result.put("roles", roles != null ? roles : Collections.emptyList());
        result.put("menuTree", menuTree != null ? menuTree : Collections.emptyList());
        return result;
    }

    @Transactional
    public void addPersonalRole(String sysId, PersonalRoleRequest request) {
        String effectiveSysId = normalizeSysId(sysId);
        if (request == null || request.getRoleNo() == null || request.getRoleNo().isBlank()
                || request.getUserId() == null || request.getUserId().isBlank()) {
            throw new IllegalArgumentException("권한 번호와 사용자 ID를 확인하세요.");
        }
        String roleNo = request.getRoleNo().trim();
        String userId = request.getUserId().trim();

        if (fwRoleInfoRetMapper.countPersonalRoleMemb(effectiveSysId, roleNo, userId) > 0) {
            throw new IllegalArgumentException("(중복 등록) 이미 사용자에게 할당된 권한입니다.");
        }

        Integer nextSeq = fwRoleAssignMapper.selectNextMembSeq(effectiveSysId, roleNo);
        int membSeq = (nextSeq != null && nextSeq > 0) ? nextSeq : 1;
        fwRoleInfoRetMapper.insertPersonalRoleMemb(
                effectiveSysId, roleNo, membSeq, userId, request.getUserNm(), resolveCurrentUserId());
    }

    @Transactional
    public void deletePersonalRole(String sysId, String roleNo, String userId) {
        String effectiveSysId = normalizeSysId(sysId);
        if (roleNo == null || roleNo.isBlank() || userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("삭제할 권한과 사용자 정보를 확인하세요.");
        }
        int cnt = fwRoleInfoRetMapper.countPersonalRoleMemb(effectiveSysId, roleNo.trim(), userId.trim());
        if (cnt == 0) {
            throw new IllegalArgumentException(
                    "개인별로 할당된 권한에 대해서만 삭제 가능합니다. 그룹별(예: 회사그룹, 부서별)로 할당된 권한은 특정 개인만 삭제할 수 없습니다.");
        }
        fwRoleInfoRetMapper.deletePersonalRoleMemb(effectiveSysId, roleNo.trim(), userId.trim());
    }

    public List<FwBtnRoleAssignMenuDto> getFullMenuTree(String sysId) {
        return fwBtnRoleAssignMapper.selectFullMenuTree(normalizeSysId(sysId));
    }

    public List<FwRoleInfoRetRoleDto> getPgmRoles(String sysId, String pgmNo) {
        if (pgmNo == null || pgmNo.isBlank()) {
            return Collections.emptyList();
        }
        return fwRoleInfoRetMapper.selectRolesByPgm(normalizeSysId(sysId), pgmNo.trim());
    }

    public List<FwRoleMembDto> getRoleMembers(String sysId, String roleNo) {
        if (roleNo == null || roleNo.isBlank()) {
            return Collections.emptyList();
        }
        return fwRoleAssignMapper.selectRoleMembList(normalizeSysId(sysId), roleNo.trim());
    }

    private String normalizeSysId(String sysId) {
        return (sysId == null || sysId.isBlank()) ? DEFAULT_SYS_ID : sysId.trim();
    }

    private String toLikePattern(String val) {
        if (val == null || val.isBlank()) {
            return "%";
        }
        return "%" + val.trim() + "%";
    }

    private String resolveCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getName() != null) {
            return auth.getName();
        }
        return "SYSTEM";
    }
}
