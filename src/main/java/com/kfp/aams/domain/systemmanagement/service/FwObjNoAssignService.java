package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.FwObjNoDto;
import com.kfp.aams.domain.systemmanagement.dto.FwPgmMstDto;
import com.kfp.aams.domain.systemmanagement.mapper.FwObjNoAssignMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FwObjNoAssignService {
    private final FwObjNoAssignMapper mapper;

    public List<FwPgmMstDto> getMenuTree(String sysId) {
        String sId = (sysId != null && !sysId.isBlank()) ? sysId.trim() : "SY";
        return mapper.selectMenuTree(sId);
    }

    public List<FwObjNoDto> getObjNoList() {
        return mapper.selectObjNoList();
    }

    @Transactional
    public void assignObjNo(String sysId, String pgmGo, String pgmId, String pgmNo, boolean assign) {
        if (pgmGo == null || pgmGo.isBlank() || pgmNo == null || pgmNo.isBlank()) {
            throw new IllegalArgumentException("화면번호와 프로그램번호가 필요합니다.");
        }
        String sId = (sysId != null && !sysId.isBlank()) ? sysId.trim() : "SY";
        String go = pgmGo.trim();
        String no = pgmNo.trim();
        if (assign) {
            mapper.updateObjNo(go, pgmId != null ? pgmId.trim() : null, no);
            mapper.updatePgmMstGo(sId, no, go);
        } else {
            mapper.updateObjNo(go, null, null);
            mapper.updatePgmMstGo(sId, no, null);
        }
    }
}
