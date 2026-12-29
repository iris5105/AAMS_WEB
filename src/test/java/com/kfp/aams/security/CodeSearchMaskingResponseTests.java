package com.kfp.aams.security;

import com.kfp.aams.common.controller.DynamicCodeSearchController;
import com.kfp.aams.common.dto.DynamicCodeSearchDto;
import com.kfp.aams.common.mapper.DynamicCodeSearchMapper;
import com.kfp.aams.common.service.DynamicCodeSearchService;
import com.kfp.aams.config.WebConfig;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CodeSearchMaskingResponseTests {

    @Test
    void returnsThirteenSelectableRowsWithMaskedNamesForCompany1700() throws Exception {
        DynamicCodeSearchMapper mapper = mock(DynamicCodeSearchMapper.class);
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(mapper.selectCodeSearchMaster("fund_cd", 1)).thenReturn(DynamicCodeSearchDto.builder()
                .columnNm("fund_cd").columnSeq(1).headerNm("관리번호@계좌명").codeSelect("SELECT fund_cd, fund_nm FROM funds")
                .build());
        when(jdbcTemplate.query(anyString(), any(RowMapper.class)))
                .thenReturn(IntStream.range(0, 13).mapToObj(this::fund).toList());
        DynamicCodeSearchController controller =
                new DynamicCodeSearchController(new DynamicCodeSearchService(mapper, jdbcTemplate));
        mockMvc(controller).perform(get("/api/common/code-search/modal-data")
                        .param("columnNm", "fund_cd").param("seq", "1").param("corpGr", "1700"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.config.headers[0].title").value("관리번호"))
                .andExpect(jsonPath("$.list.length()").value(13))
                .andExpect(jsonPath("$.list[0].codeVal").value("F0"))
                .andExpect(jsonPath("$.list[0].fund_nm").value("테****"))
                .andExpect(jsonPath("$.list[0].codeName").value("테****"));
    }

    @Test
    void keepsNestedJsonAndDecimalPrecisionWhenMaskingInResponseAdvice() throws Exception {
        DynamicCodeSearchService service = mock(DynamicCodeSearchService.class);
        when(service.getModalData("fund_cd", 1, "1700", null, null))
                .thenReturn(Map.of("config", Map.of("columnNm", "fund_cd"), "list", List.of(fund(0))));

        String body = mockMvc(new DynamicCodeSearchController(service))
                .perform(get("/api/common/code-search/modal-data")
                        .param("columnNm", "fund_cd").param("seq", "1").param("corpGr", "1700"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.config.columnNm").value("fund_cd"))
                .andExpect(jsonPath("$.list[0].fund_nm").value("테****"))
                .andReturn().getResponse().getContentAsString();

        assertThat(body).contains("1234567890.123456789").doesNotContain("테스트계좌");
    }

    @Test
    void singleCodeLookupUsesTheMaskedNameInEveryDisplayFieldForCompany1700() throws Exception {
        DynamicCodeSearchMapper mapper = mock(DynamicCodeSearchMapper.class);
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(mapper.selectCodeSearchMaster("fund_cd", 1)).thenReturn(DynamicCodeSearchDto.builder()
                .editSelect("SELECT fund_nm FROM funds WHERE fund_cd = :arg_code").build());
        when(jdbcTemplate.query(anyString(), any(RowMapper.class))).thenReturn(List.of(Map.of("fund_nm", "테스트계좌")));
        MockMvc mvc = mockMvc(new DynamicCodeSearchController(new DynamicCodeSearchService(mapper, jdbcTemplate)));

        mvc.perform(get("/api/common/code-search/get")
                        .param("columnNm", "fund_cd").param("seq", "1").param("corpGr", "1700").param("code", "F0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fund_nm").value("테****"))
                .andExpect(jsonPath("$.code").value("F0"))
                .andExpect(jsonPath("$.codeName").value("테****"))
                .andExpect(jsonPath("$.display").value("(F0) 테****"));

        mvc.perform(get("/api/common/code-search/get")
                        .param("columnNm", "fund_cd").param("seq", "1").param("corpGr", "2402").param("code", "F0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codeName").value("테스트계좌"));
    }

    private MockMvc mockMvc(DynamicCodeSearchController controller) {
        return MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new Corp1700MaskingResponseBodyAdvice(new WebConfig(null, null, null, null).objectMapper()))
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .setMessageConverters(new JacksonJsonHttpMessageConverter())
                .build();
    }

    private Map<String, Object> fund(int index) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("fund_cd", "F" + index);
        row.put("fund_nm", "테스트계좌");
        row.put("re_seolj_aek", new BigDecimal("1234567890.123456789"));
        return row;
    }
}
