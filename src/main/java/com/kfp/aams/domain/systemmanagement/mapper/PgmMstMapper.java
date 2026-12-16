package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.FwPgmMstDto;
import com.kfp.aams.domain.systemmanagement.dto.PgmMstRowDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PgmMstMapper {
    List<FwPgmMstDto> selectMenuTree();

    List<PgmMstRowDto> selectProgramsByParent(@Param("sysId") String sysId,
                                              @Param("parentPgm") String parentPgm);

    List<String> selectRegisteredParents(@Param("sysId") String sysId,
                                         @Param("pgmNo") String pgmNo);

    int updateProgramRow(PgmMstRowDto dto);
}
