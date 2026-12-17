package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.Wlog02tColumnLogDto;
import com.kfp.aams.domain.systemmanagement.dto.Wlog02tTableLogDto;
import com.kfp.aams.domain.systemmanagement.mapper.Wlog02tLogListMapper;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 테이블 LOG 조회(W_WLOG02T_LOG_LIST / 9316) 서비스
 */
@Service
@RequiredArgsConstructor
public class Wlog02tLogListService {

    private final Wlog02tLogListMapper mapper;

    public List<Wlog02tTableLogDto> getTableLogs(
            String fYmd,
            String tYmd,
            String logUserId,
            String logUserName,
            String logGbs,
            String tableId) {
        String cleanF = normalizeDigits(fYmd);
        String cleanT = normalizeDigits(tYmd);
        if (cleanF.length() != 8 || cleanT.length() != 8) {
            return Collections.emptyList();
        }

        List<String> gbList = parseLogGbList(logGbs);
        if (gbList.isEmpty()) {
            return Collections.emptyList();
        }

        String symdt = cleanF + "000000";
        String eymdt = cleanT + "245959";

        String cleanUserId = (logUserId == null || logUserId.isBlank() || "%".equals(logUserId.trim()))
                ? "%"
                : logUserId.trim();
        String cleanUserName = (logUserName == null || logUserName.isBlank() || "%".equals(logUserName.trim()) || "전체".equals(logUserName.trim()))
                ? "%"
                : logUserName.trim();
        if ("%".equals(cleanUserId)) {
            cleanUserName = "%";
        }

        String cleanTableId = (tableId == null || tableId.isBlank()) ? "%" : tableId.trim();

        return mapper.selectTableLogList(symdt, eymdt, cleanUserName, cleanUserId, gbList, cleanTableId);
    }

    public List<Wlog02tColumnLogDto> getColumnLogs(
            String corpGr,
            String logYmdt,
            String logUser,
            String logGb,
            String tableId,
            Long serialNo) {
        if (corpGr == null || logYmdt == null || logUser == null || logGb == null || tableId == null || serialNo == null) {
            return Collections.emptyList();
        }
        return mapper.selectColumnLogList(corpGr, logYmdt, logUser, logGb, tableId, serialNo);
    }

    private String normalizeDigits(String raw) {
        return raw == null ? "" : raw.replaceAll("[^0-9]", "");
    }

    private List<String> parseLogGbList(String raw) {
        List<String> list = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return list;
        }
        for (String token : raw.split(",")) {
            String t = token.trim().toUpperCase(Locale.ROOT);
            if ("I".equals(t) || "U".equals(t) || "D".equals(t)) {
                if (!list.contains(t)) {
                    list.add(t);
                }
            }
        }
        return list;
    }
}
