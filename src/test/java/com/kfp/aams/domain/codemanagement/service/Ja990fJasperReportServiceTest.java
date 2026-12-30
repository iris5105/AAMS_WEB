package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.domain.codemanagement.dto.Ja990fReportRowDto;
import com.kfp.aams.domain.codemanagement.mapper.Ja990fReportMapper;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class Ja990fJasperReportServiceTest {
    @Test
    void rendersEntriesAndAllShortcutsAcrossBothColumnsAndASecondShortcutPage() throws Exception {
        var mapper = mock(Ja990fReportMapper.class);
        var transactions = mock(PlatformTransactionManager.class);
        var transaction = new SimpleTransactionStatus();
        when(transactions.getTransaction(any())).thenReturn(transaction);
        var service = new Ja990fJasperReportService(mapper, transactions);

        var entry = new Ja990fReportRowDto();
        entry.setTrCd("T01");
        entry.setTrNm("입금");
        entry.setDrGwamok("1101");
        entry.setDrNm("예수금");
        entry.setCrGwamok("2201");
        entry.setCrNm("원금");
        when(mapper.selectEntries(eq("1234"), anyString())).thenReturn(List.of(entry));
        when(mapper.selectShortcuts("T01")).thenReturn(
                IntStream.rangeClosed(1, 93).mapToObj(this::shortcut).toList());

        String html = new String(service.preview("1234", "T01"), StandardCharsets.UTF_8);

        assertThat(html).contains("거래코드별 분개유형", "1101 예수금", "2201 원금",
                "거래코드별 단축식별자", "046 : 단축_046", "047 : 단축_047", "092 : 단축_092", "093 : 단축_093");
        assertThat(html.split("class=\"jrPage\"", -1)).hasSize(4);
        var key = ArgumentCaptor.forClass(String.class);
        var calls = inOrder(mapper, transactions);
        calls.verify(mapper).prepare(eq("1234"), key.capture(), eq("T01"));
        calls.verify(mapper).selectEntries("1234", key.getValue());
        calls.verify(mapper).selectShortcuts("T01");
        calls.verify(transactions).commit(transaction);
        assertThat(transaction.isRollbackOnly()).isTrue();
    }

    private Ja990fReportRowDto shortcut(int number) {
        var row = new Ja990fReportRowDto();
        row.setTrCd("T01");
        row.setTrNm("입금");
        row.setDancGb("%03d".formatted(number));
        row.setDancNm("단축_%03d".formatted(number));
        return row;
    }
}
