package com.kfp.aams.domain.dailyadvisory.dto;

import com.kfp.aams.security.Corp1700MaskingSupport.MaskedField;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Data;

public final class Ja010qReportData {
    private Ja010qReportData() {
    }

    @Data
    public static class Contract {
        private String targetJasan;
        private String fundNm;
        private String brokerName;
        @MaskedField
        private String acctNo;
        private String basicPer;
        private String overPer;
        private String overPer2;
        private BigDecimal bmPer;
        private BigDecimal successPer;
        private String contractDate;
        private String maturityDate;
        private BigDecimal duration;
        private BigDecimal principal;
        private BigDecimal nav;
        private String settlementDate;
    }

    @Data
    public static class Commission {
        private String successRate;
        private BigDecimal realizedProfit;
        private BigDecimal unrealizedProfit;
        private BigDecimal commissionProfit;
        private BigDecimal commission;
    }

    @Data
    public static class Trade {
        private LocalDate tradeDate;
        private String securityName;
        private BigDecimal quantity;
        private BigDecimal unitPrice;
        private BigDecimal tradeAmount;
        private BigDecimal fee;
        private BigDecimal tax;
        private BigDecimal settlementAmount;
        private BigDecimal ipoFee;
        private BigDecimal netProfit;
    }
}
