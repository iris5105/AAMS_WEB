package com.kfp.aams.common.jasper;

import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.CompanyGroupAuthorizationService;
import com.kfp.aams.security.UserPrincipal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CommonJasperReportControllerTest {
    @Test
    void alternateReportKeysRetainProgramAndCompanyAuthorization() throws Exception {
        var provider = mock(JasperReportProvider.class);
        when(provider.getReportKeys()).thenReturn(Set.of("admin_table_a4", "admin_table_rd"));
        when(provider.getRequiredProgramId()).thenReturn("W_ADMIN_TABLE");
        when(provider.generate(any())).thenReturn(
                new RdReportService.ExportResult(new byte[]{1}, "layout.html", "text/html"));
        var menus = mock(MenuService.class);
        var controller = new CommonJasperReportController(
                new CommonJasperReportService(List.of(provider)), menus, new CompanyGroupAuthorizationService());
        var user = new UserPrincipal("report-user", "1234");

        assertThat(controller.preview(null, "admin_table_a4", "1234", "html", Map.of(), null, null)
                .getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(controller.preview(user, "admin_table_a4", "1234", "html", Map.of(), null, null)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        verify(provider, never()).generate(any());

        when(menus.getPermittedPgmSet("report-user", null)).thenReturn(Set.of("W_ADMIN_TABLE"));
        assertThat(controller.exportPost(user, Map.of("reportKey", "admin_table_rd", "corpGr", "9999"),
                null, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        verify(provider, never()).generate(any());

        assertThat(controller.preview(user, "ADMIN_TABLE_RD", "1234", "html", Map.of(), null, null)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(provider).generate(any());
    }
}
