package com.kfp.aams.security;

import com.kfp.aams.config.MybatisCorp1700MaskingInterceptor;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010bMasterDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010eImportFundDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1MasterDto;
import com.kfp.aams.domain.dailyadvisory.entity.Szm0ia;
import com.kfp.aams.domain.dailyadvisory.entity.Szm0iaId;
import com.kfp.aams.domain.dailyadvisory.mapper.querydsl.Ja010bQueryDslRepository;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.ResultHandler;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class Corp1700AccountMaskingTests {

    @Test
    void masksBothAccountFieldsAndFundNameForCompany1700() throws Throwable {
        Ja010bMasterDto row = accountRow();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("savedCorpGr", "2402"));
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        try {
            runQuery("1700", List.of(row));
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }

        assertThat(row.getAcctNo()).isEqualTo("1*********");
        assertThat(row.getEncAcctNo()).isEqualTo("c*********");
        assertThat(row.getFundNm()).isEqualTo("테****");
    }

    @Test
    void preservesOtherCompaniesAndUnmarkedAccountAliases() throws Throwable {
        Ja010bMasterDto otherCompany = accountRow();
        runQuery("2402", List.of(otherCompany));
        assertThat(otherCompany.getAcctNo()).isEqualTo("123-456789");

        Ja010eImportFundDto importRow = new Ja010eImportFundDto();
        importRow.setAcctNo("123-456789");
        runQuery("1700", List.of(importRow));
        assertThat(importRow.getAcctNo()).isEqualTo("123-456789");
    }

    @Test
    void masksJa020k1MasterAccountOnlyForCompany1700() throws Throwable {
        Ja020k1MasterDto masked = new Ja020k1MasterDto();
        masked.setAcctNo("123-456789");
        masked.setFundCd("1234");
        runQuery("1700", List.of(masked));

        Ja020k1MasterDto otherCompany = new Ja020k1MasterDto();
        otherCompany.setAcctNo("123-456789");
        runQuery("2402", List.of(otherCompany));

        assertThat(masked.getAcctNo()).isEqualTo("1*********");
        assertThat(masked.getFundCd()).isEqualTo("1234");
        assertThat(otherCompany.getAcctNo()).isEqualTo("123-456789");
    }

    @Test
    void updatingOtherFieldsPreservesStoredAccountAndFundName() throws Throwable {
        EntityManager em = mock(EntityManager.class);
        Szm0ia entity = Szm0ia.builder().encAcctNo("stored-account").fundNm("테스트계좌").build();
        when(em.find(Szm0ia.class, new Szm0iaId("1700", "1234"))).thenReturn(entity);
        Ja010bMasterDto row = accountRow();
        runQuery("1700", List.of(row));
        row.setSpecialNote("메모 수정");

        new Ja010bQueryDslRepository(em).updateMaster(row);

        assertThat(entity.getEncAcctNo()).isEqualTo("stored-account");
        assertThat(entity.getFundNm()).isEqualTo("테스트계좌");
        assertThat(entity.getSpecialNote()).isEqualTo("메모 수정");
    }

    @Test
    void rejectsUsingAMaskedAccountForANewContract() {
        Ja010bMasterDto row = accountRow();
        row.setAcctNo("1*********");

        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Ja010bQueryDslRepository(mock(EntityManager.class)).insertMaster(row));
    }

    private Ja010bMasterDto accountRow() {
        return Ja010bMasterDto.builder().corpGr("1700").fundCd("1234")
                .acctNo("123-456789").encAcctNo("ciphertext").fundNm("테스트계좌").build();
    }

    private void runQuery(String corpGr, List<Object> rows) throws Throwable {
        StatementHandler handler = mock(StatementHandler.class);
        Statement statement = mock(Statement.class);
        when(handler.getBoundSql()).thenReturn(
                new BoundSql(new Configuration(), "", List.of(), Map.of("corpGr", corpGr)));
        when(handler.query(statement, null)).thenReturn(rows);
        Invocation invocation = new Invocation(handler,
                StatementHandler.class.getMethod("query", Statement.class, ResultHandler.class),
                new Object[] { statement, null });

        new MybatisCorp1700MaskingInterceptor().intercept(invocation);
    }
}
