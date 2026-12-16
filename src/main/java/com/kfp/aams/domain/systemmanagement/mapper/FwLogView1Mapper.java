package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.common.dto.DddwDto;
import com.kfp.aams.domain.systemmanagement.dto.FwErrorLogDto;
import com.kfp.aams.domain.systemmanagement.dto.FwLogView1Dto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * FW_W_LOG_VIEW1 MyBatis Mapper
 */
@Mapper
public interface FwLogView1Mapper {

    List<FwLogView1Dto> selectLogList(
            @Param("sysId") String sysId,
            @Param("siteId") String siteId,
            @Param("frDt") String frDt,
            @Param("toDt") String toDt,
            @Param("useCd") String useCd,
            @Param("errYn") String errYn,
            @Param("userFindtext") String userFindtext
    );

    List<DddwDto> selectEventCodeList(@Param("sysId") String sysId);

    FwErrorLogDto selectErrorLog(@Param("logSeq") Long logSeq);

    Map<String, Object> selectErrorImage(@Param("logSeq") Long logSeq);
}
