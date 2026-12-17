package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.Wlog01mLogTableDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface Wlog01mLogTableMapper {

    List<Wlog01mLogTableDto> selectLogTableList();

    List<Wlog01mLogTableDto> selectUserTables();

    int countByTableId(@Param("tableId") String tableId);

    int insertLogTable(Wlog01mLogTableDto dto);

    int updateLogTable(Wlog01mLogTableDto dto);

    int deleteLogTable(@Param("tableId") String tableId);
}
