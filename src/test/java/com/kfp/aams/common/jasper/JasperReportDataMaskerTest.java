package com.kfp.aams.common.jasper;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class JasperReportDataMaskerTest {

    @Test
    void identifiesTargetFieldNames() {
        assertThat(JasperReportDataMasker.isMaskTargetField("fund_nm")).isTrue();
        assertThat(JasperReportDataMasker.isMaskTargetField("fundNm")).isTrue();
        assertThat(JasperReportDataMasker.isMaskTargetField("FUND_NM")).isTrue();
        assertThat(JasperReportDataMasker.isMaskTargetField("FUND_NM_DISPLAY")).isTrue();
        assertThat(JasperReportDataMasker.isMaskTargetField("acct_no")).isTrue();
        assertThat(JasperReportDataMasker.isMaskTargetField("acctNo")).isTrue();
        assertThat(JasperReportDataMasker.isMaskTargetField("ACCT_NO")).isTrue();
        assertThat(JasperReportDataMasker.isMaskTargetField("enc_acct_no")).isTrue();
        assertThat(JasperReportDataMasker.isMaskTargetField("encAcctNo")).isTrue();
        assertThat(JasperReportDataMasker.isMaskTargetField("enc_jumin")).isTrue();
        assertThat(JasperReportDataMasker.isMaskTargetField("userEnc")).isTrue();

        assertThat(JasperReportDataMasker.isMaskTargetField("fundCd")).isFalse();
        assertThat(JasperReportDataMasker.isMaskTargetField("currency")).isFalse();
        assertThat(JasperReportDataMasker.isMaskTargetField("sequence")).isFalse();
        assertThat(JasperReportDataMasker.isMaskTargetField("reference")).isFalse();
        assertThat(JasperReportDataMasker.isMaskTargetField("percent")).isFalse();
    }

    @Test
    void appliesCorpPrefixRuleOnlyToFundNm() {
        // fund_nm: 앞 3글자가 (주)인 경우 (주) 다음 글자까지 유지
        assertThat(JasperReportDataMasker.maskValue("fund_nm", "(주)교보에스비아이저축은행")).isEqualTo("(주)교**********");
        assertThat(JasperReportDataMasker.maskValue("fundNm", "(주) 삼성전자")).isEqualTo("(주) 삼***");
        assertThat(JasperReportDataMasker.maskValue("FUND_NM_DISPLAY", "(주)교")).isEqualTo("(주)교");
        assertThat(JasperReportDataMasker.maskValue("fund_nm", "(주)")).isEqualTo("(주)");
        assertThat(JasperReportDataMasker.maskValue("fund_nm", "뉴시스")).isEqualTo("뉴**");

        // acct_no / enc 컬럼: (주)로 시작하더라도 무조건 첫 1글자만 유지
        assertThat(JasperReportDataMasker.maskValue("acct_no", "(주)1234")).isEqualTo("(******");
        assertThat(JasperReportDataMasker.maskValue("enc_acct_no", "(주)테스트")).isEqualTo("(*****");
        assertThat(JasperReportDataMasker.maskValue("acctNo", "123-456-7890")).isEqualTo("1***********");
        assertThat(JasperReportDataMasker.maskValue("acctNo", "A")).isEqualTo("A");
        assertThat(JasperReportDataMasker.maskValue("acctNo", "")).isEqualTo("");
        assertThat(JasperReportDataMasker.maskValue("acctNo", null)).isNull();
    }

    @Test
    void masksParametersAndNestedDtoGraph() {
        Map<String, Object> params = new HashMap<>();
        params.put("FUND_NM", "(주)교보에스비아이저축은행");
        params.put("ACCT_NO", "110-123-456789");
        params.put("ENC_REG_NO", "(주)900101");
        params.put("REPORT_TITLE", "자산명세표");

        SampleRow row = new SampleRow("F001", "(주)뉴시스", "999-888-777", "(주)ENCVALUE", "일반텍스트");
        JasperReportDataMasker.maskObjectGraph(params);
        JasperReportDataMasker.maskObjectGraph(List.of(row));

        assertThat(params.get("FUND_NM")).isEqualTo("(주)교**********");
        assertThat(params.get("ACCT_NO")).isEqualTo("1*************");
        assertThat(params.get("ENC_REG_NO")).isEqualTo("(********");
        assertThat(params.get("REPORT_TITLE")).isEqualTo("자산명세표");

        assertThat(row.fundCd).isEqualTo("F001");
        assertThat(row.fundNm).isEqualTo("(주)뉴**");
        assertThat(row.acctNo).isEqualTo("9**********");
        assertThat(row.encData).isEqualTo("(**********");
        assertThat(row.memo).isEqualTo("일반텍스트");
    }

    static class SampleRow {
        String fundCd;
        String fundNm;
        String acctNo;
        String encData;
        String memo;

        SampleRow(String fundCd, String fundNm, String acctNo, String encData, String memo) {
            this.fundCd = fundCd;
            this.fundNm = fundNm;
            this.acctNo = acctNo;
            this.encData = encData;
            this.memo = memo;
        }
    }
}
