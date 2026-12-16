package com.kfp.aams.domain.usportfoliomodel.mapper;

import com.kfp.aams.domain.usportfoliomodel.dto.Ja032hDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;


@Mapper
public interface Ja032hMapper {

    /**
     * 단건 등록
     */
    int insert(Ja032hDto dto);

    /**
     * 단건 수정
     */
    int update(Ja032hDto dto);

    /**
     * 단건 삭제
     */
    int delete(@Param("frid") String frid, @Param("frgn") String frgn);
}
