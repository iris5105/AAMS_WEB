package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.NoticeFileDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 첨부파일관리(W_NOTICE_FILE / 9521) MyBatis Mapper
 */
@Mapper
public interface NoticeFileMapper {

    List<NoticeFileDto> selectSavedFileList();

    List<NoticeFileDto> selectDeletedFileList();

    List<NoticeFileDto> selectDirectoryList();

    int deleteAttachRow(
            @Param("sysId") String sysId,
            @Param("corpGr") String corpGr,
            @Param("boardNo") String boardNo,
            @Param("docuNo") Long docuNo,
            @Param("attachSeq") Integer attachSeq);
}
