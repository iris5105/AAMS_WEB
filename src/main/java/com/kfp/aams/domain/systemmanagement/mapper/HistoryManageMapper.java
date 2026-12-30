package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.HistoryManageDto;
import com.kfp.aams.domain.systemmanagement.dto.HistoryReportRowDto;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface HistoryManageMapper {

    List<HistoryManageDto> selectHistoryList(@Param("ymd") String ymd);

    List<HistoryManageDto> searchHistoryList(@Param("keyword") String keyword);

    List<HistoryReportRowDto> selectHistoryReport(@Param("fromYmd") String fromYmd,
                                                 @Param("toYmd") String toYmd,
                                                 @Param("sebuCd") String sebuCd);

    String selectHistoryClob(@Param("bfname") String bfname);

    Map<String, Object> selectHistoryBlobFile(@Param("bfname") String bfname);

    int countHistoryBlob(@Param("bfname") String bfname);

    int insertHistory(HistoryManageDto dto);

    int updateHistory(HistoryManageDto dto);

    int deleteHistory(@Param("bfname") String bfname);

    int insertHistoryClob(@Param("bfname") String bfname, @Param("clobS") String clobS);

    int updateHistoryClob(@Param("bfname") String bfname, @Param("clobS") String clobS);

    int insertHistoryBlobFile(@Param("bfname") String bfname, @Param("blobF") byte[] blobF);

    int updateHistoryBlobFile(@Param("bfname") String bfname, @Param("blobF") byte[] blobF);

    int updateHistoryFileMeta(
            @Param("bfname") String bfname,
            @Param("fexp") String fexp,
            @Param("orgFname") String orgFname);

    int clearHistoryBlobFile(@Param("bfname") String bfname);

    int deleteHistoryBlob(@Param("bfname") String bfname);
}
