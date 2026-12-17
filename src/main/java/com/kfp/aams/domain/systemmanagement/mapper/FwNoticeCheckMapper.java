package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.FwNoticeCheckDocuDto;
import com.kfp.aams.domain.systemmanagement.dto.FwNoticeCheckUserDto;
import com.kfp.aams.domain.systemmanagement.dto.FwNoticeConfigDto;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 공지사항 확인내역(FW_W_NOTICE_CHECK) MyBatis Mapper
 */
@Mapper
public interface FwNoticeCheckMapper {

    Map<String, Object> selectProgramMeta(@Param("pgmNo") String pgmNo);

    List<FwNoticeConfigDto> selectBoardList(@Param("sysId") String sysId);

    FwNoticeConfigDto selectBoardInfo(@Param("sysId") String sysId, @Param("boardNo") String boardNo);

    List<FwNoticeCheckDocuDto> selectDocuList(
            @Param("sysId") String sysId,
            @Param("corpGrLike") String corpGrLike,
            @Param("boardNo") String boardNo,
            @Param("fYmd") String fYmd,
            @Param("tYmd") String tYmd,
            @Param("docuTitleLike") String docuTitleLike);

    List<FwNoticeCheckUserDto> selectReaderList(
            @Param("sysId") String sysId,
            @Param("corpGrLike") String corpGrLike,
            @Param("boardNo") String boardNo,
            @Param("docuNo") Long docuNo);

    List<FwNoticeCheckUserDto> selectUnreadList(
            @Param("sysId") String sysId,
            @Param("corpGrLike") String corpGrLike,
            @Param("boardNo") String boardNo,
            @Param("docuNo") Long docuNo);
}
