package com.kfp.aams.domain.internalcontrol.mapper;

import com.kfp.aams.domain.internalcontrol.dto.Ibs20aDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 준법감시인 사전/단독 승인 내역(W_IBS20A / 00257) MyBatis 매퍼
 */
@Mapper
public interface Ibs20aMapper {

    List<Ibs20aDto> selectComp0maList(
            @Param("corpGr") String corpGr,
            @Param("yyyy") String yyyy,
            @Param("gu") String gu);

    List<Ibs20aDto> selectComp1maList(
            @Param("corpGr") String corpGr,
            @Param("yyyy") String yyyy);

    Long selectComp0maMaxSeq(
            @Param("corpGr") String corpGr,
            @Param("yyyy") String yyyy,
            @Param("gu") String gu);

    Long selectComp1maMaxSeq(
            @Param("corpGr") String corpGr,
            @Param("yyyy") String yyyy);

    Long selectComp1maMaxNoBySeq(
            @Param("corpGr") String corpGr,
            @Param("yyyy") String yyyy,
            @Param("seq") Long seq);

    Ibs20aDto selectComp1maSampleBySeq(
            @Param("corpGr") String corpGr,
            @Param("yyyy") String yyyy,
            @Param("seq") Long seq);

    Ibs20aDto selectComp0maBySimNo(
            @Param("corpGr") String corpGr,
            @Param("gaSimNo") String gaSimNo);

    int insertComp0ma(Ibs20aDto dto);

    int updateComp0ma(Ibs20aDto dto);

    int deleteComp0ma(Ibs20aDto dto);

    int insertComp1ma(Ibs20aDto dto);

    int updateComp1ma(Ibs20aDto dto);

    int deleteComp1ma(Ibs20aDto dto);
}
