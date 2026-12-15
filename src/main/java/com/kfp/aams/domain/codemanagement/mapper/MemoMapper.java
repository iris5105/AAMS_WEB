package com.kfp.aams.domain.codemanagement.mapper;

import com.kfp.aams.domain.codemanagement.dto.MemoDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface MemoMapper {
    List<MemoDto> selectList(@Param("creUser") String creUser);
    MemoDto selectText(@Param("dt") String dt, @Param("creUser") String creUser);
    int insertMemo(MemoDto dto);
    int updateMemoMeta(MemoDto dto);
    int updateMemoText(@Param("dt") String dt, @Param("creUser") String creUser, @Param("textBytes") byte[] textBytes);
    int deleteMemo(@Param("dt") String dt, @Param("creUser") String creUser);
}
