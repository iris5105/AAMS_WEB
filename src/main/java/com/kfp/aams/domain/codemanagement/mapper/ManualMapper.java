package com.kfp.aams.domain.codemanagement.mapper;

import com.kfp.aams.domain.codemanagement.dto.ManualDto;
import com.kfp.aams.domain.codemanagement.dto.ManualDetailDto;
import com.kfp.aams.domain.codemanagement.dto.ManualReportRowDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ManualMapper {
    List<ManualDto> selectMaster(@Param("bun") String bun, @Param("userId") String userId, @Param("keyword") String keyword);
    List<ManualDetailDto> selectDetail(@Param("bun") String bun, @Param("bfname") String bfname);

    int insertMaster(ManualDto dto);
    int updateMaster(ManualDto dto);
    int deleteDetailsByBfname(@Param("bfname") String bfname);
    int deleteMaster(@Param("bfname") String bfname);

    int insertDetail(ManualDetailDto dto);
    int updateDetail(ManualDetailDto dto);
    int deleteDetail(ManualDetailDto dto);

    int deleteRowidIn(@Param("rtKey") String rtKey);
    int insertRowidIn(@Param("rtKey") String rtKey, @Param("bfname") String bfname);

    List<ManualReportRowDto> selectReportRows(@Param("corpGr") String corpGr, @Param("rtKey") String rtKey);
}
