package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.Wlog02tColumnLogDto;
import com.kfp.aams.domain.systemmanagement.dto.Wlog02tTableLogDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface Wlog02tLogListMapper {

    List<Wlog02tTableLogDto> selectTableLogList(
            @Param("logSymdt") String logSymdt,
            @Param("logEymdt") String logEymdt,
            @Param("logUserName") String logUserName,
            @Param("logUserId") String logUserId,
            @Param("logGbList") List<String> logGbList,
            @Param("tableId") String tableId);

    List<Wlog02tColumnLogDto> selectColumnLogList(
            @Param("corpGr") String corpGr,
            @Param("logYmdt") String logYmdt,
            @Param("logUser") String logUser,
            @Param("logGb") String logGb,
            @Param("tableId") String tableId,
            @Param("serialNo") Long serialNo);
}
