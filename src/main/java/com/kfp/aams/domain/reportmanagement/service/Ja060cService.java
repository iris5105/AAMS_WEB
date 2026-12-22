package com.kfp.aams.domain.reportmanagement.service;

import com.kfp.aams.domain.reportmanagement.dto.Ja060cDto;
import com.kfp.aams.domain.reportmanagement.dto.Ja060cPopupDto;
import com.kfp.aams.domain.reportmanagement.mapper.Ja060cMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * W_JA060C 분기 운용보고서 서비스
 */
@Service
@RequiredArgsConstructor
public class Ja060cService {

    private final Ja060cMapper mapper;

    @Transactional(readOnly = true)
    public List<Ja060cDto> getList(String corpGr, String fymd, String tymd) {
        return mapper.selectList(corpGr, fymd, tymd);
    }

    @Transactional
    public int saveAll(String corpGr, List<Ja060cDto> rows) {
        if (rows == null || rows.isEmpty()) return 0;
        int count = 0;
        for (Ja060cDto row : rows) {
            if (row == null) continue;
            if (row.isUpdated() || "U".equalsIgnoreCase(row.getRowStatus())) {
                row.setCorpGr(corpGr);
                count += mapper.updateRow(row);
            }
        }
        return count;
    }

    @Transactional(readOnly = true)
    public List<Ja060cPopupDto> getPopupSkt0gi(String corpGr, String fundCd, List<String> rawDates) {
        List<String> valid = (rawDates == null) ? Collections.emptyList()
                : rawDates.stream()
                .filter(d -> d != null && !d.isBlank())
                .map(text -> text.trim())
                .distinct()
                .collect(Collectors.toList());
        if (valid.isEmpty()) return Collections.emptyList();
        return mapper.selectPopupSkt0gi(corpGr, fundCd, valid);
    }
}
