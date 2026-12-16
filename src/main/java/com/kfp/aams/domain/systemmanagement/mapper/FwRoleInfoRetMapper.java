package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.FwBtnRoleAssignMenuDto;
import com.kfp.aams.domain.systemmanagement.dto.FwRoleInfoRetRoleDto;
import com.kfp.aams.domain.systemmanagement.dto.FwRoleInfoRetUserDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FwRoleInfoRetMapper {

    List<FwRoleInfoRetUserDto> selectUserList(
            @Param("sysId") String sysId,
            @Param("userId") String userId,
            @Param("userNm") String userNm);

    List<FwRoleInfoRetRoleDto> selectUserRoles(
            @Param("sysId") String sysId,
            @Param("today") String today,
            @Param("corpGr") String corpGr,
            @Param("userId") String userId);

    List<FwBtnRoleAssignMenuDto> selectUserMenuTree(
            @Param("sysId") String sysId,
            @Param("today") String today,
            @Param("corpGr") String corpGr,
            @Param("userId") String userId);

    List<FwRoleInfoRetRoleDto> selectRolesByPgm(
            @Param("sysId") String sysId,
            @Param("pgmNo") String pgmNo);

    int countPersonalRoleMemb(
            @Param("sysId") String sysId,
            @Param("roleNo") String roleNo,
            @Param("userId") String userId);

    int insertPersonalRoleMemb(
            @Param("sysId") String sysId,
            @Param("roleNo") String roleNo,
            @Param("membSeq") Integer membSeq,
            @Param("userId") String userId,
            @Param("userNm") String userNm,
            @Param("regId") String regId);

    int deletePersonalRoleMemb(
            @Param("sysId") String sysId,
            @Param("roleNo") String roleNo,
            @Param("userId") String userId);
}
