package com.kfp.aams.common.jasper;

import com.kfp.aams.common.service.RdReportService;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 리포트 구분자(reportKey) 기반 공통 JasperReports 디스패처 서비스.
 * Spring 컨텍스트에 등록된 모든 {@link JasperReportProvider}를 자동 수집해 라우팅한다.
 */
@Slf4j
@Service
public class CommonJasperReportService {

    private final Map<String, JasperReportProvider> providersByKey;

    public CommonJasperReportService(List<JasperReportProvider> providers) {
        Map<String, JasperReportProvider> registry = new LinkedHashMap<>();
        if (providers != null) {
            for (JasperReportProvider provider : providers) {
                for (String key : provider.getReportKeys()) {
                    if (key != null && !key.isBlank()) {
                        String normalized = normalizeKey(key);
                        registry.put(normalized, provider);
                    }
                }
            }
        }
        this.providersByKey = Collections.unmodifiableMap(registry);
        log.info("[COMMON-JASPER] 등록된 JasperReports 구분자 ({}개): {}", registry.size(), registry.keySet());
    }

    public RdReportService.ExportResult generate(JasperReportRequest request) throws Exception {
        if (request == null || request.getReportKey().isBlank()) {
            throw new IllegalArgumentException("reportKey 파라미터가 필요합니다.");
        }
        return requireProvider(request.getReportKey()).generate(request);
    }

    public String getRequiredProgramId(String key) {
        return requireProvider(key).getRequiredProgramId();
    }

    private JasperReportProvider requireProvider(String key) {
        String normalized = normalizeKey(key);
        JasperReportProvider provider = providersByKey.get(normalized);
        if (provider == null) {
            throw new IllegalArgumentException("등록되지 않은 JasperReports 구분자입니다: " + key);
        }
        return provider;
    }

    public Set<String> getRegisteredKeys() {
        return providersByKey.keySet();
    }

    private String normalizeKey(String key) {
        return key.trim().toLowerCase(Locale.ROOT);
    }
}
