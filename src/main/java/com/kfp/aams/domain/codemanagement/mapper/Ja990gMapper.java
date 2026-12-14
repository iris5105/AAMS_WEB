package com.kfp.aams.domain.codemanagement.mapper;

import com.kfp.aams.domain.codemanagement.dto.Ja990gRowDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface Ja990gMapper {
    List<Ja990gRowDto> selectPrograms();
    List<Ja990gRowDto> selectTransactions();
    List<Ja990gRowDto> selectByProgram(@Param("objId") String objId);
    List<Ja990gRowDto> selectByTransaction(@Param("trCd") String trCd);
}
