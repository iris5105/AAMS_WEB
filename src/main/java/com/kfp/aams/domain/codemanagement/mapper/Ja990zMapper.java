package com.kfp.aams.domain.codemanagement.mapper;

import com.kfp.aams.domain.codemanagement.dto.Ja990zDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface Ja990zMapper {
    List<Ja990zDto> selectList();

    int insertSzx0ps(Ja990zDto dto);

    int updateSzx0ps(Ja990zDto dto);

    int deleteSzx0ps(@Param("pgmId") String pgmId);
}
