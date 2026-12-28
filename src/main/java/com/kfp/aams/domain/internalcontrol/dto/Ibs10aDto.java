package com.kfp.aams.domain.internalcontrol.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Data;

@Data
public class Ibs10aDto {
    private LocalDate ymd, sicsYmd, inchulYmd;
    private String fundCd, sellCo, xxFundCd, xxSellCo;
    private BigDecimal account, aek;
    private String rowStatus;
    private Key original;

    public record Key(LocalDate ymd, String fundCd, String sellCo, LocalDate sicsYmd) {}
}
