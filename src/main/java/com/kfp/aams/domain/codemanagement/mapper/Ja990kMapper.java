package com.kfp.aams.domain.codemanagement.mapper;

import com.kfp.aams.domain.codemanagement.dto.Ja990kDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * W_JA990K (선물/옵션 종목등록) MyBatis Mapper
 */
@Mapper
public interface Ja990kMapper {

    List<Ja990kDto> selectList(@Param("corpGr") String corpGr,
                               @Param("workDate") LocalDate workDate);

    String selectIndividualKoscomCd(@Param("jasan") String jasan);

    BigDecimal selectPreclose(@Param("workDate") LocalDate workDate,
                              @Param("koscomCd") String koscomCd);

    String selectYearDaeCd(@Param("yearStr") String yearStr);

    String selectSzx0grName(@Param("grCd") String grCd,
                            @Param("sebuCd") String sebuCd);

    String selectJmCheck(@Param("baseCode") String baseCode);
}
