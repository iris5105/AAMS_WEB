package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.domain.codemanagement.dto.MemoDto;
import com.kfp.aams.domain.codemanagement.mapper.MemoMapper;
import java.io.ByteArrayInputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.text.Document;
import javax.swing.text.rtf.RTFEditorKit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemoService {
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Charset MS949 = Charset.forName("MS949");
    private final MemoMapper mapper;

    public List<MemoDto> getList(String creUser) {
        String filter = (creUser == null || creUser.isBlank()) ? "%" : creUser.trim();
        return mapper.selectList(filter);
    }

    public String getText(String dt, String creUser) {
        if (dt == null || dt.isBlank() || creUser == null || creUser.isBlank()) return "";
        MemoDto memo = mapper.selectText(dt.trim(), creUser.trim());
        byte[] raw = memo != null ? memo.getTextBytes() : null;
        if (raw == null || raw.length == 0) return "";
        String utf8 = new String(raw, StandardCharsets.UTF_8);
        if (utf8.startsWith("{\\rtf")) {
            return extractRtfText(raw);
        }
        return utf8;
    }

    @Transactional
    public int save(String userId, List<MemoDto> rows) {
        if (rows == null || rows.isEmpty()) return 0;
        int count = 0;
        for (MemoDto row : rows) {
            if (row == null) continue;
            boolean isDeleted = Boolean.TRUE.equals(row.getIsDeleted()) || "D".equalsIgnoreCase(row.getRowStatus());
            boolean isNew = Boolean.TRUE.equals(row.getIsNew()) || "C".equalsIgnoreCase(row.getRowStatus());
            boolean isUpdated = Boolean.TRUE.equals(row.getIsUpdated()) || "U".equalsIgnoreCase(row.getRowStatus());

            if (isDeleted) {
                if (row.getDt() != null && !row.getDt().isBlank() && row.getCreUser() != null && !row.getCreUser().isBlank()) {
                    count += mapper.deleteMemo(row.getDt(), row.getCreUser());
                }
            } else if (isNew) {
                if (row.getDt() == null || row.getDt().isBlank()) {
                    row.setDt(LocalDateTime.now().format(DT_FMT));
                }
                if (row.getCreUser() == null || row.getCreUser().isBlank()) {
                    row.setCreUser(userId);
                }
                if (row.getPriority() == null || row.getPriority().isBlank()) {
                    row.setPriority("2");
                }
                count += mapper.insertMemo(row);
                if (row.getText() != null && !row.getText().isEmpty()) {
                    mapper.updateMemoText(row.getDt(), row.getCreUser(), row.getText().getBytes(StandardCharsets.UTF_8));
                }
            } else if (isUpdated) {
                count += mapper.updateMemoMeta(row);
                if (Boolean.TRUE.equals(row.getTextModified())) {
                    byte[] bytes = row.getText() != null ? row.getText().getBytes(StandardCharsets.UTF_8) : new byte[0];
                    mapper.updateMemoText(row.getDt(), row.getCreUser(), bytes);
                }
            }
        }
        return count;
    }

    private String extractRtfText(byte[] raw) {
        try {
            RTFEditorKit kit = new RTFEditorKit();
            Document doc = kit.createDefaultDocument();
            kit.read(new ByteArrayInputStream(raw), doc, 0);
            String parsed = doc.getText(0, doc.getLength());
            return parsed != null ? parsed : "";
        } catch (Exception e) {
            return new String(raw, MS949);
        }
    }
}
