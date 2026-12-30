package com.kfp.aams.domain.assetmanagement.mapper;

import com.kfp.aams.domain.assetmanagement.dto.Ja031eReportRowDto;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface Ja031eMapper {
    List<Ja031eReportRowDto> selectReportRows(@Param("corpGr") String corpGr, @Param("fymd") LocalDate fymd,
                                            @Param("tymd") LocalDate tymd);
}
