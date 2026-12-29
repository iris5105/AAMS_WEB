package com.kfp.aams.config;

import com.kfp.aams.security.Corp1700MaskingSupport;
import java.sql.Statement;
import java.util.Properties;
import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Plugin;
import org.apache.ibatis.plugin.Signature;
import org.apache.ibatis.session.ResultHandler;
import org.springframework.stereotype.Component;

/**
 * MyBatis SELECT 결과 마스킹 인터셉터.
 * 회사그룹(corp_gr)이 1700인 경우, 조회 결과 중 enc_acct_no / fund_nm 및 지정 필드를
 * 앞 1자리만 노출하고 나머지는 '*'로 마스킹한다.
 */
@Component
@Intercepts({
    @Signature(type = StatementHandler.class, method = "query", args = {Statement.class, ResultHandler.class})
})
public class MybatisCorp1700MaskingInterceptor implements Interceptor {

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        Object result = invocation.proceed();
        if (result == null) {
            return null;
        }

        Object sqlParam = null;
        if (invocation.getTarget() instanceof StatementHandler statementHandler) {
            BoundSql boundSql = statementHandler.getBoundSql();
            if (boundSql != null) {
                sqlParam = boundSql.getParameterObject();
            }
        }

        if (Corp1700MaskingSupport.isCorpGr1700(sqlParam)) {
            Corp1700MaskingSupport.maskObjectGraph(result);
        }

        return result;
    }

    @Override
    public Object plugin(Object target) {
        return Plugin.wrap(target, this);
    }

    @Override
    public void setProperties(Properties properties) {
    }
}
