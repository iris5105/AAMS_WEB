package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.FwBtnRoleAssignMenuDto;
import com.kfp.aams.domain.systemmanagement.dto.FwBtnRoleAssignRoleDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FwBtnRoleAssignMapper {

    List<FwBtnRoleAssignMenuDto> selectFullMenuTree(@Param("sysId") String sysId);

    List<FwBtnRoleAssignRoleDto> selectRoleBtnAuthByPgm(@Param("sysId") String sysId, @Param("pgmNo") String pgmNo);

    int updateRolePgmBtnAuth(FwBtnRoleAssignRoleDto dto);
}
