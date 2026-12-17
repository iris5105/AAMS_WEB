package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.FwNoticeAttachDto;
import com.kfp.aams.domain.systemmanagement.dto.FwNoticeConfigDto;
import com.kfp.aams.domain.systemmanagement.dto.FwNoticeDocuDto;
import com.kfp.aams.domain.systemmanagement.mapper.FwNoticeMapper;
import com.kfp.aams.security.UserPrincipal;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * 공지사항 등록(FW_W_NOTICE: 9501 전체공지등록 / 9503 회사별공지등록 / 9505 IT개선사항) 서비스
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FwNoticeService {

    private static final String DEFAULT_SYS_ID = "SY";
    private static final int DEFAULT_MAX_FILE_SIZE_MB = 10;
    private static final DateTimeFormatter COMPACT_YMD = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter COMPACT_DTM = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final FwNoticeMapper mapper;

    @Value("${app.notice.upload-dir:./TEMP/notice}")
    private String uploadDirConfig;

    public record NoticeContext(
            String pgmNo,
            String pgmGo,
            String pgmNm,
            String parameter1,
            String boardNo,
            String fullpgm2,
            boolean isAams,
            boolean manageData,
            String defaultMembType
    ) {}

    public record DownloadFileData(
            String fileName,
            byte[] content
    ) {}

    public NoticeContext resolveContext(String pgmNo, String pgmGo, String requestedBoardNo, UserPrincipal principal) {
        String cleanPgmNo = trimToEmpty(pgmNo);
        String cleanPgmGo = trimToEmpty(pgmGo);
        String parameter1 = "";
        String pgmNm = "";
        String fullpgm2 = "";

        if (!cleanPgmNo.isEmpty()) {
            try {
                Map<String, Object> meta = mapper.selectProgramNoticeMeta(cleanPgmNo);
                if (meta != null) {
                    parameter1 = getMapString(meta, "PARAMETER1", "parameter1");
                    pgmNm = getMapString(meta, "PGMNM", "pgmNm");
                    fullpgm2 = getMapString(meta, "FULLPGM2", "fullpgm2");
                    if (cleanPgmGo.isEmpty()) {
                        cleanPgmGo = getMapString(meta, "PGMGO", "pgmGo");
                    }
                }
            } catch (Exception e) {
                log.warn("[FwNoticeService] Failed to query FW_PGM_MST meta for pgmNo={}: {}", cleanPgmNo, e.getMessage());
            }
        }

        if (parameter1.isEmpty()) {
            if ("00023".equals(cleanPgmNo) || "9501".equals(cleanPgmGo)) {
                parameter1 = "01";
            } else if ("00024".equals(cleanPgmNo) || "9503".equals(cleanPgmGo)) {
                parameter1 = "02";
            } else if ("00850".equals(cleanPgmNo) || "9505".equals(cleanPgmGo)) {
                parameter1 = "11";
            }
        }

        String boardNo = trimToEmpty(requestedBoardNo);
        if (boardNo.isEmpty()) {
            boardNo = switch (parameter1) {
                case "01" -> "0000001";
                case "02" -> "0000002";
                case "11" -> "0000011";
                default -> "0000001";
            };
        } else if (parameter1.isEmpty()) {
            if ("0000001".equals(boardNo)) parameter1 = "01";
            else if ("0000002".equals(boardNo)) parameter1 = "02";
            else if ("0000011".equals(boardNo)) parameter1 = "11";
        }

        if (fullpgm2.isEmpty()) {
            fullpgm2 = switch (boardNo) {
                case "0000002" -> "사무관리 > 시스템관리 > 일정 및 공지관리 > 9503 회사별공지등록 [FW_W_NOTICE]";
                case "0000011" -> "사무관리 > 시스템관리 > 일정 및 공지관리 > 9505 IT개선사항 [FW_W_NOTICE]";
                default -> "사무관리 > 시스템관리 > 일정 및 공지관리 > 9501 전체공지등록 [FW_W_NOTICE]";
            };
        }
        if (pgmNm.isEmpty()) {
            pgmNm = switch (boardNo) {
                case "0000002" -> "회사별공지등록";
                case "0000011" -> "IT개선사항";
                default -> "전체공지등록";
            };
        }

        boolean aams = isAams(principal);
        // PB wue_lastinst: CASE '01' IF NOT gaa.aams THEN ib_managedata = FALSE
        boolean manageData = !"0000001".equals(boardNo) || aams;
        String defaultMembType = switch (parameter1) {
            case "02", "03" -> "part";
            case "11" -> "itchk";
            default -> "all";
        };

        return new NoticeContext(cleanPgmNo, cleanPgmGo, pgmNm, parameter1, boardNo, fullpgm2, aams, manageData, defaultMembType);
    }

    public Map<String, Object> getInitData(String pgmNo, String pgmGo, String boardNo, UserPrincipal principal) {
        NoticeContext ctx = resolveContext(pgmNo, pgmGo, boardNo, principal);
        List<FwNoticeConfigDto> boards = mapper.selectBoardList(DEFAULT_SYS_ID);
        FwNoticeConfigDto currentBoard = mapper.selectBoardInfo(DEFAULT_SYS_ID, ctx.boardNo());
        List<Map<String, Object>> errTypes = loadErrTypes();

        LocalDate today = LocalDate.now();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sysId", DEFAULT_SYS_ID);
        result.put("boardNo", ctx.boardNo());
        result.put("parameter1", ctx.parameter1());
        result.put("defaultMembType", ctx.defaultMembType());
        result.put("isAams", ctx.isAams());
        result.put("manageData", ctx.manageData());
        result.put("userId", principal != null ? trimToEmpty(principal.getUserId()) : "");
        result.put("userNm", principal != null ? trimToEmpty(principal.getUserNm()) : "");
        result.put("corpGr", principal != null ? trimToEmpty(principal.getCorpGr()) : "");
        result.put("maxFileSize", resolveMaxFileSizeMb(currentBoard));
        result.put("boardInfo", currentBoard);
        result.put("boards", boards != null ? boards : Collections.emptyList());
        result.put("errTypes", errTypes);
        result.put("defaultFYmd", today.minusDays(365).toString());
        result.put("defaultTYmd", today.plusDays(365).toString());
        return result;
    }

    public List<FwNoticeDocuDto> getList(
            String boardNo,
            String fYmd,
            String tYmd,
            String docuTitle,
            UserPrincipal principal) {
        String cleanBoardNo = trimToEmpty(boardNo);
        if (cleanBoardNo.isEmpty()) {
            throw new IllegalArgumentException("보드 종류가 필요합니다.");
        }
        String corpGrLike = resolveRetrieveCorpGrLike(cleanBoardNo, principal);
        String cleanFYmd = normalizeCompactYmd(fYmd, LocalDate.now().minusDays(365));
        String cleanTYmd = normalizeCompactYmd(tYmd, LocalDate.now().plusDays(365));
        if (cleanFYmd.compareTo(cleanTYmd) > 0) {
            String tmp = cleanFYmd;
            cleanFYmd = cleanTYmd;
            cleanTYmd = tmp;
        }
        String cleanTitle = trimToEmpty(docuTitle);
        String titleLike = cleanTitle.isEmpty() ? "%" : ("%" + cleanTitle + "%");

        List<FwNoticeDocuDto> list = mapper.selectDocuList(
                DEFAULT_SYS_ID, corpGrLike, cleanBoardNo, cleanFYmd, cleanTYmd, titleLike);
        return list != null ? list : Collections.emptyList();
    }

    public Map<String, Object> getDocumentDetail(
            String sysId,
            String corpGr,
            String boardNo,
            Long docuNo,
            UserPrincipal principal) {
        String cleanSysId = defaultSysId(sysId);
        String cleanCorpGr = trimToEmpty(corpGr);
        String cleanBoardNo = trimToEmpty(boardNo);
        if (cleanCorpGr.isEmpty() || cleanBoardNo.isEmpty() || docuNo == null) {
            throw new IllegalArgumentException("문서 조회 키가 누락되었습니다.");
        }
        assertReadable(cleanBoardNo, cleanCorpGr, principal);

        String content = mapper.selectDocuContent(cleanSysId, cleanCorpGr, cleanBoardNo, docuNo);
        List<FwNoticeAttachDto> attachments = mapper.selectAttachList(cleanSysId, cleanCorpGr, cleanBoardNo, docuNo);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("docuContent", content != null ? content : "");
        res.put("attachments", attachments != null ? attachments : Collections.emptyList());
        return res;
    }

    @Transactional
    public Map<String, Object> saveDocu(FwNoticeDocuDto dto, UserPrincipal principal) {
        if (dto == null) {
            throw new IllegalArgumentException("저장할 문서 데이터가 없습니다.");
        }
        String userId = requireUserId(principal);
        String userCorpGr = requireUserCorpGr(principal);
        String userNm = principal != null && !trimToEmpty(principal.getUserNm()).isEmpty()
                ? principal.getUserNm().trim()
                : userId;

        String sysId = defaultSysId(dto.getSysId());
        String boardNo = trimToEmpty(dto.getBoardNo());
        if (boardNo.isEmpty()) {
            throw new IllegalArgumentException("보드 종류가 필요합니다.");
        }
        assertWritableBoard(boardNo, principal);

        String title = trimToEmpty(dto.getDocuTitle());
        if (title.isEmpty()) {
            throw new IllegalArgumentException("타이틀을 입력하세요.");
        }

        String content = dto.getDocuContent() == null ? "" : dto.getDocuContent();
        if (isContentEffectivelyEmpty(content)) {
            throw new IllegalArgumentException("문서 내용을 입력하세요.");
        }

        String startDtm = normalizeStartDtm(dto.getStartDtm());
        String endDtm = normalizeEndDtm(dto.getEndDtm());
        if (endDtm != null && startDtm.substring(0, 8).compareTo(endDtm.substring(0, 8)) > 0) {
            throw new IllegalArgumentException("게시 종료일은 게시 시작일보다 빠를 수 없습니다.");
        }

        boolean isNew = Boolean.TRUE.equals(dto.getIsNew())
                || "C".equalsIgnoreCase(trimToEmpty(dto.getRowStatus()))
                || dto.getDocuNo() == null;

        String targetCorpGr;
        Long savedDocuNo;

        dto.setSysId(sysId);
        dto.setBoardNo(boardNo);
        dto.setDocuTitle(title);
        dto.setDocuContent(content);
        dto.setStartDtm(startDtm);
        dto.setEndDtm(endDtm);
        dto.setMembType(normalizeMembType(dto.getMembType(), boardNo));
        dto.setHoldYn("Y".equalsIgnoreCase(trimToEmpty(dto.getHoldYn())) ? "Y" : "N");
        dto.setOntopYn("Y".equalsIgnoreCase(trimToEmpty(dto.getOntopYn())) ? "Y" : "N");
        dto.setErrType("itchk".equals(dto.getMembType()) ? trimToEmpty(dto.getErrType()) : "");
        dto.setRoleNo(trimToEmpty(dto.getRoleNo()));
        dto.setLinkedPgmNo(trimToEmpty(dto.getLinkedPgmNo()));

        if (isNew) {
            targetCorpGr = userCorpGr;
            savedDocuNo = mapper.selectNextDocuNo(sysId, boardNo);
            if (savedDocuNo == null || savedDocuNo <= 0) {
                savedDocuNo = 1L;
            }
            dto.setCorpGr(targetCorpGr);
            dto.setDocuNo(savedDocuNo);
            dto.setTreeLevel(dto.getTreeLevel() == null ? 0 : dto.getTreeLevel());
            dto.setWriterName(trimToEmpty(dto.getWriterName()).isEmpty() ? userNm : dto.getWriterName().trim());
            dto.setRegId(userId);
            mapper.insertDocu(dto);
        } else {
            targetCorpGr = trimToEmpty(dto.getCorpGr()).isEmpty() ? userCorpGr : dto.getCorpGr().trim();
            assertCorpScopeForWrite(boardNo, targetCorpGr, principal);
            savedDocuNo = dto.getDocuNo();

            FwNoticeDocuDto existing = mapper.selectDocuKeyInfo(sysId, targetCorpGr, boardNo, savedDocuNo);
            if (existing == null) {
                throw new IllegalArgumentException("수정할 공지사항 문서를 찾을 수 없습니다.");
            }
            // IT개선사항(0000011): 비관리자는 본인 글만 수정 가능
            if ("0000011".equals(boardNo) && !isAams(principal)) {
                String ownerId = trimToEmpty(existing.getRegId());
                if (!ownerId.isEmpty() && !ownerId.equalsIgnoreCase(userId)) {
                    throw new AccessDeniedException("본인이 작성한 글만 수정할 수 있습니다.");
                }
            }
            dto.setCorpGr(targetCorpGr);
            dto.setUpdId(userId);
            mapper.updateDocu(dto);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("sysId", sysId);
        res.put("corpGr", targetCorpGr);
        res.put("boardNo", boardNo);
        res.put("docuNo", savedDocuNo);
        res.put("message", "저장되었습니다.");
        return res;
    }

    @Transactional
    public Map<String, Object> deleteDocu(
            String sysId,
            String corpGr,
            String boardNo,
            Long docuNo,
            UserPrincipal principal) {
        String userId = requireUserId(principal);
        String cleanSysId = defaultSysId(sysId);
        String cleanCorpGr = trimToEmpty(corpGr);
        String cleanBoardNo = trimToEmpty(boardNo);
        if (cleanCorpGr.isEmpty() || cleanBoardNo.isEmpty() || docuNo == null) {
            throw new IllegalArgumentException("삭제할 공지사항 정보가 누락되었습니다.");
        }
        assertWritableBoard(cleanBoardNo, principal);
        assertCorpScopeForWrite(cleanBoardNo, cleanCorpGr, principal);

        FwNoticeDocuDto existing = mapper.selectDocuKeyInfo(cleanSysId, cleanCorpGr, cleanBoardNo, docuNo);
        if (existing == null) {
            throw new IllegalArgumentException("삭제할 공지사항 문서를 찾을 수 없습니다.");
        }
        // PB wue_lastinst 주석: board_no='0000011' (IT개선사항) 본인글만 삭제 가능 (관리자/AAMS 제외)
        if ("0000011".equals(cleanBoardNo) && !isAams(principal)) {
            String ownerId = trimToEmpty(existing.getRegId());
            if (!ownerId.equalsIgnoreCase(userId)) {
                throw new AccessDeniedException("본인이 작성한 글만 삭제할 수 있습니다.");
            }
        }

        // 1. 첨부파일 디스크 파일 정리 및 DB 삭제 (PB of_attachdeleteall)
        List<FwNoticeAttachDto> attaches = mapper.selectAttachList(cleanSysId, cleanCorpGr, cleanBoardNo, docuNo);
        if (attaches != null) {
            for (FwNoticeAttachDto attach : attaches) {
                deletePhysicalFileQuietly(attach);
            }
        }
        mapper.deleteAttachAll(cleanSysId, cleanCorpGr, cleanBoardNo, docuNo);

        // 2. 읽음 로그 삭제 (PB dw_list::updateend)
        mapper.deleteDocuLog(cleanSysId, cleanCorpGr, cleanBoardNo, docuNo);

        // 3. 문서 삭제
        int deleted = mapper.deleteDocu(cleanSysId, cleanCorpGr, cleanBoardNo, docuNo);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("deletedCount", deleted);
        res.put("message", "삭제되었습니다.");
        return res;
    }

    public List<FwNoticeAttachDto> getAttachments(
            String sysId,
            String corpGr,
            String boardNo,
            Long docuNo,
            UserPrincipal principal) {
        String cleanSysId = defaultSysId(sysId);
        String cleanCorpGr = trimToEmpty(corpGr);
        String cleanBoardNo = trimToEmpty(boardNo);
        if (cleanCorpGr.isEmpty() || cleanBoardNo.isEmpty() || docuNo == null) {
            return Collections.emptyList();
        }
        assertReadable(cleanBoardNo, cleanCorpGr, principal);
        List<FwNoticeAttachDto> list = mapper.selectAttachList(cleanSysId, cleanCorpGr, cleanBoardNo, docuNo);
        return list != null ? list : Collections.emptyList();
    }

    @Transactional
    public Map<String, Object> uploadAttachments(
            String sysId,
            String corpGr,
            String boardNo,
            Long docuNo,
            MultipartFile[] files,
            UserPrincipal principal) {
        String userId = requireUserId(principal);
        String cleanSysId = defaultSysId(sysId);
        String cleanBoardNo = trimToEmpty(boardNo);
        String cleanCorpGr = trimToEmpty(corpGr);
        if (cleanCorpGr.isEmpty() || cleanBoardNo.isEmpty() || docuNo == null) {
            throw new IllegalArgumentException("첨부파일을 연결할 문서가 먼저 저장되어 있어야 합니다.");
        }
        if (files == null || files.length == 0) {
            throw new IllegalArgumentException("업로드할 파일을 선택하세요.");
        }

        assertWritableBoard(cleanBoardNo, principal);
        assertCorpScopeForWrite(cleanBoardNo, cleanCorpGr, principal);

        FwNoticeDocuDto existing = mapper.selectDocuKeyInfo(cleanSysId, cleanCorpGr, cleanBoardNo, docuNo);
        if (existing == null) {
            throw new IllegalArgumentException("연결할 공지사항 문서를 찾을 수 없습니다.");
        }
        if ("0000011".equals(cleanBoardNo) && !isAams(principal)) {
            String ownerId = trimToEmpty(existing.getRegId());
            if (!ownerId.isEmpty() && !ownerId.equalsIgnoreCase(userId)) {
                throw new AccessDeniedException("본인이 작성한 글에만 첨부파일을 추가할 수 있습니다.");
            }
        }

        FwNoticeConfigDto boardInfo = mapper.selectBoardInfo(cleanSysId, cleanBoardNo);
        int maxMb = resolveMaxFileSizeMb(boardInfo);
        long maxBytes = maxMb * 1024L * 1024L;

        int nextSeq = mapper.selectNextAttachSeq(cleanSysId, cleanCorpGr, cleanBoardNo, docuNo);
        if (nextSeq <= 0) nextSeq = 1;

        LocalDateTime now = LocalDateTime.now();
        String datePart = now.format(COMPACT_YMD);
        String dtmPart = now.format(COMPACT_DTM);
        String safeBoardPart = sanitizePathToken(cleanBoardNo);
        String safeCorpUserPart = sanitizePathToken(cleanCorpGr + userId);
        String serverPath = "/notice/" + safeBoardPart + "-" + datePart + "-" + safeCorpUserPart;

        Path rootDir = resolveUploadRoot();
        Path targetDir = resolveSafeSubPath(rootDir, serverPath);

        List<FwNoticeAttachDto> uploaded = new ArrayList<>();
        try {
            Files.createDirectories(targetDir);

            for (MultipartFile mf : files) {
                if (mf == null || mf.isEmpty()) {
                    String emptyName = mf != null ? sanitizeOriginalFilename(mf.getOriginalFilename()) : "";
                    throw new IllegalArgumentException("파일크기가 0인 파일은 업로드할 수 없습니다." + (emptyName.isEmpty() ? "" : (" (" + emptyName + ")")));
                }
                String orgFileName = sanitizeOriginalFilename(mf.getOriginalFilename());
                if (orgFileName.isEmpty()) {
                    throw new IllegalArgumentException("유효한 파일명이 아닙니다.");
                }
                long fileSize = mf.getSize();
                if (fileSize > maxBytes) {
                    throw new IllegalArgumentException("최대 업로드 가능 사이즈는 " + maxMb + "MB 입니다. (" + orgFileName + ")");
                }

                int attachSeq = nextSeq++;
                String modFileName = dtmPart + "-" + safeCorpUserPart + "-" + attachSeq;
                Path targetFile = targetDir.resolve(modFileName).normalize();
                if (!targetFile.startsWith(rootDir)) {
                    throw new IllegalArgumentException("허용되지 않은 파일 저장 경로입니다.");
                }

                try (InputStream in = mf.getInputStream()) {
                    Files.copy(in, targetFile);
                }

                FwNoticeAttachDto attachDto = FwNoticeAttachDto.builder()
                        .sysId(cleanSysId)
                        .corpGr(cleanCorpGr)
                        .boardNo(cleanBoardNo)
                        .docuNo(docuNo)
                        .attachSeq(attachSeq)
                        .orgFileName(orgFileName)
                        .modFileName(modFileName)
                        .clientPath(orgFileName)
                        .serverPath(serverPath)
                        .fileSize(fileSize)
                        .regId(userId)
                        .compression("0")
                        .build();
                mapper.insertAttach(attachDto);
                uploaded.add(attachDto);
            }
        } catch (IOException ioe) {
            log.error("[FwNoticeService] File upload failed for boardNo={}, docuNo={}", cleanBoardNo, docuNo, ioe);
            throw new IllegalStateException("첨부파일 저장 중 오류가 발생했습니다.");
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("uploadedCount", uploaded.size());
        res.put("attachments", mapper.selectAttachList(cleanSysId, cleanCorpGr, cleanBoardNo, docuNo));
        res.put("message", uploaded.size() + "건의 첨부파일이 업로드되었습니다.");
        return res;
    }

    public DownloadFileData loadAttachmentForDownload(
            String sysId,
            String corpGr,
            String boardNo,
            Long docuNo,
            Integer attachSeq,
            UserPrincipal principal) {
        String cleanSysId = defaultSysId(sysId);
        String cleanCorpGr = trimToEmpty(corpGr);
        String cleanBoardNo = trimToEmpty(boardNo);
        if (cleanCorpGr.isEmpty() || cleanBoardNo.isEmpty() || docuNo == null || attachSeq == null) {
            throw new IllegalArgumentException("첨부파일 조회 정보가 누락되었습니다.");
        }
        assertReadable(cleanBoardNo, cleanCorpGr, principal);

        FwNoticeAttachDto attach = mapper.selectAttachOne(cleanSysId, cleanCorpGr, cleanBoardNo, docuNo, attachSeq);
        if (attach == null) {
            throw new IllegalArgumentException("첨부파일 정보를 찾을 수 없습니다.");
        }

        Path filePath = resolveAttachPhysicalPath(attach);
        if (filePath == null || !Files.isRegularFile(filePath)) {
            throw new IllegalStateException("서버에서 첨부파일을 찾을 수 없습니다. (" + trimToEmpty(attach.getOrgFileName()) + ")");
        }

        try {
            byte[] bytes;
            if ("1".equals(trimToEmpty(attach.getCompression()))) {
                bytes = unzipFirstEntryOrRaw(filePath);
            } else {
                bytes = Files.readAllBytes(filePath);
            }
            String safeName = sanitizeOriginalFilename(attach.getOrgFileName());
            if (safeName.isEmpty()) {
                safeName = "attachment_" + attachSeq;
            }
            return new DownloadFileData(safeName, bytes);
        } catch (IOException e) {
            log.error("[FwNoticeService] Failed to read attachment file={}", filePath, e);
            throw new IllegalStateException("첨부파일을 읽는 중 오류가 발생했습니다.");
        }
    }

    @Transactional
    public Map<String, Object> deleteAttachment(
            String sysId,
            String corpGr,
            String boardNo,
            Long docuNo,
            Integer attachSeq,
            UserPrincipal principal) {
        String userId = requireUserId(principal);
        String cleanSysId = defaultSysId(sysId);
        String cleanCorpGr = trimToEmpty(corpGr);
        String cleanBoardNo = trimToEmpty(boardNo);
        if (cleanCorpGr.isEmpty() || cleanBoardNo.isEmpty() || docuNo == null || attachSeq == null) {
            throw new IllegalArgumentException("삭제할 첨부파일 정보가 누락되었습니다.");
        }
        assertWritableBoard(cleanBoardNo, principal);
        assertCorpScopeForWrite(cleanBoardNo, cleanCorpGr, principal);

        FwNoticeDocuDto docu = mapper.selectDocuKeyInfo(cleanSysId, cleanCorpGr, cleanBoardNo, docuNo);
        if (docu != null && "0000011".equals(cleanBoardNo) && !isAams(principal)) {
            String ownerId = trimToEmpty(docu.getRegId());
            if (!ownerId.isEmpty() && !ownerId.equalsIgnoreCase(userId)) {
                throw new AccessDeniedException("본인이 작성한 글의 첨부파일만 삭제할 수 있습니다.");
            }
        }

        FwNoticeAttachDto attach = mapper.selectAttachOne(cleanSysId, cleanCorpGr, cleanBoardNo, docuNo, attachSeq);
        if (attach != null) {
            deletePhysicalFileQuietly(attach);
        }
        int deleted = mapper.deleteAttachOne(cleanSysId, cleanCorpGr, cleanBoardNo, docuNo, attachSeq);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("deletedCount", deleted);
        res.put("attachments", mapper.selectAttachList(cleanSysId, cleanCorpGr, cleanBoardNo, docuNo));
        res.put("message", "첨부파일이 삭제되었습니다.");
        return res;
    }

    private List<Map<String, Object>> loadErrTypes() {
        try {
            List<Map<String, Object>> rows = mapper.selectErrTypeList(DEFAULT_SYS_ID);
            if (rows != null) return normalizeCodeRows(rows);
        } catch (Exception e) {
            log.debug("[FwNoticeService] Falling back to raw FW_CMCD01M query for SYSE001: {}", e.getMessage());
        }
        try {
            List<Map<String, Object>> rows = mapper.selectErrTypeListRaw(DEFAULT_SYS_ID);
            if (rows != null) return normalizeCodeRows(rows);
        } catch (Exception e) {
            log.warn("[FwNoticeService] Failed to load SYSE001 error types: {}", e.getMessage());
        }
        return Collections.emptyList();
    }

    private List<Map<String, Object>> normalizeCodeRows(List<Map<String, Object>> rows) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            if (row == null) continue;
            String code = getMapString(row, "CODE", "code");
            String name = getMapString(row, "NAME", "name");
            if (!code.isEmpty()) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("code", code);
                item.put("name", name.isEmpty() ? code : name);
                out.add(item);
            }
        }
        return out;
    }

    private boolean isAams(UserPrincipal principal) {
        if (principal == null) return false;
        return "Y".equalsIgnoreCase(trimToEmpty(principal.getAdminYn()))
                || "2200".equals(trimToEmpty(principal.getCorpGr()));
    }

    private String resolveRetrieveCorpGrLike(String boardNo, UserPrincipal principal) {
        boolean aams = isAams(principal);
        // PB wue_retrieve: IF ls_board_no='0000001' or (gaa.aams and ls_board_no='0000011') THEN '%'
        if ("0000001".equals(boardNo) || (aams && "0000011".equals(boardNo))) {
            return "%";
        }
        return requireUserCorpGr(principal);
    }

    private void assertReadable(String boardNo, String docCorpGr, UserPrincipal principal) {
        if ("0000001".equals(boardNo) || isAams(principal)) {
            return;
        }
        String userCorpGr = requireUserCorpGr(principal);
        if (!userCorpGr.equals(docCorpGr)) {
            throw new AccessDeniedException("해당 공지사항을 조회할 권한이 없습니다.");
        }
    }

    private void assertWritableBoard(String boardNo, UserPrincipal principal) {
        if ("0000001".equals(boardNo) && !isAams(principal)) {
            throw new AccessDeniedException("전체공지는 관리자만 등록/수정/삭제할 수 있습니다.");
        }
    }

    private void assertCorpScopeForWrite(String boardNo, String targetCorpGr, UserPrincipal principal) {
        if (isAams(principal)) {
            return;
        }
        String userCorpGr = requireUserCorpGr(principal);
        if (!userCorpGr.equals(targetCorpGr)) {
            throw new AccessDeniedException("타 회사 공지사항은 변경할 수 없습니다.");
        }
    }

    private String requireUserId(UserPrincipal principal) {
        if (principal == null || trimToEmpty(principal.getUserId()).isEmpty()) {
            throw new AccessDeniedException("인증된 사용자 정보가 필요합니다.");
        }
        return principal.getUserId().trim();
    }

    private String requireUserCorpGr(UserPrincipal principal) {
        if (principal == null || trimToEmpty(principal.getCorpGr()).isEmpty()) {
            throw new AccessDeniedException("사용자의 회사그룹(corpGr) 정보가 필요합니다.");
        }
        return principal.getCorpGr().trim();
    }

    private int resolveMaxFileSizeMb(FwNoticeConfigDto boardInfo) {
        if (boardInfo != null && boardInfo.getMaxFileSize() != null && boardInfo.getMaxFileSize() > 0) {
            return boardInfo.getMaxFileSize();
        }
        return DEFAULT_MAX_FILE_SIZE_MB;
    }

    private Path resolveUploadRoot() {
        return Paths.get(uploadDirConfig).toAbsolutePath().normalize();
    }

    private Path resolveSafeSubPath(Path rootDir, String serverPath) {
        String rel = trimToEmpty(serverPath).replace("\\", "/");
        while (rel.startsWith("/")) {
            rel = rel.substring(1);
        }
        if (rel.startsWith("notice/")) {
            rel = rel.substring("notice/".length());
        }
        Path candidate = rel.isEmpty() ? rootDir : rootDir.resolve(rel).normalize();
        if (!candidate.startsWith(rootDir)) {
            throw new IllegalArgumentException("허용되지 않은 파일 경로입니다.");
        }
        return candidate;
    }

    private Path resolveAttachPhysicalPath(FwNoticeAttachDto attach) {
        String modName = trimToEmpty(attach.getModFileName());
        if (modName.isEmpty() || modName.contains("..") || modName.contains("/") || modName.contains("\\")) {
            return null;
        }
        Path rootDir = resolveUploadRoot();
        Path subDir = resolveSafeSubPath(rootDir, attach.getServerPath());
        Path direct = subDir.resolve(modName).normalize();
        if (direct.startsWith(rootDir) && Files.isRegularFile(direct)) {
            return direct;
        }
        Path zipped = subDir.resolve(modName + ".zip").normalize();
        if (zipped.startsWith(rootDir) && Files.isRegularFile(zipped)) {
            return zipped;
        }
        return direct.startsWith(rootDir) ? direct : null;
    }

    private void deletePhysicalFileQuietly(FwNoticeAttachDto attach) {
        try {
            Path path = resolveAttachPhysicalPath(attach);
            if (path != null && Files.isRegularFile(path)) {
                Files.deleteIfExists(path);
            }
        } catch (Exception e) {
            log.warn("[FwNoticeService] Failed to delete physical file modFileName={}: {}",
                    attach != null ? attach.getModFileName() : "", e.getMessage());
        }
    }

    private byte[] unzipFirstEntryOrRaw(Path filePath) throws IOException {
        try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(filePath))) {
            ZipEntry entry = zis.getNextEntry();
            if (entry != null) {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int len;
                while ((len = zis.read(buffer)) != -1) {
                    baos.write(buffer, 0, len);
                }
                return baos.toByteArray();
            }
        } catch (IOException ignored) {
            // 압축 포맷이 아닌 경우 원본 바이트 반환
        }
        return Files.readAllBytes(filePath);
    }

    private String normalizeCompactYmd(String raw, LocalDate fallback) {
        String digits = trimToEmpty(raw).replaceAll("[^0-9]", "");
        if (digits.length() >= 8) {
            return digits.substring(0, 8);
        }
        return fallback.format(COMPACT_YMD);
    }

    private String normalizeStartDtm(String raw) {
        String digits = trimToEmpty(raw).replaceAll("[^0-9]", "");
        if (digits.length() >= 14) {
            return digits.substring(0, 14);
        }
        if (digits.length() >= 8) {
            return digits.substring(0, 8) + "000000";
        }
        return LocalDateTime.now().format(COMPACT_DTM);
    }

    private String normalizeEndDtm(String raw) {
        String digits = trimToEmpty(raw).replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            return null;
        }
        if (digits.length() >= 14) {
            return digits.substring(0, 14);
        }
        if (digits.length() >= 8) {
            return digits.substring(0, 8) + "235959";
        }
        return null;
    }

    private String normalizeMembType(String raw, String boardNo) {
        String t = trimToEmpty(raw).toLowerCase();
        if ("all".equals(t) || "part".equals(t) || "itchk".equals(t)) {
            return t;
        }
        if ("0000002".equals(boardNo)) return "part";
        if ("0000011".equals(boardNo)) return "itchk";
        return "all";
    }

    private boolean isContentEffectivelyEmpty(String html) {
        if (html == null) return true;
        String stripped = html
                .replaceAll("(?is)<(script|style)[^>]*>.*?</\\1>", "")
                .replaceAll("(?is)<img\\b[^>]*>", "IMG")
                .replaceAll("(?is)<[^>]+>", "")
                .replace("&nbsp;", " ")
                .trim();
        return stripped.isEmpty();
    }

    private String sanitizeOriginalFilename(String raw) {
        if (raw == null) return "";
        String clean = raw.replace("\\", "/");
        int slash = clean.lastIndexOf('/');
        if (slash >= 0) {
            clean = clean.substring(slash + 1);
        }
        return clean.replace("\0", "").trim();
    }

    private String sanitizePathToken(String raw) {
        return trimToEmpty(raw).replaceAll("[^A-Za-z0-9_-]", "");
    }

    private String defaultSysId(String sysId) {
        String s = trimToEmpty(sysId);
        return s.isEmpty() ? DEFAULT_SYS_ID : s;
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
