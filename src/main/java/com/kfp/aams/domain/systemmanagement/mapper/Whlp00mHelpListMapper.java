package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.Whlp00mHelpListDto;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface Whlp00mHelpListMapper {

    List<Whlp00mHelpListDto> selectHelpProgramList(@Param("sysId") String sysId, @Param("gb") String gb);

    Integer selectMaxHelpSeq(@Param("sysId") String sysId, @Param("pgmNo") String pgmNo);

    List<Map<String, Object>> selectHelpChunks(@Param("sysId") String sysId, @Param("pgmNo") String pgmNo);

    String selectProgramPath(@Param("sysId") String sysId, @Param("pgmNo") String pgmNo);

    int deleteHelpSeqGreaterThanOne(@Param("sysId") String sysId, @Param("pgmNo") String pgmNo);

    int deleteAllHelp(@Param("sysId") String sysId, @Param("pgmNo") String pgmNo);

    int updateHelpMeta(@Param("sysId") String sysId, @Param("pgmNo") String pgmNo, @Param("updId") String updId);

    int insertHelpChunk(
            @Param("sysId") String sysId,
            @Param("pgmNo") String pgmNo,
            @Param("helpSeq") int helpSeq,
            @Param("helpContent") byte[] helpContent,
            @Param("regId") String regId);

    int updateHelpContent(
            @Param("sysId") String sysId,
            @Param("pgmNo") String pgmNo,
            @Param("helpSeq") int helpSeq,
            @Param("helpContent") byte[] helpContent);
}
