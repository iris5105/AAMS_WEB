package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.Szt0ckDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface Szt0ckMapper {

    List<Szt0ckDto> selectSzt0ckList(@Param("ymd") String ymd, @Param("checkGb") String checkGb);

    int updateSzt0ck(Szt0ckDto dto);

    int deleteSzt0ck(Szt0ckDto dto);
}
