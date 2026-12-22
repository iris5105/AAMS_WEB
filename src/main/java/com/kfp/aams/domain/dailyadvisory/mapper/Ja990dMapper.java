package com.kfp.aams.domain.dailyadvisory.mapper;

import com.kfp.aams.domain.dailyadvisory.dto.Ja990dDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja990dHistoryDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface Ja990dMapper {

    List<Ja990dDto> selectStockList(@Param("searchKeyword") String searchKeyword);

    List<Ja990dDto> selectRightList(@Param("searchKeyword") String searchKeyword);

    List<Ja990dHistoryDto> selectRightHistory(@Param("jmCd") String jmCd);
}
