package com.kfp.aams.common.jasper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kfp.aams.common.service.RdReportService;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CommonJasperReportServiceTest {

    @Test
    void routesByReportKeyCaseInsensitivelyAndSupportsAliases() throws Exception {
        JasperReportProvider stubProvider = new JasperReportProvider() {
            @Override
            public String getReportKey() {
                return "ja020k";
            }

            @Override
            public Set<String> getReportKeys() {
                return Set.of("ja020k", "ja020k_1110");
            }

            @Override
            public RdReportService.ExportResult generate(JasperReportRequest request) {
                String payload = request.getReportKey() + "|" + request.getCorpGr() + "|" + request.get("seriesGb");
                return new RdReportService.ExportResult(
                        payload.getBytes(StandardCharsets.UTF_8), "test.html", "text/html; charset=UTF-8");
            }
        };

        CommonJasperReportService service = new CommonJasperReportService(List.of(stubProvider));

        RdReportService.ExportResult res = service.generate(
                new JasperReportRequest("JA020K_1110", "2402", "html", Map.of("seriesGb", "1110")));
        assertThat(new String(res.getData(), StandardCharsets.UTF_8)).isEqualTo("JA020K_1110|2402|1110");

        assertThatThrownBy(() -> service.generate(new JasperReportRequest("unknown_key", "2402", "html", Map.of())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("등록되지 않은 JasperReports 구분자");
    }
}
