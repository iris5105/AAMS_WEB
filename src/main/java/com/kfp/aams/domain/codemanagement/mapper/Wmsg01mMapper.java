package com.kfp.aams.domain.codemanagement.mapper;

import com.kfp.aams.domain.codemanagement.dto.Wmsg01mDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface Wmsg01mMapper {
    List<Wmsg01mDto> selectList();

    int insertWmsg(Wmsg01mDto dto);

    int updateWmsg(Wmsg01mDto dto);

    int deleteWmsg(@Param("id") String id);
}
