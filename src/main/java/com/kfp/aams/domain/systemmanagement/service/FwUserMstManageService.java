package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.FwUserMstCorpDto;
import com.kfp.aams.domain.systemmanagement.dto.FwUserMstManageDto;
import com.kfp.aams.domain.systemmanagement.mapper.FwUserMstManageMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FwUserMstManageService {
    private final FwUserMstManageMapper mapper;

    public List<FwUserMstCorpDto> getCorpList(String corpGr, boolean isAdmin) {
        String filter = isAdmin ? "%" : corpGr;
        return mapper.selectCorpList(filter);
    }

    public List<FwUserMstManageDto> getUserList(String corpGr) {
        if (corpGr == null || corpGr.isBlank()) {
            throw new IllegalArgumentException("회사그룹(CORP_GR)을 선택하세요.");
        }
        return mapper.selectUserList(corpGr.trim());
    }

    @Transactional
    public int save(List<FwUserMstManageDto> rows) {
        if (rows == null || rows.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (FwUserMstManageDto row : rows) {
            if (row == null) continue;
            boolean isDeleted = Boolean.TRUE.equals(row.getIsDeleted()) || "D".equalsIgnoreCase(row.getRowStatus());
            boolean isNew = Boolean.TRUE.equals(row.getIsNew()) || "C".equalsIgnoreCase(row.getRowStatus());
            boolean isUpdated = Boolean.TRUE.equals(row.getIsUpdated()) || "U".equalsIgnoreCase(row.getRowStatus());

            String sysId = (row.getSysId() != null && !row.getSysId().isBlank()) ? row.getSysId().trim() : "SY";
            String corpGr = row.getCorpGr() != null ? row.getCorpGr().trim() : "";
            String userId = row.getUserId() != null ? row.getUserId().trim() : "";

            if (isDeleted) {
                String delUserId = (row.getOrigUserId() != null && !row.getOrigUserId().isBlank()) ? row.getOrigUserId().trim() : userId;
                if (!corpGr.isEmpty() && !delUserId.isEmpty()) {
                    count += mapper.deleteUser(sysId, corpGr, delUserId);
                }
            } else if (isNew) {
                if (corpGr.isEmpty() || userId.isEmpty()) {
                    throw new IllegalArgumentException("회사그룹과 사용자ID를 입력하세요.");
                }
                row.setSysId(sysId);
                row.setCorpGr(corpGr);
                row.setUserId(userId);
                count += mapper.insertUser(row);
            } else if (isUpdated) {
                if (corpGr.isEmpty() || userId.isEmpty()) {
                    throw new IllegalArgumentException("회사그룹과 사용자ID를 입력하세요.");
                }
                row.setSysId(sysId);
                row.setCorpGr(corpGr);
                row.setUserId(userId);
                if (row.getOrigUserId() == null || row.getOrigUserId().isBlank()) {
                    row.setOrigUserId(userId);
                }
                count += mapper.updateUser(row);
            }
        }
        return count;
    }
}
