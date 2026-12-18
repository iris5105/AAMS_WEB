package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.NoticeFileDto;
import com.kfp.aams.domain.systemmanagement.mapper.NoticeFileMapper;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 첨부파일관리(W_NOTICE_FILE / 9521) 서비스
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NoticeFileService {

    private final NoticeFileMapper mapper;

    @Value("${app.notice.upload-dir:./TEMP/notice}")
    private String uploadDirConfig;

    public record DownloadFileData(String fileName, byte[] content) {}

    public List<NoticeFileDto> getList(String mode) {
        String cleanMode = (mode == null || mode.isBlank()) ? "1" : mode.trim();
        return switch (cleanMode) {
            case "2" -> loadDeletedFilesWithStatus();
            case "3" -> {
                List<NoticeFileDto> dirs = mapper.selectDirectoryList();
                yield dirs != null ? dirs : Collections.emptyList();
            }
            default -> loadSavedFilesWithStatus();
        };
    }

    private List<NoticeFileDto> loadSavedFilesWithStatus() {
        List<NoticeFileDto> list = mapper.selectSavedFileList();
        if (list == null) return Collections.emptyList();
        for (NoticeFileDto row : list) {
            if ("4".equals(row.getStatus())) {
                continue; // 공지글이 삭제된 경우 패스 (PB retrieveend)
            }
            boolean exists = serverFileExists(row.getFileName(), row.getServerPath());
            row.setStatus(exists ? "1" : "2");
        }
        list.sort(Comparator
                .comparing((NoticeFileDto d) -> trimToEmpty(d.getStatus()), Comparator.reverseOrder())
                .thenComparing(d -> trimToEmpty(d.getCorpGr()))
                .thenComparing(d -> trimToEmpty(d.getBoardNo()))
                .thenComparing(d -> d.getDocuNo() != null ? d.getDocuNo() : 0L)
                .thenComparing(d -> d.getAttachSeq() != null ? d.getAttachSeq() : 0));
        return list;
    }

    private List<NoticeFileDto> loadDeletedFilesWithStatus() {
        List<NoticeFileDto> list = mapper.selectDeletedFileList();
        if (list == null) return Collections.emptyList();
        for (NoticeFileDto row : list) {
            boolean exists = serverFileExists(row.getFileName(), row.getServerPath());
            row.setStatus(exists ? "1" : "2");
        }
        list.sort(Comparator
                .comparing((NoticeFileDto d) -> trimToEmpty(d.getStatus()))
                .thenComparing(d -> trimToEmpty(d.getLogYmdt()), Comparator.reverseOrder())
                .thenComparing(d -> trimToEmpty(d.getCorpGr()))
                .thenComparing(d -> trimToEmpty(d.getLogUser())));
        return list;
    }

    /**
     * Mode 1: 선택된 고아/누락 첨부파일 DB 행 삭제 (FW_DOCU_ATTACH)
     */
    @Transactional
    public Map<String, Object> deleteDbRows(List<NoticeFileDto> rows) {
        if (rows == null || rows.isEmpty()) {
            throw new IllegalArgumentException("삭제할 데이터를 선택하세요.");
        }
        int deleted = 0;
        for (NoticeFileDto row : rows) {
            if (row == null) continue;
            if (trimToEmpty(row.getSysId()).isEmpty()
                    || trimToEmpty(row.getCorpGr()).isEmpty()
                    || trimToEmpty(row.getBoardNo()).isEmpty()
                    || row.getDocuNo() == null
                    || row.getAttachSeq() == null) {
                continue;
            }
            deleted += mapper.deleteAttachRow(
                    row.getSysId().trim(),
                    row.getCorpGr().trim(),
                    row.getBoardNo().trim(),
                    row.getDocuNo(),
                    row.getAttachSeq());
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("deletedCount", deleted);
        res.put("message", deleted + "건의 DB 데이터가 삭제되었습니다.");
        return res;
    }

    /**
     * Mode 2: 선택된 삭제 로그 대상의 서버 물리 파일 삭제 (PB cb_2 clicked)
     */
    public Map<String, Object> deleteServerFiles(List<NoticeFileDto> rows) {
        if (rows == null || rows.isEmpty()) {
            throw new IllegalArgumentException("삭제할 파일을 선택하세요.");
        }
        int successCount = 0;
        int failCount = 0;
        List<Map<String, Object>> results = new ArrayList<>();

        for (NoticeFileDto row : rows) {
            if (row == null) continue;
            boolean ok = deletePhysicalFile(row.getFileName(), row.getServerPath());
            if (ok) successCount++;
            else failCount++;

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("fileName", trimToEmpty(row.getFileName()));
            item.put("serverPath", trimToEmpty(row.getServerPath()));
            item.put("serialNo", row.getSerialNo());
            item.put("status", ok ? "S" : "F");
            results.add(item);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("successCount", successCount);
        res.put("failCount", failCount);
        res.put("results", results);
        res.put("message", "파일 삭제 완료 (성공 " + successCount + "건, 실패 " + failCount + "건)");
        return res;
    }

    public DownloadFileData loadFileForDownload(
            String fileName,
            String serverPath,
            String orgFileName,
            String compression) {
        Path filePath = resolvePhysicalFile(fileName, serverPath);
        if (filePath == null || !Files.isRegularFile(filePath)) {
            throw new IllegalStateException("서버에서 파일을 찾을 수 없습니다. (" + trimToEmpty(orgFileName) + ")");
        }
        try {
            byte[] bytes = "1".equals(trimToEmpty(compression))
                    ? unzipFirstEntryOrRaw(filePath)
                    : Files.readAllBytes(filePath);
            String safeName = sanitizeFilename(orgFileName);
            if (safeName.isEmpty()) safeName = sanitizeFilename(fileName);
            if (safeName.isEmpty()) safeName = "attachment";
            return new DownloadFileData(safeName, bytes);
        } catch (IOException e) {
            log.error("[NoticeFileService] Failed to read file={}", filePath, e);
            throw new IllegalStateException("파일을 읽는 중 오류가 발생했습니다.");
        }
    }

    private boolean serverFileExists(String fileName, String serverPath) {
        Path p = resolvePhysicalFile(fileName, serverPath);
        return p != null && Files.isRegularFile(p);
    }

    private boolean deletePhysicalFile(String fileName, String serverPath) {
        try {
            Path p = resolvePhysicalFile(fileName, serverPath);
            if (p == null || !Files.isRegularFile(p)) {
                return false;
            }
            return Files.deleteIfExists(p);
        } catch (Exception e) {
            log.warn("[NoticeFileService] Failed to delete fileName={}, serverPath={}: {}", fileName, serverPath, e.getMessage());
            return false;
        }
    }

    private Path resolvePhysicalFile(String fileName, String serverPath) {
        String cleanFile = trimToEmpty(fileName);
        if (cleanFile.isEmpty() || cleanFile.contains("..") || cleanFile.contains("/") || cleanFile.contains("\\")) {
            return null;
        }
        Path rootDir = Paths.get(uploadDirConfig).toAbsolutePath().normalize();
        String rel = trimToEmpty(serverPath).replace("\\", "/");
        while (rel.startsWith("/")) {
            rel = rel.substring(1);
        }
        if (rel.startsWith("notice/")) {
            rel = rel.substring("notice/".length());
        }
        Path subDir = rel.isEmpty() ? rootDir : rootDir.resolve(rel).normalize();
        if (!subDir.startsWith(rootDir)) {
            return null;
        }
        Path direct = subDir.resolve(cleanFile).normalize();
        if (direct.startsWith(rootDir) && Files.isRegularFile(direct)) {
            return direct;
        }
        Path zipped = subDir.resolve(cleanFile + ".zip").normalize();
        if (zipped.startsWith(rootDir) && Files.isRegularFile(zipped)) {
            return zipped;
        }
        return direct.startsWith(rootDir) ? direct : null;
    }

    private byte[] unzipFirstEntryOrRaw(Path filePath) throws IOException {
        try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(filePath))) {
            ZipEntry entry = zis.getNextEntry();
            if (entry != null) {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int len;
                while ((len = zis.read(buf)) != -1) {
                    baos.write(buf, 0, len);
                }
                return baos.toByteArray();
            }
        } catch (IOException ignored) {
            // 비압축 파일인 경우 원본 반환
        }
        return Files.readAllBytes(filePath);
    }

    private String sanitizeFilename(String raw) {
        if (raw == null) return "";
        String clean = raw.replace("\\", "/");
        int idx = clean.lastIndexOf('/');
        if (idx >= 0) clean = clean.substring(idx + 1);
        return clean.replace("\0", "").trim();
    }

    private String trimToEmpty(String v) {
        return v == null ? "" : v.trim();
    }
}
