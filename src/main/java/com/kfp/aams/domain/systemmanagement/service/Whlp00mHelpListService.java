package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.Whlp00mHelpListDto;
import com.kfp.aams.domain.systemmanagement.mapper.Whlp00mHelpListMapper;
import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.sql.Blob;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 도움말 관리(W_WHLP00M_HELP_LIST / 9314) 비즈니스 서비스
 * - FW_PGM_HELP BLOB 청크 분할([FIRST:1], 27,000 byte 단위) 및 PB RTF(UTF-16LE/CP949) 호환 변환 처리
 */
@Service
@RequiredArgsConstructor
public class Whlp00mHelpListService {

    private static final String DEFAULT_SYS_ID = "SY";
    private static final String TEMPLATE_PGM_NO = "00101";
    private static final int CHUNK_BYTE_LIMIT = 27000;
    private static final Charset MS949 = Charset.forName("MS949");
    private static final Pattern FIRST_MARKER_PATTERN = Pattern.compile("^\\[FIRST:(\\d+)\\]");

    private static final String FALLBACK_TEMPLATE =
            "■ 프로그램명\n    pgm_nm\n\n"
          + "■ 경로\n    path\n\n"
          + "■ 작성자\n    user_name\n\n"
          + "■ 주요기능\n  ㆍ";

    private final Whlp00mHelpListMapper mapper;

    public List<Whlp00mHelpListDto> getList(String gb) {
        String cleanGb = (gb == null || gb.isBlank()) ? "%" : gb.trim().toUpperCase();
        if (!"%".equals(cleanGb) && !"Y".equals(cleanGb) && !"N".equals(cleanGb)) {
            cleanGb = "%";
        }
        return mapper.selectHelpProgramList(DEFAULT_SYS_ID, cleanGb);
    }

    public String getHelpContent(String pgmNo) {
        if (pgmNo == null || pgmNo.isBlank()) {
            return "";
        }
        String raw = loadReconstructedString(pgmNo.trim());
        if (raw.isEmpty()) {
            return "";
        }
        return isRtf(raw) ? rtfToPlainText(raw) : raw;
    }

    /**
     * PB cb_2 (기본형식가져오기) 로직 구현
     * - 현재 편집 내용이 비어 있으면 pgm_no = '00101' 도움말을 기본 서식으로 로드
     * - pgm_nm / path / user_name 치환
     */
    public String buildTemplateContent(String pgmNo, String pgmNm, String currentText, String userName) {
        String cleanPgmNo = pgmNo == null ? "" : pgmNo.trim();
        String path = cleanPgmNo.isEmpty() ? "" : mapper.selectProgramPath(DEFAULT_SYS_ID, cleanPgmNo);
        if (path == null) {
            path = "";
        }

        String text = (currentText == null || currentText.trim().isEmpty())
                ? getHelpContent(TEMPLATE_PGM_NO)
                : currentText;

        if (text == null || text.trim().isEmpty()) {
            text = FALLBACK_TEMPLATE;
        }

        String safePgmNm = pgmNm == null ? "" : pgmNm;
        String safeUserNm = userName == null ? "" : userName;

        if (text.contains("pgm_nm")) {
            text = text.replace("pgm_nm", safePgmNm);
        }
        if (text.contains("path")) {
            text = text.replace("path", path);
        } else if (!path.isEmpty() && !text.contains("    " + path) && text.contains("■ 경로")) {
            text = text.replace("■ 경로", "■ 경로\n    " + path);
        }
        if (text.contains("user_name")) {
            text = text.replace("user_name", safeUserNm);
        }
        return text;
    }

