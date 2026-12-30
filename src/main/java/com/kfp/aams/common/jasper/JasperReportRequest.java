package com.kfp.aams.common.jasper;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.Getter;

/**
 * 공통 JasperReports 요청 컨텍스트.
 * 화면에서 전달한 구분자(reportKey), 회사그룹(corpGr), 출력 형식(format), 가변 파라미터를 캡슐화한다.
 */
@Getter
public class JasperReportRequest {

    private final String reportKey;
    private final String corpGr;
    private final String format;
    private final Map<String, String> params;

    public JasperReportRequest(String reportKey, String corpGr, String format, Map<String, String> params) {
        this.reportKey = reportKey != null ? reportKey.trim() : "";
        this.corpGr = corpGr != null ? corpGr.trim() : "";
        this.format = (format != null && !format.isBlank()) ? format.trim().toLowerCase(Locale.ROOT) : "pdf";
        this.params = params != null ? Collections.unmodifiableMap(new LinkedHashMap<>(params)) : Collections.emptyMap();
    }

    public String get(String key) {
        if (key == null) return null;
        String val = params.get(key);
        if (val != null) return val.trim();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue() != null ? entry.getValue().trim() : null;
            }
        }
        return null;
    }

    public String getOrDefault(String key, String defaultValue) {
        String val = get(key);
        return (val != null && !val.isBlank()) ? val : defaultValue;
    }

    public boolean getBoolean(String key) {
        String val = get(key);
        if (val == null) return false;
        return "true".equalsIgnoreCase(val) || "y".equalsIgnoreCase(val) || "1".equals(val);
    }

    public LocalDate getDate(String key) {
        String raw = get(key);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.length() >= 8) {
            return LocalDate.parse(digits.substring(0, 8), DateTimeFormatter.BASIC_ISO_DATE);
        }
        return LocalDate.parse(raw);
    }

    public List<String> getCsvList(String key) {
        String raw = get(key);
        if (raw == null || raw.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
