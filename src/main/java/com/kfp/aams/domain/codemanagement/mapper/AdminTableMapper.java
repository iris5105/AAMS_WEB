package com.kfp.aams.domain.codemanagement.mapper;

import com.kfp.aams.domain.codemanagement.dto.AdminTableColumnDto;
import com.kfp.aams.domain.codemanagement.dto.AdminTableDto;
import com.kfp.aams.domain.codemanagement.dto.AdminTableReportDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AdminTableMapper {
    String selectCurrentUser();

    List<AdminTableDto> selectTableList(@Param("tableName") String tableName,
                                        @Param("columnName") String columnName,
                                        @Param("columnComments") String columnComments);

    List<AdminTableColumnDto> selectColumnList(@Param("tableName") String tableName);

    List<String> selectPkColumns(@Param("tableName") String tableName);

    String selectSampleColumnComment(@Param("columnName") String columnName);

    int countUserTable(@Param("tableName") String tableName);

    int countUserColumn(@Param("tableName") String tableName, @Param("columnName") String columnName);

    List<AdminTableReportDto.Table> selectReportTables(@Param("tableNames") List<String> tableNames);

    List<AdminTableReportDto.Column> selectReportColumns(@Param("tableName") String tableName,
                                                        @Param("a4") boolean a4);

    List<AdminTableReportDto.IndexColumn> selectReportIndexes(@Param("tableName") String tableName);
}
