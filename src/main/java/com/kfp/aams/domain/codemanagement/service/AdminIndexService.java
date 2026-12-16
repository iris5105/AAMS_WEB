package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.domain.codemanagement.dto.AdminIndexDto;
import com.kfp.aams.domain.codemanagement.mapper.AdminIndexMapper;
import com.kfp.aams.domain.codemanagement.mapper.AdminTableMapper;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminIndexService {
    private final AdminIndexMapper mapper;
    private final AdminTableMapper adminTableMapper;

    public String getCurrentUser() {
        String user = adminTableMapper.selectCurrentUser();
        return user != null ? user.trim().toUpperCase(Locale.ROOT) : "";
    }

    public List<AdminIndexDto> getIndexList(String tableName) {
        String tbl = (tableName == null || tableName.isBlank()) ? "%" : tableName.trim().toUpperCase(Locale.ROOT);
        if (!tbl.contains("%")) {
            tbl = "%" + tbl + "%";
        }
        return mapper.selectIndexList(tbl);
    }
}
