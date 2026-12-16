package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.FwPgmLogsDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FwPgmLogsMapper {

    List<FwPgmLogsDto> selectPeriodStats(
            @Param("frDt") String frDt,
            @Param("toDt") String toDt,
            @Param("siteId") String siteId);

    List<FwPgmLogsDto> selectDailyStats(
            @Param("frDt") String frDt,
            @Param("toDt") String toDt,
            @Param("siteId") String siteId);

    List<FwPgmLogsDto> selectPeriodList(
            @Param("frDt") String frDt,
            @Param("toDt") String toDt,
            @Param("siteId") String siteId);
}
