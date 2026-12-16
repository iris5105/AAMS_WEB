package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.domain.codemanagement.dto.Ja990zDto;
import com.kfp.aams.domain.codemanagement.mapper.Ja990zMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class Ja990zService {
    private final Ja990zMapper mapper;

    public List<Ja990zDto> getList() {
        return mapper.selectList();
    }

    @Transactional
    public int save(List<Ja990zDto> rows) {
        if (rows == null || rows.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (Ja990zDto row : rows) {
            if (row == null) continue;
            boolean isDeleted = Boolean.TRUE.equals(row.getIsDeleted()) || "D".equalsIgnoreCase(row.getRowStatus());
            boolean isNew = Boolean.TRUE.equals(row.getIsNew()) || "C".equalsIgnoreCase(row.getRowStatus());
            boolean isUpdated = Boolean.TRUE.equals(row.getIsUpdated()) || "U".equalsIgnoreCase(row.getRowStatus());

            String pgmId = row.getPgmId() != null ? row.getPgmId().trim() : "";

            if (isDeleted) {
                String delId = (row.getOrigPgmId() != null && !row.getOrigPgmId().isBlank()) ? row.getOrigPgmId().trim() : pgmId;
                if (!delId.isEmpty()) {
                    count += mapper.deleteSzx0ps(delId);
                }
            } else if (isNew) {
                if (pgmId.isEmpty()) {
                    throw new IllegalArgumentException("프로그램ID를 입력하세요.");
                }
                row.setPgmId(pgmId);
                count += mapper.insertSzx0ps(row);
            } else if (isUpdated) {
                if (pgmId.isEmpty()) {
                    throw new IllegalArgumentException("프로그램ID를 입력하세요.");
                }
                row.setPgmId(pgmId);
                if (row.getOrigPgmId() == null || row.getOrigPgmId().isBlank()) {
                    row.setOrigPgmId(pgmId);
                }
                count += mapper.updateSzx0ps(row);
            }
        }
        return count;
    }
}
