package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010qReportData;
import com.kfp.aams.domain.dailyadvisory.mapper.Ja010qMapper;
import com.kfp.aams.domain.dailyadvisory.mapper.Uzm0hyMapper;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class Ja010qJasperReportServiceTest {
    private static final LocalDate FROM = LocalDate.of(2025, 12, 31);
    private static final LocalDate AS_OF = LocalDate.of(2026, 12, 29);
    private final Ja010qMapper mapper = mock(Ja010qMapper.class);
    private final Uzm0hyMapper companyMapper = mock(Uzm0hyMapper.class);
    private final Ja010qJasperReportService service =
            new Ja010qJasperReportService(mapper, companyMapper, new KoreanReportFontResolver());

    @Test
    void rendersBothOriginalGeneralFeeFormulas() throws Exception {
        Ja010qReportData.Contract contract = contract("++");
        contract.setPrincipal(new BigDecimal("1000000"));
        contract.setNav(new BigDecimal("1205000"));
        contract.setSuccessPer(new BigDecimal("20"));
        when(mapper.selectReportContract("2402", "1000", AS_OF)).thenReturn(contract);

        String html = new String(service.generateReport("2402", "1000", FROM, AS_OF, "html").getData(),
                StandardCharsets.UTF_8);

        assertThat(html).contains("최종 수수료 정산내역", "205,000", "40,000", "30,000")
                .doesNotContain("공모주 거래내역 및 순손익");
    }

    @Test
    void rendersIpoSettlementAndTradeTotalsAndExportsFiles() throws Exception {
        when(mapper.selectReportContract("2402", "1000", AS_OF)).thenReturn(contract("+J"));
        Ja010qReportData.Commission commission = new Ja010qReportData.Commission();
        commission.setCommission(new BigDecimal("90000"));
        when(mapper.selectReportCommission("2402", "1000", AS_OF)).thenReturn(commission);
        Ja010qReportData.Trade trade = new Ja010qReportData.Trade();
        trade.setTradeDate(AS_OF);
        trade.setSecurityName("테스트 종목");
        trade.setNetProfit(new BigDecimal("12345"));
        when(mapper.selectReportTrades("2402", "1000", FROM, AS_OF)).thenReturn(List.of(trade, trade));

        String html = new String(service.generateReport("2402", "1000", FROM, AS_OF, "html").getData(),
                StandardCharsets.UTF_8);
        assertThat(html).contains("성과수수료 정산내역", "90,000", "공모주 거래내역 및 순손익", "테스트 종목", "24,690")
                .doesNotContain("최종 수수료 정산내역");
        assertThat(service.generateReport("2402", "1000", FROM, AS_OF, "pdf").getData())
                .startsWith((byte) '%', (byte) 'P', (byte) 'D', (byte) 'F');
        for (String type : List.of("xlsx", "docx", "pptx")) {
            var response = service.generateReport("2402", "1000", FROM, AS_OF, type);
            assertThat(response.getFilename()).endsWith("." + type);
            assertThat(response.getData()).startsWith((byte) 'P', (byte) 'K');
        }
    }

    private Ja010qReportData.Contract contract(String type) {
        Ja010qReportData.Contract contract = new Ja010qReportData.Contract();
        contract.setTargetJasan(type);
        contract.setFundNm("테스트 계좌");
        contract.setContractDate(FROM.toString());
        return contract;
    }
}
