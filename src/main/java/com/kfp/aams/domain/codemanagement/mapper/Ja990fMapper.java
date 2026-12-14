package com.kfp.aams.domain.codemanagement.mapper;

import com.kfp.aams.domain.codemanagement.dto.Ja990fEntryDto;
import com.kfp.aams.domain.codemanagement.dto.Ja990fJeokyoDto;
import com.kfp.aams.domain.codemanagement.dto.Ja990fMarketDto;
import com.kfp.aams.domain.codemanagement.dto.Ja990fTrDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface Ja990fMapper {
    List<Ja990fTrDto> selectTransactions();
    List<Ja990fJeokyoDto> selectDescriptions();
    List<Ja990fEntryDto> selectEntries(@Param("trCd") String trCd);
    List<Ja990fMarketDto> selectMarkets(@Param("trCd") String trCd);
}
