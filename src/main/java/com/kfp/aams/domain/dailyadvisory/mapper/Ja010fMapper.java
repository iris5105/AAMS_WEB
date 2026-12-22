package com.kfp.aams.domain.dailyadvisory.mapper;

import com.kfp.aams.domain.dailyadvisory.dto.Ja010fDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * MyBatis Mapper for w_ja010f (예수금잔액LOAD)
 * Query joins SHT0YE + SZM0IA (d_ja010f1.srd)
 */
@Mapper
public interface Ja010fMapper {

    int mergeBalance(@Param("corp") String corp, @Param("ymd") LocalDate ymd,
                     @Param("broker") String broker,
                     @Param("row") com.kfp.aams.domain.dailyadvisory.service.Ja010fImport.Balance row);

    List<Ja010fDto> selectJa010fList(@Param("corpGr") String corpGr,
                                     @Param("trYmd") LocalDate trYmd,
                                     @Param("trCoCd") String trCoCd);

    List<String> selectJa010fDates(@Param("corpGr") String corpGr);
}
