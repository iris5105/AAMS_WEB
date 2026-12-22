package com.kfp.aams.domain.dailyadvisory.mapper;

import com.kfp.aams.domain.dailyadvisory.dto.Ja010m3Dto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010m3ReportDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;

@Mapper
public interface Ja010m3Mapper {

    List<Ja010m3Dto> selectJa010m3List(@Param("corpGr") String corpGr,
                                       @Param("gyulYmd") LocalDate gyulYmd,
                                       @Param("sortGb") String sortGb,
                                       @Param("chk") String chk);

    Ja010m3Dto selectJa010m3ReportDetail(@Param("corpGr") String corpGr,
                                         @Param("fundCd") String fundCd,
                                         @Param("gyulYmd") String gyulYmd);

    Ja010m3ReportDto selectJa010m3FullReport(@Param("corpGr") String corpGr,
                                             @Param("fundCd") String fundCd,
                                             @Param("gyulYmd") String gyulYmd);

    LinkedHashMap<String, Object> selectJa010m3Commission(@Param("corpGr") String corpGr,
                                                          @Param("fundCd") String fundCd,
                                                          @Param("gyulYmd") String gyulYmd);

    String selectCompanyName(@Param("corpGr") String corpGr);
}
