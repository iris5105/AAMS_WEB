package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.FwNoticeCheckDocuDto;
import com.kfp.aams.domain.systemmanagement.dto.FwNoticeCheckUserDto;
import com.kfp.aams.domain.systemmanagement.dto.FwNoticeConfigDto;
import com.kfp.aams.domain.systemmanagement.mapper.FwNoticeCheckMapper;
import com.kfp.aams.security.UserPrincipal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 공지사항 확인내역(FW_W_NOTICE_CHECK: 9502/9504/9506) 서비스
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FwNoticeCheckService {

    private static final String DEFAULT_SYS_ID = "SY";
    private static final DateTimeFormatter COMPACT_YMD = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final FwNoticeCheckMapper mapper;

    public record NoticeCheckContext(
            String pgmNo,
            String pgmGo,
            String parameter1,
            String boardNo,
            String fullpgm2,
            boolean isAams
    ) {}

    public NoticeCheckContext resolveContext(String pgmNo, String pgmGo, String requestedBoardNo, UserPrincipal principal) {
        String cleanPgmNo = trimToEmpty(pgmNo);
        String cleanPgmGo = trimToEmpty(pgmGo);
        String parameter1 = "";
        String fullpgm2 = "";

        if (!cleanPgmNo.isEmpty()) {
            try {
                Map<String, Object> meta = mapper.selectProgramMeta(cleanPgmNo);
                if (meta != null) {
                    parameter1 = getMapString(meta, "PARAMETER1", "parameter1");
                    fullpgm2 = getMapString(meta, "FULLPGM2", "fullpgm2");
                    if (cleanPgmGo.isEmpty()) {
                        cleanPgmGo = getMapString(meta, "PGMGO", "pgmGo");
                    }
                }
            } catch (Exception e) {
                log.warn("[FwNoticeCheckService] Failed to query FW_PGM_MST for pgmNo={}: {}", cleanPgmNo, e.getMessage());
            }
        }

        if (parameter1.isEmpty()) {
            if ("00025".equals(cleanPgmNo) || "9502".equals(cleanPgmGo)) {
                parameter1 = "01";
            } else if ("00026".equals(cleanPgmNo) || "9504".equals(cleanPgmGo)) {
                parameter1 = "02";
            } else if ("00851".equals(cleanPgmNo) || "9506".equals(cleanPgmGo)) {
                parameter1 = "11";
            }
        }

        String boardNo = trimToEmpty(requestedBoardNo);
        if (boardNo.isEmpty()) {
            boardNo = switch (parameter1) {
                case "01" -> "0000001";
                case "02" -> "0000002";
                case "03" -> "0000003";
                case "11" -> "0000011";
                default -> "0000001";
            };
        } else if (parameter1.isEmpty()) {
            if ("0000001".equals(boardNo)) parameter1 = "01";
            else if ("0000002".equals(boardNo)) parameter1 = "02";
            else if ("0000003".equals(boardNo)) parameter1 = "03";
            else if ("0000011".equals(boardNo)) parameter1 = "11";
        }

        if (fullpgm2.isEmpty()) {
            fullpgm2 = switch (boardNo) {
                case "0000002" -> "사무관리 > 시스템관리 > 일정 및 공지관리 > 9504 회사별공지 확인내역 [FW_W_NOTICE_CHECK]";
                case "0000011" -> "사무관리 > 시스템관리 > 일정 및 공지관리 > 9506 IT개선사항 확인내역(현업) [FW_W_NOTICE_CHECK]";
                default -> "사무관리 > 시스템관리 > 일정 및 공지관리 > 9502 전체공지 확인내역 [FW_W_NOTICE_CHECK]";
            };
        }

        return new NoticeCheckContext(cleanPgmNo, cleanPgmGo, parameter1, boardNo, fullpgm2, isAams(principal));
    }

    public Map<String, Object> getInitData(String pgmNo, String pgmGo, String boardNo, UserPrincipal principal) {
        NoticeCheckContext ctx = resolveContext(pgmNo, pgmGo, boardNo, principal);
        List<FwNoticeConfigDto> boards = mapper.selectBoardList(DEFAULT_SYS_ID);
        FwNoticeConfigDto currentBoard = mapper.selectBoardInfo(DEFAULT_SYS_ID, ctx.boardNo());
        LocalDate today = LocalDate.now();

        boolean boardExists = (currentBoard != null);
        String makeLogYn = currentBoard != null
                ? ("Y".equalsIgnoreCase(trimToEmpty(currentBoard.getMakeLogYn())) ? "Y" : "N")
                : "";

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sysId", DEFAULT_SYS_ID);
        result.put("boardNo", ctx.boardNo());
        result.put("parameter1", ctx.parameter1());
        result.put("isAams", ctx.isAams());
        result.put("boardExists", boardExists);
        result.put("makeLogYn", makeLogYn);
        result.put("boards", boards != null ? boards : Collections.emptyList());
        result.put("defaultFYmd", today.minusDays(365).toString());
        result.put("defaultTYmd", today.plusDays(365).toString());
        return result;
    }

    public List<FwNoticeCheckDocuDto> getDocuList(
            String boardNo,
            String parameter1,
            String fYmd,
            String tYmd,
            String docuTitle,
            UserPrincipal principal) {
        String cleanBoardNo = trimToEmpty(boardNo);
        if (cleanBoardNo.isEmpty()) {
            throw new IllegalArgumentException("보드 종류가 필요합니다.");
        }
        String corpGrLike = resolveCorpGrLike(cleanBoardNo, parameter1, principal);
        String cleanFYmd = normalizeCompactYmd(fYmd, LocalDate.now().minusDays(365));
        String cleanTYmd = normalizeCompactYmd(tYmd, LocalDate.now().plusDays(365));
        if (cleanFYmd.compareTo(cleanTYmd) > 0) {
            String tmp = cleanFYmd;
            cleanFYmd = cleanTYmd;
            cleanTYmd = tmp;
        }
        String cleanTitle = trimToEmpty(docuTitle);
        String titleLike = cleanTitle.isEmpty() ? "%" : ("%" + cleanTitle + "%");

        List<FwNoticeCheckDocuDto> list = mapper.selectDocuList(
                DEFAULT_SYS_ID, corpGrLike, cleanBoardNo, cleanFYmd, cleanTYmd, titleLike);
        return list != null ? list : Collections.emptyList();
    }

    public Map<String, Object> getCheckDetail(
            String sysId,
            String boardNo,
            String parameter1,
            Long docuNo,
            UserPrincipal principal) {
        String cleanSysId = trimToEmpty(sysId).isEmpty() ? DEFAULT_SYS_ID : sysId.trim();
        String cleanBoardNo = trimToEmpty(boardNo);
        if (cleanBoardNo.isEmpty() || docuNo == null) {
            throw new IllegalArgumentException("공지사항 조회 정보가 누락되었습니다.");
        }
        String corpGrLike = resolveCorpGrLike(cleanBoardNo, parameter1, principal);

        List<FwNoticeCheckUserDto> readers = mapper.selectReaderList(cleanSysId, corpGrLike, cleanBoardNo, docuNo);
        List<FwNoticeCheckUserDto> unread = mapper.selectUnreadList(cleanSysId, corpGrLike, cleanBoardNo, docuNo);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("readers", readers != null ? readers : Collections.emptyList());
        res.put("unread", unread != null ? unread : Collections.emptyList());
        return res;
    }

    /**
     * PB fw_w_notice_check.wue_retrieve:
     * CASE '01','03','11': is_corp_gr = iif(gaa.aams, '%', gaa.corp_gr)
     * CASE '02':           is_corp_gr = iif(gaa.aams, '2200', gaa.corp_gr) -> 사용자 소속 corp_gr
     */
    private String resolveCorpGrLike(String boardNo, String parameter1, UserPrincipal principal) {
        String p1 = trimToEmpty(parameter1);
        if (p1.isEmpty()) {
            if ("0000001".equals(boardNo)) p1 = "01";
            else if ("0000002".equals(boardNo)) p1 = "02";
            else if ("0000003".equals(boardNo)) p1 = "03";
            else if ("0000011".equals(boardNo)) p1 = "11";
        }
        if (("01".equals(p1) || "03".equals(p1) || "11".equals(p1)) && isAams(principal)) {
            return "%";
        }
        if (principal == null || trimToEmpty(principal.getCorpGr()).isEmpty()) {
            throw new AccessDeniedException("사용자의 회사그룹(corpGr) 정보가 필요합니다.");
        }
        return principal.getCorpGr().trim();
    }

    private boolean isAams(UserPrincipal principal) {
        if (principal == null) return false;
        return "Y".equalsIgnoreCase(trimToEmpty(principal.getAdminYn()))
                || "2200".equals(trimToEmpty(principal.getCorpGr()));
    }

    private String normalizeCompactYmd(String raw, LocalDate fallback) {
        String digits = trimToEmpty(raw).replaceAll("[^0-9]", "");
        if (digits.length() >= 8) {
            return digits.substring(0, 8);
        }
        return fallback.format(COMPACT_YMD);
    }

    private String trimToEmpty(String v) {
        return v == null ? "" : v.trim();
    }

    private String getMapString(Map<String, Object> map, String upperKey, String lowerKey) {
        if (map == null) return "";
        Object val = map.get(upperKey);
        if (val == null) val = map.get(lowerKey);
        return val == null ? "" : String.valueOf(val).trim();
    }
}
