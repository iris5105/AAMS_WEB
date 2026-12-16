package com.kfp.aams.domain.codemanagement.mapper;

import com.kfp.aams.domain.codemanagement.dto.SqlrunDto;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SqlrunMapper {
    List<SqlrunDto> selectList();

    int insertSqlrun(SqlrunDto dto);

    int updateSqlrun(SqlrunDto dto);

    int deleteSqlrun(@Param("sqlKey") String sqlKey);

    String selectNewSqlKey();

    String selectPkColumns(@Param("tableName") String tableName);

    List<Map<String, Object>> selectTableColComments(@Param("tableName") String tableName);
}
