package com.kfp.aams.domain.foreignassetmanagement.mapper;

import com.kfp.aams.domain.foreignassetmanagement.dto.Ja036eDto;
import com.kfp.aams.domain.foreignassetmanagement.dto.Ja036eReportRowDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * W_JA036E 펀드별 배당내역(리포트) Mapper (d_ja036e)
 */
@Mapper
public interface Ja036eMapper {

    List<Ja036eDto> selectList(@Param("corpGr") String corpGr,
                               @Param("mgCd") String mgCd,
                               @Param("ymd") String ymd);

    void prepareReport(@Param("corpGr") String corpGr, @Param("rtKey") String rtKey,
                       @Param("ymd") LocalDate ymd, @Param("fundCd") String fundCd);

    List<Ja036eReportRowDto> selectReportRows(@Param("corpGr") String corpGr, @Param("rtKey") String rtKey);

    String selectReportCompanyName(@Param("corpGr") String corpGr);
}
