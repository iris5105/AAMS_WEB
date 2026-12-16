package com.kfp.aams.domain.codemanagement.mapper;

import com.kfp.aams.domain.codemanagement.dto.WdddwctlManageDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface WdddwctlManageMapper {
    List<WdddwctlManageDto> selectList();

    int insertWdddwctl(WdddwctlManageDto dto);

    int updateWdddwctl(WdddwctlManageDto dto);

    int deleteWdddwctl(@Param("dddwId") String dddwId, @Param("seq") Integer seq);
}
