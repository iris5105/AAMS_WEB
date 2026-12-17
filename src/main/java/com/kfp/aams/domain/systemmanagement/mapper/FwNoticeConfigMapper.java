package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.FwNoticeConfigDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FwNoticeConfigMapper {

    List<FwNoticeConfigDto> selectBoardList(@Param("sysId") String sysId);

    String selectMaxBoardNo(@Param("sysId") String sysId);

    int insertBoard(FwNoticeConfigDto dto);

    int updateBoard(FwNoticeConfigDto dto);

    int deleteBoard(@Param("sysId") String sysId, @Param("boardNo") String boardNo);
}
