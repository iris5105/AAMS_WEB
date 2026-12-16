package com.kfp.aams.domain.systemmanagement.mapper;

import com.kfp.aams.domain.systemmanagement.dto.FwUserMstCorpDto;
import com.kfp.aams.domain.systemmanagement.dto.FwUserMstManageDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FwUserMstManageMapper {
    List<FwUserMstCorpDto> selectCorpList(@Param("corpGr") String corpGr);

    List<FwUserMstManageDto> selectUserList(@Param("corpGr") String corpGr);

    int insertUser(FwUserMstManageDto dto);

    int updateUser(FwUserMstManageDto dto);

    int deleteUser(@Param("sysId") String sysId,
                   @Param("corpGr") String corpGr,
                   @Param("userId") String userId);
}
