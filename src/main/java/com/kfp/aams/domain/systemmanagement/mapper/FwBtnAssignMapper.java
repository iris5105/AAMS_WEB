package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.FwBtnAssignPgmDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FwBtnAssignMapper {

    List<FwBtnAssignPgmDto> selectBtnAssignPgmList(@Param("sysId") String sysId, @Param("roleNo") String roleNo);

    int updateRolePgmBtnAuth(FwBtnAssignPgmDto dto);
}
