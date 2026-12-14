package com.kfp.aams.domain.foreignassetmanagement.mapper;

import com.kfp.aams.domain.foreignassetmanagement.dto.Ja036dDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface Ja036dMapper {
    List<Ja036dDto> selectList(@Param("corpGr") String corpGr, @Param("ymd") String ymd);
    List<String> selectHighlightDates(@Param("corpGr") String corpGr);
}
