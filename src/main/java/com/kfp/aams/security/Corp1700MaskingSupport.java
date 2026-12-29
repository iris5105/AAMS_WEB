package com.kfp.aams.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 회사그룹(corp_gr)이 1700인 경우 조회 결과의 공통 대상 컬럼과 명시적으로 지정한 DTO 필드를
 * 앞 1자리만 남기고 나머지를 '*'로 마스킹하는 공통 유틸리티.
 */
public final class Corp1700MaskingSupport {

    public static final String TARGET_CORP_GR = "1700";

    @Target(ElementType.FIELD)
    @Retention(RetentionPolicy.RUNTIME)
    public @interface MaskedField {
    }

    private Corp1700MaskingSupport() {
    }

    /**
     * 현재 요청/인증/SQL 파라미터 기준으로 회사그룹이 1700인지 판별한다.
     */
    public static boolean isCorpGr1700(Object sqlParameterObject) {
        return TARGET_CORP_GR.equals(extractFromSqlParameter(sqlParameterObject))
                || TARGET_CORP_GR.equals(resolveCurrentCorpGr(sqlParameterObject));
    }

    /**
     * 현재 요청/인증 기준으로 회사그룹이 1700인지 판별한다.
     */
    public static boolean isCorpGr1700() {
        return isCorpGr1700(null);
    }

    public static String resolveCurrentCorpGr(Object sqlParameterObject) {
        // 1. HTTP 요청 파라미터 / 쿠키 확인
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest request = attrs.getRequest();
                if (request != null) {
                    String fromParam = extractFromRequestParams(request);
                    if (!fromParam.isEmpty()) {
                        return fromParam;
                    }
                    String fromCookie = extractFromCookies(request);
                    if (!fromCookie.isEmpty()) {
                        return fromCookie;
                    }
                }
            }
        } catch (Exception ignored) {
        }

        // 2. MyBatis SQL 파라미터 확인
        String fromSqlParam = extractFromSqlParameter(sqlParameterObject);
        if (!fromSqlParam.isEmpty()) {
            return fromSqlParam;
        }

        // 3. Spring Security 인증 주체(UserPrincipal) 확인
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal) {
                if (principal.getCorpGr() != null && !principal.getCorpGr().isBlank()) {
                    return cleanCorpGr(principal.getCorpGr());
                }
            }
        } catch (Exception ignored) {
        }

        return "";
    }

    /**
     * 대상 컬럼/필드명 여부 판별 (enc_acct_no / encAcctNo, fund_nm / fundNm).
     */
    public static boolean isMaskTargetField(String fieldName) {
        if (fieldName == null || fieldName.isBlank()) {
            return false;
        }
        String normalized = fieldName.replace("_", "").toLowerCase(Locale.ROOT);
        return "encacctno".equals(normalized) || "fundnm".equals(normalized);
    }

    /**
     * 앞 1자리만 노출하고 나머지 문자는 모두 '*'로 마스킹한다.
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

    public static boolean isMaskedValue(String value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        int firstLength = Character.charCount(value.codePointAt(0));
        return value.length() > firstLength && value.chars().skip(firstLength).allMatch(ch -> ch == '*');
    }

    /**
     * MyBatis SELECT 결과 객체(List, Map, DTO 등)를 순회하며 대상 필드를 마스킹한다.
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
                    entry.setValue(maskKeepFirstChar(strVal));
                } else {
                    maskRecursive(valObj, visited);
                }
            }
            return;
        }

        // 프로젝트 도메인 DTO/POJO 필드 순회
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
                    if (fieldVal instanceof String strVal
                            && (isMaskTargetField(field.getName()) || field.isAnnotationPresent(MaskedField.class))) {
                        field.set(obj, maskKeepFirstChar(strVal));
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
                || obj instanceof java.util.Date
                || obj instanceof java.time.temporal.Temporal
                || obj instanceof byte[];
    }

    private static String extractFromRequestParams(HttpServletRequest request) {
        for (Map.Entry<String, String[]> entry : request.getParameterMap().entrySet()) {
            if (isCorpGrKey(entry.getKey()) && entry.getValue() != null) {
                for (String val : entry.getValue()) {
                    String cleaned = cleanCorpGr(val);
                    if (!cleaned.isEmpty()) {
                        return cleaned;
                    }
                }
            }
        }
        return "";
    }

    private static String extractFromCookies(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return "";
        }
        for (String targetName : new String[] { "savedCorpGr", "corpGr" }) {
            for (Cookie cookie : cookies) {
                if (targetName.equals(cookie.getName()) && cookie.getValue() != null && !cookie.getValue().isBlank()) {
                    String decoded = URLDecoder.decode(cookie.getValue(), StandardCharsets.UTF_8);
                    String cleaned = cleanCorpGr(decoded);
                    if (!cleaned.isEmpty()) {
                        return cleaned;
                    }
                }
            }
        }
        return "";
    }

    private static String extractFromSqlParameter(Object paramObj) {
        if (paramObj == null) {
            return "";
        }
        if (paramObj instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() != null && isCorpGrKey(entry.getKey().toString()) && entry.getValue() != null) {
                    String cleaned = cleanCorpGr(entry.getValue().toString());
                    if (!cleaned.isEmpty()) {
                        return cleaned;
                    }
                }
            }
            return "";
        }
        try {
            MetaObject meta = SystemMetaObject.forObject(paramObj);
            for (String prop : new String[] { "corpGr", "corp_gr" }) {
                if (meta.hasGetter(prop)) {
                    Object val = meta.getValue(prop);
                    if (val != null) {
                        String cleaned = cleanCorpGr(val.toString());
                        if (!cleaned.isEmpty()) {
                            return cleaned;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    private static boolean isCorpGrKey(String key) {
        if (key == null) {
            return false;
        }
        String normalized = key.replace("_", "").toLowerCase(Locale.ROOT);
        return "corpgr".equals(normalized) || "savedcorpgr".equals(normalized);
    }

    private static String cleanCorpGr(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.contains(",")) {
            trimmed = trimmed.split(",")[0].trim();
        }
        return trimmed;
    }
}
