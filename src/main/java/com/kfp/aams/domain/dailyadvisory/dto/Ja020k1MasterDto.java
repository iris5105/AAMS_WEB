package com.kfp.aams.domain.dailyadvisory.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.kfp.aams.security.Corp1700MaskingSupport.MaskedField;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Data;

/** W_JA020K1 마스터 그리드 조회 결과. */
@Data
public class Ja020k1MasterDto {
    private String corpGr;
    private String encAcctNo;
    @MaskedField
    private String acctNo;
    private String fundCd;
    private String fundNm;
    private String typeGb;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate fstSeoljYmd;

    private BigDecimal sintakGigan;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate bfGyulYmd;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate afGyulYmd;

    private String targetJasan;
    private BigDecimal gyulGi;
    private String haejiGb;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate haejiYmd;

    private BigDecimal reSeoljYear;
    private BigDecimal reSeoljAek;
    private String mgCd;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate reSeoljYmd;

    private String seriesGb;
    private String gugan;
}
