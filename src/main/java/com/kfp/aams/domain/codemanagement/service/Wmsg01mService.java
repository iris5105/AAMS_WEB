package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.domain.codemanagement.dto.Wmsg01mDto;
import com.kfp.aams.domain.codemanagement.mapper.Wmsg01mMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class Wmsg01mService {
    private final Wmsg01mMapper mapper;

    public List<Wmsg01mDto> getList() {
        return mapper.selectList();
    }

    @Transactional
    public int save(List<Wmsg01mDto> rows) {
        if (rows == null || rows.isEmpty()) return 0;
        int count = 0;
        for (Wmsg01mDto row : rows) {
            if (row == null) continue;
            boolean isDeleted = Boolean.TRUE.equals(row.getIsDeleted()) || "D".equalsIgnoreCase(row.getRowStatus());
            boolean isNew = Boolean.TRUE.equals(row.getIsNew()) || "C".equalsIgnoreCase(row.getRowStatus());
            boolean isUpdated = Boolean.TRUE.equals(row.getIsUpdated()) || "U".equalsIgnoreCase(row.getRowStatus());

            String id = row.getId() != null ? row.getId().trim() : "";
            if (id.isEmpty()) {
                throw new IllegalArgumentException("메시지 ID를 입력하세요.");
            }
            row.setId(id);

            if (isDeleted) {
                count += mapper.deleteWmsg(id);
            } else if (isNew) {
                if (row.getIcon() == null) row.setIcon(1);
                if (row.getButton() == null) row.setButton(1);
                count += mapper.insertWmsg(row);
            } else if (isUpdated) {
                count += mapper.updateWmsg(row);
            }
        }
        return count;
    }
}
