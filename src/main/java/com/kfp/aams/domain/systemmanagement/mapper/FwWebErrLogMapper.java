package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.FwWebErrHistDto;
import com.kfp.aams.domain.systemmanagement.dto.FwWebErrLogDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FwWebErrLogMapper {
    int insertErrorLog(FwWebErrLogDto dto);

    List<FwWebErrLogDto> selectErrorList(@Param("frDt") String frDt,
                                         @Param("toDt") String toDt,
                                         @Param("procStatus") String procStatus,
                                         @Param("keyword") String keyword);

    FwWebErrLogDto selectErrorDetail(@Param("traceId") String traceId);

    int updateProcStatus(@Param("traceId") String traceId,
                         @Param("procStatus") String procStatus,
                         @Param("procUserId") String procUserId,
                         @Param("procMemo") String procMemo);

    String selectAdminUserNm(@Param("userId") String userId);

    int insertErrorHist(FwWebErrHistDto dto);

    List<FwWebErrHistDto> selectErrorHistory(@Param("traceId") String traceId);
}
