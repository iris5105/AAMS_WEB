package com.kfp.aams.domain.foreignassetmanagement.mapper;

import com.kfp.aams.domain.foreignassetmanagement.dto.Ja035eCodeDto;
import com.kfp.aams.domain.foreignassetmanagement.dto.Ja035eDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * W_JA035E 해외주식 권리(증자/분할/기타) 등록 MyBatis 매퍼
 */
@Mapper
public interface Ja035eMapper {

    List<Ja035eDto> selectList(@Param("corpGr") String corpGr,
                               @Param("ymd") String ymd,
                               @Param("trCd") String trCd,
                               @Param("yjCd") String yjCd);

    List<Ja035eDto> selectG92List(@Param("corpGr") String corpGr,
                                  @Param("ymd") String ymd,
                                  @Param("trCd") String trCd,
                                  @Param("yjCd") String yjCd);

    List<Ja035eDto> selectAutoPopulateFromSym0yz(@Param("corpGr") String corpGr,
                                                 @Param("ymd") String ymd,
                                                 @Param("jmCd") String jmCd,
                                                 @Param("currency") String currency,
                                                 @Param("excludeFundCd") String excludeFundCd);

    List<Ja035eCodeDto> selectCodeList(@Param("corpGr") String corpGr,
                                       @Param("trCd") String trCd,
                                       @Param("ymd") String ymd);

    List<String> selectHighlightDates(@Param("corpGr") String corpGr);

    List<String> selectPastTrCds(@Param("corpGr") String corpGr,
                                 @Param("ymd") String ymd);


    String selectNextPyungaJoin(@Param("ymd") String ymd);

    Long selectMaxTrSeq(@Param("corpGr") String corpGr,
                        @Param("ymd") String ymd,
                        @Param("trCd") String trCd);

    int insertSyt0yg(Ja035eDto dto);

    int updateSyt0yg(Ja035eDto dto);

    int deleteSyt0yg(Ja035eDto dto);

    int updateEndInfo(Ja035eDto dto);
}
