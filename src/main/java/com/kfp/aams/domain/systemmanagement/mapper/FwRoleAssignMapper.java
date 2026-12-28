package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.FwRoleMembDto;
import com.kfp.aams.domain.systemmanagement.dto.FwRoleMstDto;
import com.kfp.aams.domain.systemmanagement.dto.FwRolePgmTreeDto;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FwRoleAssignMapper {

    List<FwRoleMstDto> selectRoleMstList(@Param("sysId") String sysId, @Param("pgmLv2") String pgmLv2);

    List<Map<String, Object>> selectPgmLv2Options(@Param("sysId") String sysId);

    List<Map<String, String>> selectCorpGrOptions();

    String selectNextRoleNo(@Param("sysId") String sysId);

    int insertRoleMst(FwRoleMstDto dto);

    int updateRoleMst(FwRoleMstDto dto);

    int deleteRoleMst(@Param("sysId") String sysId, @Param("roleNo") String roleNo);

    int countRoleMemb(@Param("sysId") String sysId, @Param("roleNo") String roleNo);

    List<FwRoleMembDto> selectRoleMembList(@Param("sysId") String sysId, @Param("roleNo") String roleNo);

    Integer selectNextMembSeq(@Param("sysId") String sysId, @Param("roleNo") String roleNo);

    int insertRoleMemb(FwRoleMembDto dto);

    int updateRoleMemb(FwRoleMembDto dto);

    int deleteRoleMemb(@Param("sysId") String sysId, @Param("roleNo") String roleNo, @Param("membSeq") Integer membSeq);

    List<FwRolePgmTreeDto> selectRolePgmTree(@Param("sysId") String sysId, @Param("roleNo") String roleNo);

    int mergeRolePgm(@Param("sysId") String sysId, @Param("roleNo") String roleNo, @Param("pgmNo") String pgmNo);

    int deleteRolePgm(@Param("sysId") String sysId, @Param("roleNo") String roleNo, @Param("pgmNo") String pgmNo);

    int deleteAllRolePgmByRole(@Param("sysId") String sysId, @Param("roleNo") String roleNo);
}
