package com.kfp.aams.domain.codemanagement.mapper;

import com.kfp.aams.domain.codemanagement.dto.Ja990fReportRowDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface Ja990fReportMapper {
    void prepare(@Param("corpGr") String corpGr, @Param("rtKey") String rtKey, @Param("trCd") String trCd);

    List<Ja990fReportRowDto> selectEntries(@Param("corpGr") String corpGr, @Param("rtKey") String rtKey);

    List<Ja990fReportRowDto> selectShortcuts(@Param("trCd") String trCd);
}
