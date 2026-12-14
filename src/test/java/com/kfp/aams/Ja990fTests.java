package com.kfp.aams;

import com.kfp.aams.domain.codemanagement.dto.Ja990fEntryDto;
import com.kfp.aams.domain.codemanagement.dto.Ja990fJeokyoDto;
import com.kfp.aams.domain.codemanagement.dto.Ja990fMarketDto;
import com.kfp.aams.domain.codemanagement.dto.Ja990fTrDto;
import com.kfp.aams.domain.codemanagement.service.Ja990fService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
public class Ja990fTests {

    @Autowired
    private Ja990fService ja990fService;

    @Test
    @DisplayName("거래코드, 적요코드 및 상세(분개유형/시장구분) 조회 검증")
    void testTransactionsAndDetails() {
        List<Ja990fTrDto> transactions = ja990fService.getTransactions();
        assertThat(transactions).isNotNull();

        List<Ja990fJeokyoDto> descriptions = ja990fService.getDescriptions();
        assertThat(descriptions).isNotNull();

        if (!transactions.isEmpty()) {
            String trCd = transactions.get(0).getTrCd();
            List<Ja990fEntryDto> entries = ja990fService.getEntries(trCd);
            List<Ja990fMarketDto> markets = ja990fService.getMarkets(trCd);
            assertThat(entries).isNotNull();
            assertThat(markets).isNotNull();
        }
    }

    @Test
    @DisplayName("빈 파라미터 방어 검증")
    void testEmptyParams() {
        assertThat(ja990fService.getEntries("")).isEmpty();
        assertThat(ja990fService.getEntries(null)).isEmpty();
        assertThat(ja990fService.getMarkets("")).isEmpty();
        assertThat(ja990fService.getMarkets(null)).isEmpty();
    }
}
