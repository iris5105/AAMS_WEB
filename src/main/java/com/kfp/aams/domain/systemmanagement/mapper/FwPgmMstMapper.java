package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.FwPgmMstDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FwPgmMstMapper {
    List<FwPgmMstDto> selectTreeList();

    FwPgmMstDto selectDetail(@Param("sysId") String sysId, @Param("pgmNo") String pgmNo);

    String selectNewPgmNo();

    int countChildren(@Param("sysId") String sysId, @Param("pgmNo") String pgmNo);

    int insertPgmMst(FwPgmMstDto dto);

    int updatePgmMst(FwPgmMstDto dto);

    int deletePgmMst(@Param("sysId") String sysId, @Param("pgmNo") String pgmNo);

    int deleteRolePgm(@Param("sysId") String sysId, @Param("pgmNo") String pgmNo);

    int deleteUserFavor(@Param("sysId") String sysId, @Param("pgmNo") String pgmNo);

    int deletePgmHelp(@Param("sysId") String sysId, @Param("pgmNo") String pgmNo);

    int countRolePgmDefault(@Param("sysId") String sysId, @Param("pgmNo") String pgmNo);

    int insertRolePgmDefault(@Param("sysId") String sysId,
                             @Param("pgmNo") String pgmNo,
                             @Param("regDt") String regDt,
                             @Param("regId") String regId);

    int updateFullPgmHierarchy(@Param("sysId") String sysId, @Param("pgmNo") String pgmNo);

    int updateSortOrder(@Param("sysId") String sysId,
                        @Param("pgmNo") String pgmNo,
                        @Param("sortOrder") Integer sortOrder);
}
