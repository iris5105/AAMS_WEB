package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.FwRoleSettingDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FwRoleSettingMapper {
    List<FwRoleSettingDto> selectList(@Param("sysId") String sysId);

    String selectNextRoleCatNo(@Param("sysId") String sysId);

    int insertRoleCat(FwRoleSettingDto dto);

    int updateRoleCat(FwRoleSettingDto dto);

    int deleteRoleCat(@Param("sysId") String sysId, @Param("roleCatNo") String roleCatNo);
}
