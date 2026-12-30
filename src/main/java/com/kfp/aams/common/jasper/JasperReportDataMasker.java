package com.kfp.aams.common.jasper;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * JasperReports 전달 데이터(파라미터 및 행 DTO/Map) 공통 마스킹 유틸리티.
 * - 대상 컬럼/필드/파라미터명: fund_nm, acct_no, enc 포함 항목
 * - 마스킹 규칙:
 *   1) fund_nm 계열이면서 앞 3글자가 "(주)"인 경우: "(주)" 다음 첫 글자까지 노출하고 나머지는 '*'로 마스킹
 *      예) "(주)교보에스비아이저축은행" -> "(주)교**********"
 *   2) 그 외(일반 fund_nm, acct_no, enc 포함 컬럼): 첫 번째 글자만 노출하고 나머지는 '*'로 마스킹
 *      예) "뉴시스" -> "뉴**", "123-456-7890" -> "1***********"
 */
public final class JasperReportDataMasker {

    private static final String CORP_PREFIX = "(주)";

    private JasperReportDataMasker() {
    }

    /**
     * fund_nm 계열 필드/파라미터명 여부 판별.
     */
    public static boolean isFundNmField(String fieldName) {
        if (fieldName == null || fieldName.isBlank()) {
            return false;
        }
        String normalized = fieldName.replace("_", "").toLowerCase(Locale.ROOT);
        return normalized.contains("fundnm");
    }

    /**
     * 마스킹 대상 컬럼/필드/파라미터명 여부 판별.
     * - fund_nm / fundNm / FUND_NM / FUND_NM_DISPLAY 등
     * - acct_no / acctNo / ACCT_NO / enc_acct_no 등
     * - enc 포함 컬럼 (enc_*, *_enc, encAcctNo, encNo 등 — currency/sequence 등 무관 단어 오탐 방지)
     */
    public static boolean isMaskTargetField(String fieldName) {
        if (fieldName == null || fieldName.isBlank()) {
            return false;
        }
        String normalized = fieldName.replace("_", "").toLowerCase(Locale.ROOT);
        if (normalized.contains("fundnm") || normalized.contains("acctno")) {
            return true;
        }
        if (normalized.startsWith("enc") || normalized.endsWith("enc")) {
            return true;
        }
        String snake = fieldName.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
        for (String token : snake.split("[^a-z0-9]+")) {
            if ("enc".equals(token) || token.startsWith("enc")) {
                return true;
            }
        }
        return false;
    }

    /**
     * 필드/파라미터명에 따라 마스킹을 적용한다.
     * - fund_nm 계열: "(주)" 접두사 예외 규칙 적용
     * - 그 외(acct_no, enc 포함 컬럼): 첫 1글자만 유지하고 나머지 '*' 처리
     */
    public static String maskValue(String fieldName, String value) {
        if (isFundNmField(fieldName)) {
            return maskFundNm(value);
        }
        return maskKeepFirstChar(value);
    }

    /**
     * fund_nm 전용 마스킹: 앞 3글자가 "(주)"이면 "(주)" 다음 첫 글자까지 유지하고 나머지 '*' 처리.
     */
    public static String maskFundNm(String value) {
        if (value == null || value.isEmpty() || value.isBlank()) {
            return value;
        }
        if (value.startsWith(CORP_PREFIX)) {
            int idx = CORP_PREFIX.length();
            while (idx < value.length() && Character.isWhitespace(value.charAt(idx))) {
                idx++;
            }
            if (idx >= value.length()) {
                return value;
            }
            int nextCp = value.codePointAt(idx);
            int keepEnd = idx + Character.charCount(nextCp);
            int remainingCodePoints = value.codePointCount(keepEnd, value.length());
            if (remainingCodePoints <= 0) {
                return value;
            }
            return value.substring(0, keepEnd) + "*".repeat(remainingCodePoints);
        }
        return maskKeepFirstChar(value);
    }

    /**
     * 일반 마스킹: 첫 번째 글자만 유지하고 나머지는 모두 '*' 처리.
     */
    public static String maskKeepFirstChar(String value) {
        if (value == null || value.isEmpty() || value.isBlank()) {
            return value;
        }
        int totalCodePoints = value.codePointCount(0, value.length());
        if (totalCodePoints <= 1) {
            return value;
        }
        int firstCp = value.codePointAt(0);
        int firstLen = Character.charCount(firstCp);
        return value.substring(0, firstLen) + "*".repeat(totalCodePoints - 1);
    }

    /**
     * JasperReports 파라미터 맵 및 데이터 컬렉션(DTO/Map/중첩 리스트)을 순회하며 대상 필드를 마스킹한다.
     */
    public static void maskObjectGraph(Object target) {
        if (target == null) {
            return;
        }
        IdentityHashMap<Object, Boolean> visited = new IdentityHashMap<>();
        maskRecursive(target, visited);
    }

    @SuppressWarnings("unchecked")
    private static void maskRecursive(Object obj, IdentityHashMap<Object, Boolean> visited) {
        if (obj == null || isSimpleValue(obj)) {
            return;
        }
        if (visited.put(obj, Boolean.TRUE) != null) {
            return;
        }

        if (obj instanceof Collection<?> collection) {
            for (Object item : collection) {
                maskRecursive(item, visited);
            }
            return;
        }

        if (obj instanceof Object[] array) {
            for (Object item : array) {
                maskRecursive(item, visited);
            }
            return;
        }

        if (obj instanceof Map<?, ?> rawMap) {
            Map<Object, Object> map = (Map<Object, Object>) rawMap;
            for (Map.Entry<Object, Object> entry : map.entrySet()) {
                Object keyObj = entry.getKey();
                Object valObj = entry.getValue();
                if (keyObj != null && isMaskTargetField(keyObj.toString()) && valObj instanceof String strVal) {
                    entry.setValue(maskValue(keyObj.toString(), strVal));
                } else {
                    maskRecursive(valObj, visited);
                }
            }
            return;
        }

        Class<?> clazz = obj.getClass();
        String pkgName = clazz.getPackageName();
        if (!pkgName.startsWith("com.kfp.aams")) {
            return;
        }

        Class<?> current = clazz;
        while (current != null && current != Object.class) {
            for (Field field : current.getDeclaredFields()) {
                int mods = field.getModifiers();
                if (Modifier.isStatic(mods) || Modifier.isFinal(mods)) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    Object fieldVal = field.get(obj);
                    if (fieldVal == null) {
                        continue;
                    }
                    if (fieldVal instanceof String strVal && isMaskTargetField(field.getName())) {
                        field.set(obj, maskValue(field.getName(), strVal));
                    } else if (!isSimpleValue(fieldVal)) {
                        maskRecursive(fieldVal, visited);
                    }
                } catch (Exception ignored) {
                }
            }
            current = current.getSuperclass();
        }
    }

    private static boolean isSimpleValue(Object obj) {
        return obj instanceof CharSequence
                || obj instanceof Number
                || obj instanceof Boolean
                || obj instanceof Character
                || obj instanceof Enum<?>
                || obj instanceof java.time.temporal.Temporal
                || obj instanceof java.util.Date;
    }
}
