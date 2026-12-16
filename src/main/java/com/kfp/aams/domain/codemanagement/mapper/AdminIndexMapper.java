package com.kfp.aams.domain.codemanagement.mapper;

import com.kfp.aams.domain.codemanagement.dto.AdminIndexDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AdminIndexMapper {
    List<AdminIndexDto> selectIndexList(@Param("tableName") String tableName);
}
