package com.kfp.aams.domain.dailyadvisory.mapper;

import com.kfp.aams.domain.dailyadvisory.dto.Ja010bIoDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010bMasterDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface Ja010bMapper {

    void callSrPyungjan(@Param("corpGr") String corpGr, @Param("fundCd") String fundCd,
            @Param("ymd") String ymd);

    List<Ja010bMasterDto> selectJa010bMasterList(@Param("corpGr") String corpGr);

    List<Ja010bIoDto> selectJa010bIoList(@Param("corpGr") String corpGr, @Param("fundCd") String fundCd);
}
