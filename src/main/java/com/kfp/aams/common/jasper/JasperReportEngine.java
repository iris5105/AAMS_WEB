package com.kfp.aams.common.jasper;

import com.kfp.aams.common.service.JasperReportExportSupport;
import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.common.service.RdReportService;
import java.io.InputStream;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * 공통 JasperReports 컴파일·캐싱·채우기·내보내기 엔진.
 * 모든 JasperReports 서비스가 중복 코드 없이 템플릿 컴파일 및 포맷 변환(HTML/PDF/XLSX/DOCX/PPTX)을 공유한다.
 */
@Component
@RequiredArgsConstructor
public class JasperReportEngine {

    private final JasperReportExportSupport exportSupport;
    private final Map<String, JasperReport> templateCache = new ConcurrentHashMap<>();

    /**
     * 단위 테스트 등 Spring 컨텍스트 외부에서 간편 생성할 때 사용하는 팩토리 메서드.
     */
    public static JasperReportEngine createStandalone(KoreanReportFontResolver fontResolver) {
        return new JasperReportEngine(new JasperReportExportSupport(fontResolver));
    }

    public JasperReport compile(String jrxmlPath) throws Exception {
        JasperReport cached = templateCache.get(jrxmlPath);
        if (cached != null) {
            return cached;
        }
        synchronized (this) {
            cached = templateCache.get(jrxmlPath);
            if (cached == null) {
                ClassPathResource resource = new ClassPathResource(jrxmlPath);
                try (InputStream in = resource.getInputStream()) {
                    cached = JasperCompileManager.compileReport(in);
                    templateCache.put(jrxmlPath, cached);
                }
            }
        }
        return cached;
    }

    public RdReportService.ExportResult fillAndExport(
            String jrxmlPath,
            Map<String, Object> parameters,
            Collection<?> rows,
            String baseName,
            String format) throws Exception {

        exportSupport.configureDefaultKoreanPdfFont();
        JasperReport report = compile(jrxmlPath);
        Map<String, Object> safeParams = parameters != null ? new HashMap<>(parameters) : new HashMap<>();
        Collection<?> safeRows = rows != null ? rows : Collections.emptyList();
        JasperReportDataMasker.maskObjectGraph(safeParams);
        JasperReportDataMasker.maskObjectGraph(safeRows);
        JasperPrint print = JasperFillManager.fillReport(report, safeParams, new JRBeanCollectionDataSource(safeRows));
        return exportSupport.export(print, sanitizeFilename(baseName, "report"), format);
    }

    public static String cleanCompactYmd(String raw) {
        if (raw == null) return "";
        String digits = raw.replaceAll("[^0-9]", "");
        return digits.length() >= 8 ? digits.substring(0, 8) : digits;
    }

    public static String formatDotYmd(String compact) {
        String c = cleanCompactYmd(compact);
        if (c.length() != 8) return compact != null ? compact : "";
        return c.substring(0, 4) + "." + c.substring(4, 6) + "." + c.substring(6, 8);
    }

    public static String formatKoreanYmd(String compact) {
        String c = cleanCompactYmd(compact);
        if (c.length() != 8) return compact != null ? compact : "";
        return c.substring(0, 4) + "년 " + c.substring(4, 6) + "월 " + c.substring(6, 8) + "일";
    }

    public static String sanitizeFilename(String raw, String fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        String sanitized = raw.trim().replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");
        return sanitized.isBlank() ? fallback : sanitized;
    }
}
