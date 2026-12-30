package com.kfp.aams.domain.codemanagement.mapper;

import com.kfp.aams.domain.codemanagement.dto.Ja990aReportRowDto;
import com.kfp.aams.domain.codemanagement.dto.Ja990aT1DetailDto;
import com.kfp.aams.domain.codemanagement.dto.Ja990aT1MasterDto;
import com.kfp.aams.domain.codemanagement.dto.Ja990aT2DetailDto;
import com.kfp.aams.domain.codemanagement.dto.Ja990aT2MasterDto;
import com.kfp.aams.domain.codemanagement.dto.Ja990aT3Dto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface Ja990aMapper {

    List<Ja990aT1MasterDto> selectT1MasterList();

    List<Ja990aT1DetailDto> selectT1DetailList(@Param("grCd") String grCd);

    List<Ja990aT2MasterDto> selectT2MasterList();

    List<Ja990aT2DetailDto> selectT2DetailList(@Param("grCd") String grCd);

    List<Ja990aT3Dto> selectT3List();

    List<Ja990aReportRowDto> selectCompanyReportRows(@Param("grCd") String grCd);

    List<Ja990aReportRowDto> selectCommonReportRows(@Param("grCd") String grCd);

    String selectFundName(@Param("corpGr") String corpGr, @Param("fundCd") String fundCd);
}
