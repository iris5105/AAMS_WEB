package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.config.ErrorLogHelper.ErrorReport;
import com.kfp.aams.domain.systemmanagement.dto.FwWebErrHistDto;
import com.kfp.aams.domain.systemmanagement.dto.FwWebErrLogDto;
import com.kfp.aams.domain.systemmanagement.mapper.FwWebErrLogMapper;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class FwWebErrLogService {
    private static final Set<String> VALID_STATUSES = Set.of("NEW", "ING", "DONE", "IGNORE");

    private final FwWebErrLogMapper mapper;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordErrorSafely(ErrorReport report, int httpStatus, String errorCode, String errorMessage) {
        if (report == null || report.traceId() == null) return;
        try {
            FwWebErrLogDto dto = new FwWebErrLogDto();
            dto.setTraceId(truncate(report.traceId(), 32));
            dto.setHttpStatus(httpStatus);
            dto.setErrorCode(truncate(errorCode, 50));
            dto.setScreenId(truncate(report.screenId(), 100));
            dto.setRequestMethod(truncate(report.requestMethod(), 10));
            dto.setRequestUri(truncate(report.requestUri(), 500));
            dto.setUserId(truncate(report.userId(), 50));
            dto.setUserNm(truncate(report.userNm(), 100));
            dto.setClientIp(truncate(report.clientIp(), 50));
            dto.setCorpGr(truncate(report.corpGr(), 20));
            dto.setErrorClass(truncate(report.errorClass(), 200));
            dto.setErrorService(truncate(report.errorService(), 300));
            dto.setErrorMessage(truncate(errorMessage, 2000));
            dto.setRequestParams(report.requestParams());
            dto.setDetailReport(report.detailReport());
            mapper.insertErrorLog(dto);
            recordHistorySafely(dto.getTraceId(), "NEW", null, "오류 자동 접수");
        } catch (Exception e) {
            log.warn("Failed to persist web error log [{}]: {}", report.traceId(), e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public List<FwWebErrLogDto> getErrorList(String frDt, String toDt, String procStatus, String keyword) {
        String normFr = normalizeYmd(frDt);
        String normTo = normalizeYmd(toDt);
        if (normFr.isEmpty() || normTo.isEmpty()) {
            throw new IllegalArgumentException("조회 기간을 확인하세요.");
        }
        String status = (procStatus == null || procStatus.isBlank() || "%".equals(procStatus.trim()))
                ? null
                : procStatus.trim().toUpperCase();
        String kw = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        return mapper.selectErrorList(normFr, normTo, status, kw);
    }

    @Transactional(readOnly = true)
    public FwWebErrLogDto getErrorDetail(String traceId) {
        if (traceId == null || traceId.isBlank()) return null;
        return mapper.selectErrorDetail(traceId.trim());
    }

    @Transactional(readOnly = true)
    public String getAdminUserNm(String userId) {
        if (userId == null || userId.isBlank()) return "";
        String userNm = mapper.selectAdminUserNm(userId.trim());
        return userNm != null ? userNm : "";
    }

    @Transactional(readOnly = true)
    public List<FwWebErrHistDto> getErrorHistory(String traceId) {
        if (traceId == null || traceId.isBlank()) return List.of();
        return mapper.selectErrorHistory(traceId.trim());
    }

    @Transactional
    public int saveProcStatus(String procUserId, List<FwWebErrLogDto> rows) {
        if (rows == null || rows.isEmpty()) return 0;
        int count = 0;
        for (FwWebErrLogDto row : rows) {
            if (row == null || row.getTraceId() == null || row.getTraceId().isBlank()) continue;
            String status = row.getProcStatus() != null ? row.getProcStatus().trim().toUpperCase() : "NEW";
            if (!VALID_STATUSES.contains(status)) {
                throw new IllegalArgumentException("유효하지 않은 처리상태입니다: " + status);
            }
            String traceId = row.getTraceId().trim();
            String safeUserId = truncate(procUserId, 50);
            String safeMemo = truncate(row.getProcMemo(), 2000);
            int updated = mapper.updateProcStatus(traceId, status, safeUserId, safeMemo);
            if (updated > 0) {
                FwWebErrHistDto hist = new FwWebErrHistDto();
                hist.setTraceId(traceId);
                hist.setProcStatus(status);
                hist.setProcUserId(safeUserId);
                hist.setProcMemo(safeMemo);
                mapper.insertErrorHist(hist);
            }
            count += updated;
        }
        return count;
    }

    private void recordHistorySafely(String traceId, String status, String userId, String memo) {
        try {
            FwWebErrHistDto hist = new FwWebErrHistDto();
            hist.setTraceId(traceId);
            hist.setProcStatus(status);
            hist.setProcUserId(truncate(userId, 50));
            hist.setProcMemo(truncate(memo, 2000));
            mapper.insertErrorHist(hist);
        } catch (Exception e) {
            log.debug("Failed to persist web error history [{}]: {}", traceId, e.getMessage());
        }
    }

    private String normalizeYmd(String val) {
        if (val == null) return "";
        String digits = val.replaceAll("[^0-9]", "");
        return digits.length() == 8 ? digits : "";
    }

    private String truncate(String s, int maxLen) {
        if (s == null) return null;
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }
}
