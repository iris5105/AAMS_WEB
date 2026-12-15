package com.kfp.aams.domain.codemanagement.mapper;

import com.kfp.aams.domain.codemanagement.dto.Ja990jDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface Ja990jMapper {
    List<Ja990jDto> selectList(@Param("nationCd") String nationCd, @Param("fromYmd") String fromYmd);
    List<Ja990jDto> selectYearList(@Param("nationCd") String nationCd, @Param("yyyy") String yyyy);
    int insertHoliday(Ja990jDto dto);
    int updateHoliday(Ja990jDto dto);
    int deleteHoliday(@Param("nationCd") String nationCd, @Param("holiYmd") String holiYmd);
}
