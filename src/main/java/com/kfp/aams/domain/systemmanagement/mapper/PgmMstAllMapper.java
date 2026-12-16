package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.PgmMstAllDto;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PgmMstAllMapper {
    List<PgmMstAllDto> selectList();

    List<Map<String, String>> selectParentFolders();

    int updatePgmRow(PgmMstAllDto dto);
}