    /**
     * PB cb_1 (저장) 로직 구현
     * - 평문을 PB 12.6 호환 Korean RTF(UTF-16LE)로 변환 후 27,000 바이트 단위 분할 저장
     */
    @Transactional
    public Map<String, Object> saveHelpContent(String pgmNo, String content, String userId) {
        if (pgmNo == null || pgmNo.isBlank()) {
            throw new IllegalArgumentException("프로그램 번호가 필요합니다.");
        }
        String cleanPgmNo = pgmNo.trim();
        String safeUserId = (userId == null || userId.isBlank()) ? "SYSTEM" : userId.trim();
        String safeText = (content == null || content.trim().isEmpty()) ? "\r\n " : content;

        String rtfString = isRtf(safeText) ? safeText : plainTextToRtf(safeText);
        byte[] allBytes = rtfString.getBytes(StandardCharsets.UTF_16LE);

        Integer existingMaxSeq = mapper.selectMaxHelpSeq(DEFAULT_SYS_ID, cleanPgmNo);
        boolean exists = existingMaxSeq != null;
        if (exists) {
            mapper.deleteHelpSeqGreaterThanOne(DEFAULT_SYS_ID, cleanPgmNo);
            mapper.updateHelpMeta(DEFAULT_SYS_ID, cleanPgmNo, safeUserId);
        }

        boolean multiChunk = allBytes.length > CHUNK_BYTE_LIMIT;
        int offset = 0;
        int seq = 1;

        while (offset < allBytes.length || seq == 1) {
            int remaining = allBytes.length - offset;
            byte[] chunkBytes;
            if (remaining > CHUNK_BYTE_LIMIT) {
                int splitLen = CHUNK_BYTE_LIMIT - (CHUNK_BYTE_LIMIT % 2); // UTF-16LE 2바이트 경계 정렬
                chunkBytes = Arrays.copyOfRange(allBytes, offset, offset + splitLen);
                offset += splitLen;
            } else {
                byte[] tail = remaining > 0 ? Arrays.copyOfRange(allBytes, offset, allBytes.length) : new byte[0];
                if (multiChunk) {
                    byte[] prefix = "[FIRST:1]".getBytes(StandardCharsets.UTF_16LE);
                    chunkBytes = new byte[prefix.length + tail.length];
                    System.arraycopy(prefix, 0, chunkBytes, 0, prefix.length);
                    System.arraycopy(tail, 0, chunkBytes, prefix.length, tail.length);
                } else {
                    chunkBytes = tail;
                }
                offset = allBytes.length;
            }

            if (seq > 1 || !exists) {
                mapper.insertHelpChunk(DEFAULT_SYS_ID, cleanPgmNo, seq, chunkBytes, safeUserId);
            } else {
                mapper.updateHelpContent(DEFAULT_SYS_ID, cleanPgmNo, seq, chunkBytes);
            }
            seq++;
            if (offset >= allBytes.length) {
                break;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("pgmNo", cleanPgmNo);
        result.put("regist", "Y");
        result.put("chunkCount", seq - 1);
        result.put("message", "저장되었습니다.");
        return result;
    }

    /**
     * PB cb_3 (삭제) 로직 구현
     */
    @Transactional
    public Map<String, Object> deleteHelpContent(String pgmNo) {
        if (pgmNo == null || pgmNo.isBlank()) {
            throw new IllegalArgumentException("삭제할 프로그램 번호가 필요합니다.");
        }
        String cleanPgmNo = pgmNo.trim();
        int deleted = mapper.deleteAllHelp(DEFAULT_SYS_ID, cleanPgmNo);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("pgmNo", cleanPgmNo);
        result.put("regist", "N");
        result.put("deletedCount", deleted);
        result.put("message", "삭제되었습니다. (" + cleanPgmNo + ")");
        return result;
    }

    private String loadReconstructedString(String pgmNo) {
        List<Map<String, Object>> chunks = mapper.selectHelpChunks(DEFAULT_SYS_ID, pgmNo);
        if (chunks == null || chunks.isEmpty()) {
            return "";
        }

        Map<Integer, String> seqToText = new LinkedHashMap<>();
        int maxSeq = -1;
        for (Map<String, Object> row : chunks) {
            if (row == null) continue;
            Object seqObj = row.get("helpSeq");
            int seq = seqObj instanceof Number ? ((Number) seqObj).intValue() : 1;
            byte[] bytes = toBytes(row.get("helpContent"));
            seqToText.put(seq, decodeBlobBytes(bytes));
            if (seq > maxSeq) {
                maxSeq = seq;
            }
        }

        String lastText = seqToText.getOrDefault(maxSeq, "");
        Matcher matcher = FIRST_MARKER_PATTERN.matcher(lastText);
        if (matcher.find()) {
            int startSeq = Integer.parseInt(matcher.group(1));
            String tail = lastText.substring(matcher.end());
            StringBuilder sb = new StringBuilder();
            for (int i = startSeq; i < maxSeq; i++) {
                String part = seqToText.get(i);
                if (part != null) {
                    sb.append(part);
                }
            }
            sb.append(tail);
            return sb.toString();
        }
        return lastText;
    }

    private byte[] toBytes(Object raw) {
        if (raw == null) return new byte[0];
        if (raw instanceof byte[] bytes) return bytes;
        if (raw instanceof Blob blob) {
            try {
                long len = blob.length();
                if (len <= 0) return new byte[0];
                return blob.getBytes(1, (int) Math.min(len, Integer.MAX_VALUE));
            } catch (Exception e) {
                return new byte[0];
            }
        }
        return raw.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * PB 12.6 UTF-16LE / UTF-8 / MS949 바이트 자동 감지 디코딩
     */
    static String decodeBlobBytes(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return "";
        }
        if (bytes.length >= 2 && bytes[0] == (byte) 0xFF && bytes[1] == (byte) 0xFE) {
            return stripNulls(new String(bytes, 2, bytes.length - 2, StandardCharsets.UTF_16LE));
        }
        if (bytes.length >= 3 && bytes[0] == (byte) 0xEF && bytes[1] == (byte) 0xBB && bytes[2] == (byte) 0xBF) {
            return stripNulls(new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8));
        }
        if (looksLikeUtf16Le(bytes)) {
            return stripNulls(new String(bytes, StandardCharsets.UTF_16LE));
        }
        // ASCII / RTF / CP949 처리
        String ms949 = stripNulls(new String(bytes, MS949));
        if (isRtf(ms949)) {
            return ms949;
        }
        String utf8 = stripNulls(new String(bytes, StandardCharsets.UTF_8));
        return utf8.indexOf('\uFFFD') >= 0 ? ms949 : utf8;
    }

    private static boolean looksLikeUtf16Le(byte[] bytes) {
        if (bytes.length < 4 || (bytes.length % 2) != 0) {
            return false;
        }
        int samplePairs = Math.min(bytes.length / 2, 40);
        int zeroHighBytes = 0;
        for (int i = 0; i < samplePairs; i++) {
            byte lo = bytes[i * 2];
            byte hi = bytes[i * 2 + 1];
            if (hi == 0 && lo >= 0x09 && lo <= 0x7E) {
                zeroHighBytes++;
            }
        }
        return zeroHighBytes >= Math.max(2, samplePairs / 3);
    }

    private static String stripNulls(String s) {
        return s == null ? "" : s.replace("\u0000", "");
    }

    static boolean isRtf(String text) {
        return text != null && text.trim().startsWith("{\\rtf");
    }

    /**
     * PB RichTextEdit RTF 문자열을 한글(CP949/Unicode) 손실 없이 평문으로 변환
     */
    static String rtfToPlainText(String rtf) {
        if (rtf == null || rtf.isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        ByteArrayOutputStream hexBuf = new ByteArrayOutputStream();
        int len = rtf.length();
        int skipGroupDepth = -1;
        int depth = 0;
        int ucSkip = 1;

        for (int i = 0; i < len; i++) {
            char ch = rtf.charAt(i);

            if (ch == '{') {
                flushHexBuffer(hexBuf, out);
                depth++;
                if (skipGroupDepth < 0 && isSkippableDestination(rtf, i + 1)) {
                    skipGroupDepth = depth;
                }
                continue;
            }
            if (ch == '}') {
                flushHexBuffer(hexBuf, out);
                if (depth == skipGroupDepth) {
                    skipGroupDepth = -1;
                }
                depth = Math.max(0, depth - 1);
                continue;
            }
            if (skipGroupDepth >= 0) {
                continue;
            }
            if (ch == '\r' || ch == '\n') {
                continue;
            }
            if (ch != '\\') {
                flushHexBuffer(hexBuf, out);
                out.append(ch);
                continue;
            }

            // 백슬래시 제어 시퀀스 처리
            if (i + 1 >= len) {
                break;
            }
            char next = rtf.charAt(++i);
            if (next == '\\' || next == '{' || next == '}') {
                flushHexBuffer(hexBuf, out);
                out.append(next);
            } else if (next == '\'') {
                if (i + 2 < len) {
                    int b = parseHexByte(rtf.charAt(i + 1), rtf.charAt(i + 2));
                    if (b >= 0) {
                        hexBuf.write(b);
                        i += 2;
                    }
                }
            } else if (next == '~') {
                flushHexBuffer(hexBuf, out);
                out.append(' ');
            } else if (next == '-' || next == '_') {
                flushHexBuffer(hexBuf, out);
                if (next == '_') out.append('-');
            } else if (next == '\r' || next == '\n') {
                flushHexBuffer(hexBuf, out);
                out.append('\n');
            } else if (Character.isLetter(next)) {
                int wordStart = i;
                while (i + 1 < len && Character.isLetter(rtf.charAt(i + 1))) {
                    i++;
                }
                String word = rtf.substring(wordStart, i + 1);

                // 선택적 숫자 파라미터
                int numStart = i + 1;
                if (numStart < len && (rtf.charAt(numStart) == '-' || Character.isDigit(rtf.charAt(numStart)))) {
                    i++;
                    while (i + 1 < len && Character.isDigit(rtf.charAt(i + 1))) {
                        i++;
                    }
                }
                String numStr = (i >= numStart) ? rtf.substring(numStart, i + 1) : null;

                // 제어어 뒤 구분 공백 1칸 소비
                if (i + 1 < len && rtf.charAt(i + 1) == ' ') {
                    i++;
                }

                if ("u".equals(word) && numStr != null) {
                    flushHexBuffer(hexBuf, out);
                    try {
                        int codePoint = Integer.parseInt(numStr);
                        if (codePoint < 0) codePoint += 65536;
                        out.append((char) codePoint);
                    } catch (NumberFormatException ignored) {}
                    // RTF unicode 제어어 뒤 대체 문자 ucSkip개 스킵
                    for (int s = 0; s < ucSkip && i + 1 < len; s++) {
                        if (rtf.charAt(i + 1) == '\\' && i + 3 < len && rtf.charAt(i + 2) == '\'') {
                            i += 4;
                        } else if (rtf.charAt(i + 1) != '{' && rtf.charAt(i + 1) != '}') {
                            i++;
                        }
                    }
                } else if ("uc".equals(word) && numStr != null) {
                    try {
                        ucSkip = Math.max(0, Integer.parseInt(numStr));
                    } catch (NumberFormatException ignored) {}
                } else if ("par".equals(word) || "line".equals(word)) {
                    flushHexBuffer(hexBuf, out);
                    out.append('\n');
                } else if ("tab".equals(word)) {
                    flushHexBuffer(hexBuf, out);
                    out.append('\t');
                } else {
                    flushHexBuffer(hexBuf, out);
                }
            }
        }
        flushHexBuffer(hexBuf, out);

        // 끝부분 여분 개행 정리
        String result = out.toString();
        if (result.endsWith("\n")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    private static boolean isSkippableDestination(String rtf, int pos) {
        if (pos >= rtf.length()) return false;
        String sub = rtf.substring(pos, Math.min(rtf.length(), pos + 24));
        return sub.startsWith("\\*")
                || sub.startsWith("\\fonttbl")
                || sub.startsWith("\\colortbl")
                || sub.startsWith("\\stylesheet")
                || sub.startsWith("\\info")
                || sub.startsWith("\\pict")
                || sub.startsWith("\\header")
                || sub.startsWith("\\footer")
                || sub.startsWith("\\listtable")
                || sub.startsWith("\\listoverridetable")
                || sub.startsWith("\\generator");
    }

    private static void flushHexBuffer(ByteArrayOutputStream hexBuf, StringBuilder out) {
        if (hexBuf.size() > 0) {
            out.append(new String(hexBuf.toByteArray(), MS949));
            hexBuf.reset();
        }
    }

    private static int parseHexByte(char hi, char lo) {
        int h = Character.digit(hi, 16);
        int l = Character.digit(lo, 16);
        return (h < 0 || l < 0) ? -1 : ((h << 4) | l);
    }

    /**
     * 평문을 PowerBuilder 12.6 RichTextEdit 호환 Korean RTF로 인코딩
     */
    static String plainTextToRtf(String text) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\\rtf1\\ansi\\ansicpg949\\deff0{\\fonttbl{\\f0\\fnil\\fcharset129 \\'b8\\'bc\\'c0\\'ba \\'b0\\'ed\\'b5\\'f1;}}\r\n");
        sb.append("\\viewkind4\\uc1\\pard\\lang1042\\f0\\fs20 ");

        String normalized = text.replace("\r\n", "\n").replace("\r", "\n");
        for (int i = 0; i < normalized.length(); i++) {
            char ch = normalized.charAt(i);
            if (ch == '\\') {
                sb.append("\\\\");
            } else if (ch == '{') {
                sb.append("\\{");
            } else if (ch == '}') {
                sb.append("\\}");
            } else if (ch == '\n') {
                sb.append("\\par\r\n");
            } else if (ch == '\t') {
                sb.append("\\tab ");
            } else if (ch >= 0x20 && ch <= 0x7E) {
                sb.append(ch);
            } else {
                byte[] cp949 = String.valueOf(ch).getBytes(MS949);
                if (cp949.length > 0 && new String(cp949, MS949).equals(String.valueOf(ch))) {
                    for (byte b : cp949) {
                        sb.append(String.format("\\'%02x", b & 0xFF));
                    }
                } else {
                    sb.append("\\u").append((int) ch).append('?');
                }
            }
        }
        sb.append("\\par\r\n}");
        return sb.toString();
    }
}
