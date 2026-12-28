package com.kfp.aams.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.kfp.aams.domain.dailyadvisory.dto.Uzm0hyDto;
import com.kfp.aams.security.Corp1700MaskingSupport;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

class MybatisCorp1700MaskingInterceptorTest {

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
        SecurityContextHolder.clearContext();
    }

    @Test
    void masksEncAcctNoAndFundNmWhenCorpGrIs1700() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/daily/ja020k1/funds");
        request.setParameter("corpGr", "1700");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        assertThat(Corp1700MaskingSupport.isCorpGr1700()).isTrue();

        Uzm0hyDto dto = Uzm0hyDto.builder()
                .corpGr("1700")
                .fundCd("2407")
                .fundNm("머니투데이방송")
                .encAcctNo("ENC123456789")
                .acctNo("110-123-456789")
                .build();

        Map<String, Object> rowMap = new HashMap<>();
        rowMap.put("ENC_ACCT_NO", "999888777");
        rowMap.put("fund_nm", "뉴시스");
        rowMap.put("FUND_CD", "F001");

        List<Object> rows = new ArrayList<>();
        rows.add(dto);
        rows.add(rowMap);

        Corp1700MaskingSupport.maskObjectGraph(rows);

        assertThat(dto.getFundNm()).isEqualTo("머******");
        assertThat(dto.getEncAcctNo()).isEqualTo("E***********");
        assertThat(dto.getFundCd()).isEqualTo("2407");
        assertThat(dto.getAcctNo()).isEqualTo("110-123-456789");

        assertThat(rowMap.get("ENC_ACCT_NO")).isEqualTo("9********");
        assertThat(rowMap.get("fund_nm")).isEqualTo("뉴**");
        assertThat(rowMap.get("FUND_CD")).isEqualTo("F001");

        // 멱등성 확인 (재호출해도 동일 결과)
        Corp1700MaskingSupport.maskObjectGraph(rows);
        assertThat(dto.getFundNm()).isEqualTo("머******");
        assertThat(dto.getEncAcctNo()).isEqualTo("E***********");
    }

    @Test
    void doesNotMaskWhenCorpGrIsNot1700() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/daily/ja020k1/funds");
        request.setParameter("corpGr", "2402");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        assertThat(Corp1700MaskingSupport.isCorpGr1700()).isFalse();
    }
}
