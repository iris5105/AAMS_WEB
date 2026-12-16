package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.HistoryManageDto;
import com.kfp.aams.domain.systemmanagement.mapper.HistoryManageMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.sql.Blob;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class HistoryManageService {

    private static final DateTimeFormatter BFNAME_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final HistoryManageMapper historyManageMapper;

    @Data
    public static class FileDownloadResult {
        private final byte[] bytes;
        private final String filename;
    }

    public List<HistoryManageDto> getList(String ymd) {
        String cleanYmd = normalizeYmd(ymd);
        if (cleanYmd.length() != 8) {
            return Collections.emptyList();
        }
        return historyManageMapper.selectHistoryList(cleanYmd);
    }

    public List<HistoryManageDto> searchByKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return Collections.emptyList();
        }
        return historyManageMapper.searchHistoryList(keyword.trim());
    }

    public String getClob(String bfname) {
        if (bfname == null || bfname.isBlank()) {
            return "";
        }
        String clob = historyManageMapper.selectHistoryClob(bfname.trim());
        return clob != null ? clob : "";
    }

    @Transactional
    public Map<String, Object> saveAll(List<HistoryManageDto> rows) {
        int saved = 0;
        if (rows != null) {
            for (HistoryManageDto row : rows) {
                if (row == null) continue;
                String status = resolveStatus(row);
                if ("D".equals(status)) {
                    if (row.getBfname() != null && !row.getBfname().isBlank()) {
                        historyManageMapper.deleteHistoryBlob(row.getBfname());
                        saved += historyManageMapper.deleteHistory(row.getBfname());
                    }
                } else if ("C".equals(status)) {
                    if (row.getBfname() == null || row.getBfname().isBlank()) {
                        row.setBfname(LocalDateTime.now().format(BFNAME_FMT) + "_" + resolveCurrentUserId());
                    }
                    row.setYmd(normalizeYmd(row.getYmd()));
                    saved += historyManageMapper.insertHistory(row);
                    if (row.getClobS() != null && !row.getClobS().isEmpty()) {
                        historyManageMapper.insertHistoryClob(row.getBfname(), row.getClobS());
                    }
                } else if ("U".equals(status) || Boolean.TRUE.equals(row.getClobUpdated())) {
                    if (row.getBfname() == null || row.getBfname().isBlank()) continue;
                    if ("U".equals(status)) {
                        row.setYmd(normalizeYmd(row.getYmd()));
                        saved += historyManageMapper.updateHistory(row);
                    }
                    if (Boolean.TRUE.equals(row.getClobUpdated())) {
                        String clobText = row.getClobS() != null ? row.getClobS() : "";
                        if (historyManageMapper.countHistoryBlob(row.getBfname()) > 0) {
                            historyManageMapper.updateHistoryClob(row.getBfname(), clobText);
                        } else {
                            historyManageMapper.insertHistoryClob(row.getBfname(), clobText);
                        }
                        saved++;
                    }
                }
            }
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("savedCount", saved);
        return res;
    }

    @Transactional
    public Map<String, String> uploadFile(String bfname, MultipartFile file) throws IOException {
        if (bfname == null || bfname.isBlank() || file == null || file.isEmpty()) {
            throw new IllegalArgumentException("업로드 대상 이력 또는 파일이 올바르지 않습니다.");
        }
        String origName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "attachment";
        int dotIdx = origName.lastIndexOf('.');
        String ext = (dotIdx >= 0 && dotIdx < origName.length() - 1)
                ? origName.substring(dotIdx + 1)
                : "";
        if (ext.length() > 4) {
            ext = ext.substring(0, 4);
        }

        byte[] zippedBytes = zipSingleFile(origName, file.getBytes());
        if (historyManageMapper.countHistoryBlob(bfname) > 0) {
            historyManageMapper.updateHistoryBlobFile(bfname, zippedBytes);
        } else {
            historyManageMapper.insertHistoryBlobFile(bfname, zippedBytes);
        }
        historyManageMapper.updateHistoryFileMeta(bfname, ext, origName);

        Map<String, String> res = new LinkedHashMap<>();
        res.put("fexp", ext);
        res.put("orgFname", origName);
        return res;
    }

    @Transactional
    public void deleteFile(String bfname) {
        if (bfname == null || bfname.isBlank()) return;
        historyManageMapper.updateHistoryFileMeta(bfname, null, null);
        historyManageMapper.clearHistoryBlobFile(bfname);
    }

    public FileDownloadResult downloadFile(String bfname) throws IOException, SQLException {
        Map<String, Object> row = historyManageMapper.selectHistoryBlobFile(bfname);
        if (row == null || row.get("blobF") == null) {
            return null;
        }
        byte[] raw = toBytes(row.get("blobF"));
        if (raw == null || raw.length == 0) {
            return null;
        }
        String orgFname = row.get("orgFname") != null ? String.valueOf(row.get("orgFname")) : null;
        String fexp = row.get("fexp") != null ? String.valueOf(row.get("fexp")) : "dat";
        String fallbackName = bfname + "." + fexp;

        if (isZipBytes(raw)) {
            try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(raw))) {
                ZipEntry entry = zis.getNextEntry();
                if (entry != null) {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = zis.read(buf)) > 0) {
                        baos.write(buf, 0, n);
                    }
                    String name = (orgFname != null && !orgFname.isBlank()) ? orgFname : entry.getName();
                    return new FileDownloadResult(baos.toByteArray(), name);
                }
            }
        }

        return new FileDownloadResult(raw, (orgFname != null && !orgFname.isBlank()) ? orgFname : fallbackName);
    }

    private byte[] zipSingleFile(String entryName, byte[] data) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            zos.putNextEntry(new ZipEntry(entryName));
            zos.write(data);
            zos.closeEntry();
        }
        return baos.toByteArray();
    }

    private boolean isZipBytes(byte[] data) {
        return data.length >= 2 && data[0] == 0x50 && data[1] == 0x4B;
    }

    private byte[] toBytes(Object obj) throws SQLException {
        if (obj instanceof byte[] bytes) {
            return bytes;
        }
        if (obj instanceof Blob blob) {
            return blob.getBytes(1, (int) blob.length());
        }
        return null;
    }

    private String resolveStatus(HistoryManageDto row) {
        if (Boolean.TRUE.equals(row.getIsDeleted()) || "D".equalsIgnoreCase(row.getRowStatus())) return "D";
        if (Boolean.TRUE.equals(row.getIsNew()) || "C".equalsIgnoreCase(row.getRowStatus())) return "C";
        if (Boolean.TRUE.equals(row.getIsUpdated()) || "U".equalsIgnoreCase(row.getRowStatus())) return "U";
        return "";
    }

    private String normalizeYmd(String ymd) {
        return ymd == null ? "" : ymd.replaceAll("[^0-9]", "");
    }

    private String resolveCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getName() != null) {
            return auth.getName();
        }
        return "SYSTEM";
    }
}
