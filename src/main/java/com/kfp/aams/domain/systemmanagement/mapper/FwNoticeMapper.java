package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.FwNoticeAttachDto;
import com.kfp.aams.domain.systemmanagement.dto.FwNoticeConfigDto;
import com.kfp.aams.domain.systemmanagement.dto.FwNoticeDocuDto;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 공지사항 등록(FW_W_NOTICE) MyBatis Mapper
 */
@Mapper
public interface FwNoticeMapper {

    Map<String, Object> selectProgramNoticeMeta(@Param("pgmNo") String pgmNo);

    List<FwNoticeConfigDto> selectBoardList(@Param("sysId") String sysId);

    FwNoticeConfigDto selectBoardInfo(@Param("sysId") String sysId, @Param("boardNo") String boardNo);

    List<Map<String, Object>> selectErrTypeList(@Param("sysId") String sysId);

    List<Map<String, Object>> selectErrTypeListRaw(@Param("sysId") String sysId);

    List<FwNoticeDocuDto> selectDocuList(
            @Param("sysId") String sysId,
            @Param("corpGrLike") String corpGrLike,
            @Param("boardNo") String boardNo,
            @Param("fYmd") String fYmd,
            @Param("tYmd") String tYmd,
            @Param("docuTitleLike") String docuTitleLike);

    String selectDocuContent(
            @Param("sysId") String sysId,
            @Param("corpGr") String corpGr,
            @Param("boardNo") String boardNo,
            @Param("docuNo") Long docuNo);

    FwNoticeDocuDto selectDocuKeyInfo(
            @Param("sysId") String sysId,
            @Param("corpGr") String corpGr,
            @Param("boardNo") String boardNo,
            @Param("docuNo") Long docuNo);

    Long selectNextDocuNo(@Param("sysId") String sysId, @Param("boardNo") String boardNo);

    int insertDocu(FwNoticeDocuDto dto);

    int updateDocu(FwNoticeDocuDto dto);

    int deleteDocuLog(
            @Param("sysId") String sysId,
            @Param("corpGr") String corpGr,
            @Param("boardNo") String boardNo,
            @Param("docuNo") Long docuNo);

    int deleteDocu(
            @Param("sysId") String sysId,
            @Param("corpGr") String corpGr,
            @Param("boardNo") String boardNo,
            @Param("docuNo") Long docuNo);

    List<FwNoticeAttachDto> selectAttachList(
            @Param("sysId") String sysId,
            @Param("corpGr") String corpGr,
            @Param("boardNo") String boardNo,
            @Param("docuNo") Long docuNo);

    FwNoticeAttachDto selectAttachOne(
            @Param("sysId") String sysId,
            @Param("corpGr") String corpGr,
            @Param("boardNo") String boardNo,
            @Param("docuNo") Long docuNo,
            @Param("attachSeq") Integer attachSeq);

    Integer selectNextAttachSeq(
            @Param("sysId") String sysId,
            @Param("corpGr") String corpGr,
            @Param("boardNo") String boardNo,
            @Param("docuNo") Long docuNo);

    int insertAttach(FwNoticeAttachDto dto);

    int deleteAttachOne(
            @Param("sysId") String sysId,
            @Param("corpGr") String corpGr,
            @Param("boardNo") String boardNo,
            @Param("docuNo") Long docuNo,
            @Param("attachSeq") Integer attachSeq);

    int deleteAttachAll(
            @Param("sysId") String sysId,
            @Param("corpGr") String corpGr,
            @Param("boardNo") String boardNo,
            @Param("docuNo") Long docuNo);
}
