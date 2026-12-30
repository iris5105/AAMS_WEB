package com.kfp.aams.domain.foreignassetmanagement.service;

import com.kfp.aams.common.jasper.CommonJasperReportService;
import com.kfp.aams.common.jasper.JasperReportEngine;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.domain.foreignassetmanagement.dto.Ja036eReportRowDto;
import com.kfp.aams.domain.foreignassetmanagement.mapper.Ja036eMapper;
import com.kfp.aams.domain.usportfoliomodel.service.Ja032kJasperReportService;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class Ja036eJasperReportServiceTest {

    @Test
    void readsPreparedRowsUsingTheSameKeyAndRendersMaturityCurrencyAndAssetTotals() throws Exception {
        var mapper = mock(Ja036eMapper.class);
        var transactions = mock(PlatformTransactionManager.class);
        var status = new SimpleTransactionStatus();
        when(transactions.getTransaction(any())).thenReturn(status);
        when(mapper.selectReportRows(eq("1803"), anyString())).thenReturn(List.of(
                row("외화종목 A", "USD", "2027.04.01일 만기", 111),
                row("외화종목 B", "USD", "2027.04.01일 만기", 222),
                row("외화종목 C", "EUR", "del", 555)));
        when(mapper.selectReportCompanyName("1803")).thenReturn("테스트 운용");
        var service = new Ja036eJasperReportService(mapper,
                JasperReportEngine.createStandalone(new KoreanReportFontResolver()), transactions);

        var registry = new CommonJasperReportService(List.of(service, new Ja032kJasperReportService(service)));
        assertThat(registry.getRequiredProgramId("ja036e")).isEqualTo("W_JA036E");
        assertThat(registry.getRequiredProgramId("ja032k")).isEqualTo("W_JA032K");
        var request = new JasperReportRequest("ja032k", "1803", "html",
                Map.of("ymd", "20261230", "fund_cd", "F01", "fund_nm", "테스트 펀드"));
        var result = registry.generate(request);
        String html = new String(result.getData(), StandardCharsets.UTF_8);

        var order = inOrder(transactions, mapper);
        var definition = ArgumentCaptor.forClass(TransactionDefinition.class);
        order.verify(transactions).getTransaction(definition.capture());
        assertThat(definition.getValue().getPropagationBehavior())
                .isEqualTo(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        var reportKey = ArgumentCaptor.forClass(String.class);
        order.verify(mapper).prepareReport(eq("1803"), reportKey.capture(),
                eq(LocalDate.of(2026, 12, 30)), eq("F01"));
        order.verify(mapper).selectReportRows("1803", reportKey.getValue());
        order.verify(transactions).commit(status);
        assertThat(status.isRollbackOnly()).isTrue();
        assertThat(html).contains("외화종목 A", "외화종목 C", "2027.04.01일 만기", "통화(USD) 잔액",
                "외화예금 합계", "자산합계", "888", "fitLandscapeToWidth");
    }

    private Ja036eReportRowDto row(String name, String currency, String maturity, int value) {
        var row = new Ja036eReportRowDto();
        row.setC01("20");
        row.setC02("외화예금");
        row.setC04(name);
        row.setC05(currency);
        row.setCur("1외화");
        row.setMangi(maturity);
        row.setCnt(2);
        row.setN07(BigDecimal.valueOf(value));
        return row;
    }
}
