package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.common.dto.DddwDto;
import com.kfp.aams.domain.systemmanagement.dto.FwErrorLogDto;
import com.kfp.aams.domain.systemmanagement.dto.FwLogView1Dto;
import com.kfp.aams.domain.systemmanagement.mapper.FwLogView1Mapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Blob;
import java.util.List;
import java.util.Map;

/**
 * FW_W_LOG_VIEW1 (기간별 프로그램 사용이력) 서비스
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FwLogView1Service {

    private static final String DEFAULT_SYS_ID = "SY";

    private final FwLogView1Mapper fwLogView1Mapper;

    /**
     * 기간별 프로그램 사용이력 목록 조회 (fw_w_log_view1::wue_retrieve)
     */
    public List<FwLogView1Dto> getLogList(String frDt, String toDt, String siteId,
                                          String useCd, String errYn, String findtext) {
        String normFrDt = normalizeYmd(frDt);
        String normToDt = normalizeYmd(toDt);
        if (normFrDt.isEmpty()) {
            throw new IllegalArgumentException("시작일자를 확인 하십시요.");
        }
        if (normToDt.isEmpty()) {
            throw new IllegalArgumentException("종료일자를 확인 하십시요.");
        }

        String siteParam = (siteId == null || siteId.trim().isEmpty()) ? "%" : siteId.trim();
        String useCdParam = (useCd == null || useCd.trim().isEmpty() || "%".equals(useCd.trim()))
                ? "%"
                : useCd.trim() + "%";
        String errYnParam = (errYn == null || errYn.trim().isEmpty()) ? "%" : errYn.trim();
        String findtextParam = (findtext == null || findtext.trim().isEmpty())
                ? "%"
                : "%" + findtext.trim() + "%";

        return fwLogView1Mapper.selectLogList(
                DEFAULT_SYS_ID,
                siteParam,
                normFrDt,
                normToDt,
                useCdParam,
                errYnParam,
                findtextParam
        );
    }

    /**
     * Event(use_cd) 드롭다운 목록 조회 (FW_TBCD, up_cd = 'sy1001000')
     */
    public List<DddwDto> getEventCodeList() {
        return fwLogView1Mapper.selectEventCodeList(DEFAULT_SYS_ID);
    }

    /**
     * 에러 상세 로그 조회 (fw_d_error_log)
     */
    public FwErrorLogDto getErrorLog(Long logSeq) {
        if (logSeq == null) {
            return null;
        }
        return fwLogView1Mapper.selectErrorLog(logSeq);
    }

    /**
     * 에러 첨부 이미지 바이너리 조회 (of_attachedfileopen 대응)
     */
    public byte[] getErrorImageBytes(Long logSeq) {
        if (logSeq == null) {
            return null;
        }
        Map<String, Object> row = fwLogView1Mapper.selectErrorImage(logSeq);
        if (row == null) {
            return null;
        }
        Object raw = row.get("ERRIMAGE");
        if (raw == null) {
            raw = row.get("errImage");
        }
        if (raw instanceof byte[] bytes) {
            return bytes;
        }
        if (raw instanceof Blob blob) {
            try {
                int len = (int) blob.length();
                return len > 0 ? blob.getBytes(1, len) : null;
            } catch (Exception e) {
                log.warn("Failed to read ERR_IMAGE blob for logSeq={}: {}", logSeq, e.getMessage());
                return null;
            }
        }
        return null;
    }

    private String normalizeYmd(String ymd) {
        if (ymd == null) {
            return "";
        }
        return ymd.replaceAll("[^0-9]", "");
    }
}
