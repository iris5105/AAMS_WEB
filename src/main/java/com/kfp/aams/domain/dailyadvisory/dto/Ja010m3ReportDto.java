package com.kfp.aams.domain.dailyadvisory.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 결산현황 (W_JA010M3) OpenHTMLtoPDF 3페이지 공식 보고서용 통합 DTO
 * - 1페이지: 계약만기 및 계약변경 안내 공문
 * - 2페이지: 일임계약만기 안내문
 * - 3페이지: 투자일임계약 만기정산 성과수수료
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Ja010m3ReportDto {

    // 기본 식별/결산 정보
    private String corpGr;
    private String fundCd;
    private String fundNm;
    private String gyulYmd;          // YYYYMMDD
    private String writeYmd;         // 작성일자 (결산일 익영업일, YYYYMMDD)
    private String payDueYmd;        // 지급기한 (YYYYMMDD)
    private String inDt;             // SKT1GS.IN_DT

    // 계좌/계약 정보 (SZM0IA)
    private String productNm;        // 상품명 (기관일임 등)
    private String brokerNm;         // 증권사명 (DB금융투자 등)
    private String acctNo;           // 복호화 계좌번호
    private String fstSeoljYmd;      // 최초계약일자 (YYYYMMDD)
    private String bfGyulYmd;        // 전결산일 / 계약(갱신)일자 (YYYYMMDD)
    private String reSeoljYmd;       // 재설정일자 (YYYYMMDD)
    private String afGyulYmd;        // 후결산일 / 연장 만기일 (YYYYMMDD)
    private String targetJasan;      // 대상자산 ('+J': 주식수익 등)
    private String docNo;            // 문서번호

    // 금액/성과/보수 (SKT1GS_INDATA / SKT1GS)
    private BigDecimal contractAek;
    private BigDecimal recontractAek;
    private BigDecimal tujaAek;
    private BigDecimal tujaPj;
    private BigDecimal nav;
    private BigDecimal sonik;
    private BigDecimal pjSuikPer;
    private BigDecimal basicPer;
    private BigDecimal bmPer;
    private BigDecimal successPer;
    private BigDecimal preBasic;
    private BigDecimal basicBosu;
    private BigDecimal successBosu;
    private BigDecimal totalBosu;
    private String depositAccount;
    private String contractCondition;
    private String haejiSayu;

    // 회사 정보 (SZX0AA / SZX0AB)
    private String companyName;          // SZX0AA.COMPANY_NAME
    private String officialCompanyName;  // SZX0AB.COMPANY_NAME (주식회사 리코자산운용 등)
    private String companyAddr;          // SZX0AB.JUSO
    private String companyTel;           // SZX0AB.TEL_NO
    private String companyFax;           // SZX0AB.FAX_NO
    private String ceoNm;                // SZX0AB.CEO_NM

    // 성과수수료 정산내역 (F_COMMISSION)
    private BigDecimal realizedSonik;       // 실현손익금액(a)
    private BigDecimal unrealizedSonik;     // 미실현 손익금액(c)
    private BigDecimal commissionBaseSonik; // 정산내역 [(a+b)]
    private BigDecimal commissionAmt;       // 정산 성과수수료 금액
}
