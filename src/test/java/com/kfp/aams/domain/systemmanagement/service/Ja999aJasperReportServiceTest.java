package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.common.service.JasperReportExportSupport;
import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.domain.dailyadvisory.mapper.Uzm0hyMapper;
import com.kfp.aams.domain.systemmanagement.dto.Ja999aReportRowDto;
import com.kfp.aams.domain.systemmanagement.mapper.Ja999aMapper;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class Ja999aJasperReportServiceTest {
    private static final LocalDate YMD = LocalDate.of(2026, 12, 29);
    private final Ja999aMapper mapper = mock(Ja999aMapper.class);
    private final Uzm0hyMapper companies = mock(Uzm0hyMapper.class);
    private final PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);
    private final Ja999aJasperReportService service = new Ja999aJasperReportService(
            mapper, companies, transactions, new JasperReportExportSupport(new KoreanReportFontResolver()));

    @Test
    void readsThePreparedRowsBeforeRollingBackAndRendersDifferencesInBaseUnits() throws Exception {
        var transaction = new SimpleTransactionStatus();
        when(transactions.getTransaction(any())).thenReturn(transaction);
        when(companies.selectCompanyName("1234")).thenReturn("시험운용");
        var row = new Ja999aReportRowDto();
        row.setFundCd("F001");
        row.setFundNm("시험계좌");
        row.setJwa1(new BigDecimal("2000000"));
        row.setJwa2(new BigDecimal("2250000"));
        row.setAek1(new BigDecimal("5000000"));
        row.setAek2(new BigDecimal("4375000"));
        row.setComDt("12.29 14:20:55(작업자)");
        when(mapper.selectLedgerReport(anyString())).thenReturn(List.of(row));

        var result = service.generate("1234", YMD, "%", "html");
        String html = new String(result.getData(), StandardCharsets.UTF_8);

        assertThat(result.getFilename()).isEqualTo("원장생성작업내역_20261229_시험운용.html");
        assertThat(html).contains("2026년 12월 29일 기준가 재계산 내역", "좌수(백만좌)", "순자산총액(백만원)", "F001 시험계좌",
                "2.25", "250,000", "4.375", "-625,000", "12.29 14:20:55(작업자)");
        var key = ArgumentCaptor.forClass(String.class);
        var calls = inOrder(transactions, mapper);
        calls.verify(transactions).getTransaction(argThat(definition ->
                definition.getPropagationBehavior() == TransactionDefinition.PROPAGATION_REQUIRES_NEW));
        calls.verify(mapper).prepareLedgerReport(eq("1234"), key.capture(), eq(Date.valueOf(YMD)), eq("%"));
        calls.verify(mapper).selectLedgerReport(key.getValue());
        // The real Spring transaction manager rolls back when commit sees a local rollback-only flag.
        calls.verify(transactions).commit(transaction);
        assertThat(transaction.isRollbackOnly()).isTrue();
    }

    @Test
    void rollsBackWhenThePreparedResultCannotBeRead() {
        var transaction = new SimpleTransactionStatus();
        when(transactions.getTransaction(any())).thenReturn(transaction);
        when(mapper.selectLedgerReport(anyString())).thenThrow(new IllegalStateException("조회 오류"));

        assertThatThrownBy(() -> service.generate("1234", YMD, "01", "html"))
                .isInstanceOf(IllegalStateException.class);
        inOrder(mapper, transactions).verify(transactions).rollback(transaction);
    }
}
