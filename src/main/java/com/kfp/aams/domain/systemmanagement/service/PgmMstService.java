package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.FwPgmMstDto;
import com.kfp.aams.domain.systemmanagement.dto.PgmMstRowDto;
import com.kfp.aams.domain.systemmanagement.mapper.FwPgmMstMapper;
import com.kfp.aams.domain.systemmanagement.mapper.PgmMstMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PgmMstService {
    private final PgmMstMapper mapper;
    private final FwPgmMstMapper fwPgmMstMapper;

    public List<FwPgmMstDto> getMenuTree() {
        return mapper.selectMenuTree();
    }

    public List<PgmMstRowDto> getProgramsByParent(String sysId, String parentPgm) {
        String sId = (sysId != null && !sysId.isBlank()) ? sysId.trim() : "SY";
        if (parentPgm == null || parentPgm.isBlank()) {
            return List.of();
        }
        return mapper.selectProgramsByParent(sId, parentPgm.trim());
    }

    public List<String> getRegisteredParents(String sysId, String pgmNo) {
        String sId = (sysId != null && !sysId.isBlank()) ? sysId.trim() : "SY";
        if (pgmNo == null || pgmNo.isBlank()) {
            return List.of();
        }
        return mapper.selectRegisteredParents(sId, pgmNo.trim());
    }

    @Transactional
    public int save(List<PgmMstRowDto> rows) {
        if (rows == null || rows.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (PgmMstRowDto row : rows) {
            if (row == null) continue;
            boolean isUpdated = Boolean.TRUE.equals(row.getIsUpdated()) || "U".equalsIgnoreCase(row.getRowStatus());
            if (!isUpdated) continue;

            String sysId = (row.getSysId() != null && !row.getSysId().isBlank()) ? row.getSysId().trim() : "SY";
            String pgmNo = row.getPgmNo() != null ? row.getPgmNo().trim() : "";
            if (pgmNo.isEmpty()) continue;

            row.setSysId(sysId);
            row.setPgmNo(pgmNo);
            count += mapper.updateProgramRow(row);
            fwPgmMstMapper.updateFullPgmHierarchy(sysId, pgmNo);
        }
        return count;
    }
}
