package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.PgmMstAllDto;
import com.kfp.aams.domain.systemmanagement.mapper.FwPgmMstMapper;
import com.kfp.aams.domain.systemmanagement.mapper.PgmMstAllMapper;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PgmMstAllService {
    private final PgmMstAllMapper mapper;
    private final FwPgmMstMapper fwPgmMstMapper;

    public List<PgmMstAllDto> getList() {
        return mapper.selectList();
    }

    public List<Map<String, String>> getParentFolders() {
        return mapper.selectParentFolders();
    }

    @Transactional
    public int save(List<PgmMstAllDto> rows) {
        if (rows == null || rows.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (PgmMstAllDto row : rows) {
            if (row == null) continue;
            boolean isUpdated = Boolean.TRUE.equals(row.getIsUpdated()) || "U".equalsIgnoreCase(row.getRowStatus());
            if (!isUpdated) continue;

            String sysId = (row.getSysId() != null && !row.getSysId().isBlank()) ? row.getSysId().trim() : "SY";
            String pgmNo = row.getPgmNo() != null ? row.getPgmNo().trim() : "";
            if (pgmNo.isEmpty()) continue;

            row.setSysId(sysId);
            row.setPgmNo(pgmNo);
            count += mapper.updatePgmRow(row);
            fwPgmMstMapper.updateFullPgmHierarchy(sysId, pgmNo);
        }
        return count;
    }
}
