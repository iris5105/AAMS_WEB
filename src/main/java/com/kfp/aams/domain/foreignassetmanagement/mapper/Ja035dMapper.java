package com.kfp.aams.domain.foreignassetmanagement.mapper;

import com.kfp.aams.domain.foreignassetmanagement.dto.Ja035dCodeDto;
import com.kfp.aams.domain.foreignassetmanagement.dto.Ja035dDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * W_JA035D 해외주식 권리(배당) 등록 MyBatis 매퍼
 */
@Mapper
public interface Ja035dMapper {

    List<Ja035dDto> selectList(@Param("corpGr") String corpGr,
                               @Param("ymd") String ymd,
                               @Param("trCd") String trCd,
                               @Param("yjCd") String yjCd);

    List<Ja035dDto> selectAutoPopulateFromSym0yz(@Param("corpGr") String corpGr,
                                                 @Param("ymd") String ymd,
                                                 @Param("jmCd") String jmCd,
                                                 @Param("currency") String currency);

    List<Ja035dCodeDto> selectCodeList(@Param("corpGr") String corpGr,
                                       @Param("trCd") String trCd,
                                       @Param("ymd") String ymd);

    List<String> selectHighlightDates(@Param("corpGr") String corpGr);

    List<String> selectPastTrCds(@Param("corpGr") String corpGr,
                                 @Param("ymd") String ymd);


    String selectNextPyungaJoin(@Param("ymd") String ymd);

    Long selectMaxTrSeq(@Param("corpGr") String corpGr,
                        @Param("ymd") String ymd,
                        @Param("trCd") String trCd);

    int insertSyt0yg(Ja035dDto dto);

    int updateSyt0yg(Ja035dDto dto);

    int deleteSyt0yg(Ja035dDto dto);

    int updateEndInfo(Ja035dDto dto);
}
