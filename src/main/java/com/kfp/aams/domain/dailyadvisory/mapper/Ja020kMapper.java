package com.kfp.aams.domain.dailyadvisory.mapper;

import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1110ReportRowDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1120ReportRowDto;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 일(종목)별 운용현황 (W_JA020K) JasperReports 조회 매퍼.
 */
@Mapper
public interface Ja020kMapper {

    /**
     * 자료구분 1110 (공모주 우선배정 고위험고수익투자신탁 운용현황) 조회
     *
     * @param corpGr   회사그룹코드
     * @param ymd      기준일자 (YYYYMMDD)
     * @param seriesGb 자료구분 (1110)
     * @return 리포트 출력 행 목록
     */
    List<Ja020k1110ReportRowDto> selectJa020k1110ReportRows(
            @Param("corpGr") String corpGr,
            @Param("ymd") String ymd,
            @Param("seriesGb") String seriesGb);

    /**
     * 자료구분 1120 (고위험고수익채권투자신탁 운용 현황) 조회
     *
     * @param corpGr   회사그룹코드
     * @param ymd      기준일자 (YYYYMMDD)
     * @param seriesGb 자료구분 (1120)
     * @return 리포트 출력 행 목록
     */
    List<Ja020k1120ReportRowDto> selectJa020k1120ReportRows(
            @Param("corpGr") String corpGr,
            @Param("ymd") String ymd,
            @Param("seriesGb") String seriesGb);
}
