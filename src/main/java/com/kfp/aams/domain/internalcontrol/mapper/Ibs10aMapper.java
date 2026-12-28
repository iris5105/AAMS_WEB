package com.kfp.aams.domain.internalcontrol.mapper;

import com.kfp.aams.domain.internalcontrol.dto.Ibs10aDto;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.*;

@Mapper
public interface Ibs10aMapper {
    @Select("""
        select a.ymd, a.fund_cd "fundCd", a.sell_co "sellCo", a.sics_ymd "sicsYmd",
               a.account, a.aek, b.fund_nm "xxFundCd", f_매매처명(a.sell_co) "xxSellCo",
               a.inchul_ymd "inchulYmd"
          from skt1dm a join fund_info b on b.fund_cd=a.fund_cd
         where a.ymd >= #{ymd}
         order by a.ymd,a.sell_co,a.sics_ymd,a.fund_cd
        """)
    List<Ibs10aDto> list(LocalDate ymd);

    record Choice(String code, String label) {}

    @Select("""
        select fund_cd, fund_nm from fund_info
         where ((#{day,jdbcType=DATE} is null and nvl(haeji_ymd,sysdate)>add_months(#{ymd},-12))
            or nvl(haeji_ymd,sysdate)>=#{day,jdbcType=DATE})
         order by fund_cd
        """)
    List<Choice> funds(@Param("ymd") LocalDate ymd, @Param("day") LocalDate day);

    @Select("""
        select code, f_매매처명(code) from (
            select sell_co code from fund.fund_sell_jwa
             where fund_cd=#{fund} and ymd=nvl(#{day,jdbcType=DATE},f_workdate(-1))
            union select 'KSD' from dual
        ) order by code
        """)
    List<Choice> sellers(@Param("fund") String fund, @Param("day") LocalDate day);

    @Select("""
        select distinct to_char(a.ymd,'YYYY-MM-DD') code, to_char(a.ymd,'YYYY-MM-DD') label
          from fund.sics_fund a join fund.fund_info b on a.fund_cd=nvl(b.mc_code,b.fund_cd)
         where b.fund_cd=#{fund} order by code desc
        """)
    List<Choice> days(String fund);

    String KEY = """
         where ymd=#{original.ymd} and fund_cd=#{original.fundCd} and sell_co=#{original.sellCo}
           and sics_ymd=#{original.sicsYmd} and inchul_ymd is null
        """;

    @Insert("""
        insert into skt1dm(ymd,fund_cd,sell_co,sics_ymd,account,aek)
        values(#{ymd},#{fundCd},#{sellCo},#{sicsYmd},#{account,jdbcType=NUMERIC},#{aek,jdbcType=NUMERIC})
        """)
    int insert(Ibs10aDto row);

    @Update("""
        update skt1dm set fund_cd=#{fundCd},sell_co=#{sellCo},sics_ymd=#{sicsYmd},
               account=#{account,jdbcType=NUMERIC},aek=#{aek,jdbcType=NUMERIC}
        """ + KEY)
    int update(Ibs10aDto row);

    @Delete("delete from skt1dm " + KEY)
    int delete(Ibs10aDto row);
}
