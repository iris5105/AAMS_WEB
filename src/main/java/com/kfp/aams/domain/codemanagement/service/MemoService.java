package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.domain.codemanagement.dto.MemoDto;
import com.kfp.aams.domain.codemanagement.mapper.MemoMapper;
import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemoService {
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Charset MS949 = Charset.forName("MS949");
    private static final Set<String> IGNORABLE_DESTINATIONS = Set.of(
        "fonttbl", "colortbl", "stylesheet", "info", "pict", "object", "fldinst",
        "header", "footer", "headerl", "headerr", "headerf", "footerl", "footerr", "footerf",
        "listtable", "listoverridetable", "revtbl", "rsidtbl", "generator", "background", "xmlopen"
    );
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

        String text = decodeRawBytes(raw).replace("\uFEFF", "").replace("\u0000", "");
        if (text.trim().startsWith("{\\rtf")) {
            return extractRtfText(text);
        }
        return text;
    }

    private String decodeRawBytes(byte[] raw) {
        if (raw.length >= 2) {
            int b0 = raw[0] & 0xFF;
            int b1 = raw[1] & 0xFF;
            if (b0 == 0xFF && b1 == 0xFE) {
                return new String(raw, StandardCharsets.UTF_16LE);
            }
            if (b0 == 0xFE && b1 == 0xFF) {
                return new String(raw, StandardCharsets.UTF_16BE);
            }
            if (raw.length >= 4 && raw[1] == 0 && raw[3] == 0) {
                return new String(raw, StandardCharsets.UTF_16LE);
            }
            if (raw.length >= 4 && raw[0] == 0 && raw[2] == 0) {
                return new String(raw, StandardCharsets.UTF_16BE);
            }
        }
        String utf8 = new String(raw, StandardCharsets.UTF_8);
        if (utf8.indexOf('\uFFFD') >= 0) {
            return new String(raw, MS949);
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
                    mapper.updateMemoText(row.getDt(), row.getCreUser(), encodePowerBuilderRtfBlob(row.getText()));
                }
            } else if (isUpdated) {
                count += mapper.updateMemoMeta(row);
                if (Boolean.TRUE.equals(row.getTextModified())) {
                    byte[] bytes = encodePowerBuilderRtfBlob(row.getText());
                    mapper.updateMemoText(row.getDt(), row.getCreUser(), bytes);
                }
            }
        }
        return count;
    }

    private byte[] encodePowerBuilderRtfBlob(String plainText) {
        if (plainText == null || plainText.isEmpty()) {
            return new byte[0];
        }
        String normalized = plainText.replace("\r\n", "\n").replace("\r", "\n");
        StringBuilder rtf = new StringBuilder(normalized.length() * 2 + 128);
        rtf.append("{\\rtf1\\ansi\\ansicpg949\\uc1\\deff0")
           .append("{\\fonttbl{\\f0\\fmodern\\fcharset129 \\'b1\\'bc\\'b8\\'b2;}}")
           .append("\\pard\\f0\\fs18 ");

        int currentUc = 1;
        for (int i = 0; i < normalized.length(); i++) {
            char ch = normalized.charAt(i);
            if (ch == '\n') {
                rtf.append("\\par\r\n");
            } else if (ch == '\t') {
                rtf.append("\\tab ");
            } else if (ch == '\\' || ch == '{' || ch == '}') {
                rtf.append('\\').append(ch);
            } else if (ch >= 0x20 && ch <= 0x7E) {
                rtf.append(ch);
            } else {
                byte[] ms949Bytes = String.valueOf(ch).getBytes(MS949);
                if (ms949Bytes.length == 2) {
                    if (currentUc != 2) {
                        rtf.append("\\uc2");
                        currentUc = 2;
                    }
                    rtf.append("\\u").append((short) ch)
                       .append(String.format("\\'%02x\\'%02x", ms949Bytes[0] & 0xFF, ms949Bytes[1] & 0xFF));
                } else {
                    if (currentUc != 1) {
                        rtf.append("\\uc1");
                        currentUc = 1;
                    }
                    rtf.append("\\u").append((short) ch).append('?');
                }
            }
        }
        rtf.append('}');
        return rtf.toString().getBytes(StandardCharsets.UTF_16LE);
    }

    private String extractRtfText(String rtf) {
        StringBuilder out = new StringBuilder();
        ByteArrayOutputStream hexBuf = new ByteArrayOutputStream();
        Deque<int[]> stack = new ArrayDeque<>();
        int uc = 1;
        boolean skipGroup = false;
        int skipChars = 0;
        int len = rtf.length();
        int i = 0;

        while (i < len) {
            char ch = rtf.charAt(i);
            if (ch == '{') {
                flushHexBuffer(hexBuf, out);
                stack.push(new int[] { uc, skipGroup ? 1 : 0 });
                i++;
            } else if (ch == '}') {
                flushHexBuffer(hexBuf, out);
                if (!stack.isEmpty()) {
                    int[] prev = stack.pop();
                    uc = prev[0];
                    skipGroup = prev[1] != 0;
                }
                skipChars = 0;
                i++;
            } else if (ch == '\\') {
                i++;
                if (i >= len) break;
                char next = rtf.charAt(i);
                if (next == '\'') {
                    i++;
                    if (i + 1 < len) {
                        int hi = Character.digit(rtf.charAt(i), 16);
                        int lo = Character.digit(rtf.charAt(i + 1), 16);
                        if (hi >= 0 && lo >= 0) {
                            if (!skipGroup) {
                                if (skipChars > 0) {
                                    skipChars--;
                                } else {
                                    hexBuf.write((hi << 4) | lo);
                                }
                            }
                            i += 2;
                        }
                    }
                } else if (next == '*' || next == '\\' || next == '{' || next == '}' || next == '~' || next == '_' || next == '-') {
                    flushHexBuffer(hexBuf, out);
                    if (next == '*') {
                        skipGroup = true;
                    } else if (!skipGroup) {
                        if (skipChars > 0) {
                            skipChars--;
                        } else if (next == '\\' || next == '{' || next == '}') {
                            out.append(next);
                        } else if (next == '~') {
                            out.append(' ');
                        } else if (next == '_') {
                            out.append('-');
                        }
                    }
                    i++;
                } else if (next == '\r' || next == '\n') {
                    flushHexBuffer(hexBuf, out);
                    if (!skipGroup && skipChars == 0) {
                        out.append('\n');
                    }
                    i++;
                } else if (Character.isLetter(next)) {
                    flushHexBuffer(hexBuf, out);
                    int wordStart = i;
                    while (i < len && Character.isLetter(rtf.charAt(i))) {
                        i++;
                    }
                    String word = rtf.substring(wordStart, i);
                    Integer param = null;
                    if (i < len && (rtf.charAt(i) == '-' || Character.isDigit(rtf.charAt(i)))) {
                        int numStart = i;
                        if (rtf.charAt(i) == '-') i++;
                        while (i < len && Character.isDigit(rtf.charAt(i))) {
                            i++;
                        }
                        try {
                            param = Integer.parseInt(rtf.substring(numStart, i));
                        } catch (NumberFormatException ignored) {
                            param = null;
                        }
                    }
                    if (i < len && rtf.charAt(i) == ' ') {
                        i++;
                    }

                    if (IGNORABLE_DESTINATIONS.contains(word)) {
                        skipGroup = true;
                    } else if ("uc".equals(word) && param != null) {
                        uc = Math.max(0, param);
                    } else if (!skipGroup) {
                        if ("u".equals(word) && param != null) {
                            out.append((char) param.intValue());
                            skipChars = uc;
                        } else if ("par".equals(word) || "line".equals(word)) {
                            out.append('\n');
                        } else if ("tab".equals(word)) {
                            out.append('\t');
                        } else if ("emdash".equals(word)) {
                            out.append('\u2014');
                        } else if ("endash".equals(word)) {
                            out.append('\u2013');
                        } else if ("lquote".equals(word)) {
                            out.append('\u2018');
                        } else if ("rquote".equals(word)) {
                            out.append('\u2019');
                        } else if ("ldblquote".equals(word)) {
                            out.append('\u201C');
                        } else if ("rdblquote".equals(word)) {
                            out.append('\u201D');
                        } else if ("bullet".equals(word)) {
                            out.append('\u2022');
                        }
                    }
                } else {
                    flushHexBuffer(hexBuf, out);
                    i++;
                }
            } else if (ch == '\r' || ch == '\n') {
                i++;
            } else {
                flushHexBuffer(hexBuf, out);
                if (!skipGroup) {
                    if (skipChars > 0) {
                        skipChars--;
                    } else {
                        out.append(ch);
                    }
                }
                i++;
            }
        }
        flushHexBuffer(hexBuf, out);
        return out.toString();
    }

    private void flushHexBuffer(ByteArrayOutputStream hexBuf, StringBuilder out) {
        if (hexBuf.size() > 0) {
            out.append(new String(hexBuf.toByteArray(), MS949));
            hexBuf.reset();
        }
    }
}
