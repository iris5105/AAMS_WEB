package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.FwPgmLogsDto;
import com.kfp.aams.domain.systemmanagement.mapper.FwPgmLogsMapper;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FwPgmLogsService {

    private final FwPgmLogsMapper fwPgmLogsMapper;

    public Map<String, Object> searchAll(String frDt, String toDt, String siteId) {
        String cleanFr = normalizeYmd(frDt);
        String cleanTo = normalizeYmd(toDt);
        String cleanSiteId = (siteId == null) ? "" : siteId.trim();

        Map<String, Object> result = new LinkedHashMap<>();
        if (cleanFr.length() != 8 || cleanTo.length() != 8) {
            result.put("tab1", Collections.emptyList());
            result.put("tab2", Collections.emptyList());
            result.put("tab3", Collections.emptyList());
            return result;
        }

        List<FwPgmLogsDto> tab1 = fwPgmLogsMapper.selectPeriodStats(cleanFr, cleanTo, cleanSiteId);
        result.put("tab1", tab1 != null ? tab1 : Collections.emptyList());
        if (tab1 != null && !tab1.isEmpty()) {
            result.put("tab2", fwPgmLogsMapper.selectDailyStats(cleanFr, cleanTo, cleanSiteId));
            result.put("tab3", fwPgmLogsMapper.selectPeriodList(cleanFr, cleanTo, cleanSiteId));
        } else {
            result.put("tab2", Collections.emptyList());
            result.put("tab3", Collections.emptyList());
        }
        return result;
    }

    private String normalizeYmd(String ymd) {
        return ymd == null ? "" : ymd.replaceAll("[^0-9]", "");
    }
}
