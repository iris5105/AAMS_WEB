package com.kfp.aams.domain.codemanagement.mapper;

import com.kfp.aams.domain.codemanagement.dto.Wdcs01mDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface Wdcs01mMapper {
    List<Wdcs01mDto> selectList();

    int insertWdcs(Wdcs01mDto dto);

    int updateWdcs(Wdcs01mDto dto);

    int deleteWdcs(@Param("columnNm") String columnNm, @Param("columnSeq") Integer columnSeq);
}
