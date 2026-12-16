package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.FwObjNoDto;
import com.kfp.aams.domain.systemmanagement.dto.FwPgmMstDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FwObjNoAssignMapper {
    List<FwPgmMstDto> selectMenuTree(@Param("sysId") String sysId);

    List<FwObjNoDto> selectObjNoList();

    int updateObjNo(@Param("pgmGo") String pgmGo,
                    @Param("pgmId") String pgmId,
                    @Param("pgmNo") String pgmNo);

    int updatePgmMstGo(@Param("sysId") String sysId,
                       @Param("pgmNo") String pgmNo,
                       @Param("pgmGo") String pgmGo);
}
