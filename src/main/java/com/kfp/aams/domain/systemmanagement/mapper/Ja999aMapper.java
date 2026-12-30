package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.Ja999aReportRowDto;
import java.sql.Date;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface Ja999aMapper {
    void prepareLedgerReport(@Param("corpGr") String corpGr, @Param("rtKey") String rtKey,
                             @Param("ymd") Date ymd, @Param("mgCd") String mgCd);

    List<Ja999aReportRowDto> selectLedgerReport(@Param("rtKey") String rtKey);
}
