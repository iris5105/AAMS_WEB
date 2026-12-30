package com.kfp.aams.domain.foreignassetmanagement.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

public final class Ja036iReportDto {

    private Ja036iReportDto() {
    }

    @Getter
    @Setter
    public static class Applicant {
        private String companyName;
        private String ceoNm;
        private String idno;
        private String telNo;
        private String address1;
        private String fundNm;
        private String fstSeoljYmd;
        private String sanghwYmd;
    }

    @Getter
    @Setter
    public static class Amounts {
        private BigDecimal e0101;
        private BigDecimal e0102;
        private BigDecimal e0103;
        private BigDecimal e0104;
        private BigDecimal e0105;
        private BigDecimal e0106;
        private BigDecimal e0107;
        private BigDecimal e0108;
    }

    @Getter
    @Setter
    public static class Detail {
        private LocalDate ymd;
        private String soGubun;
        private String napKookga;
        private BigDecimal wonGwaAek;
        private BigDecimal saeYul;
        private BigDecimal saeAek;
        private BigDecimal gongSaeAek;
        private BigDecimal gongDaeAek;
    }
}
