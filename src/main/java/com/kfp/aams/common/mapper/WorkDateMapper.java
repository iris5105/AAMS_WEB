package com.kfp.aams.common.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface WorkDateMapper {
    java.time.LocalDate selectInputDate(@Param("corpGr") String corpGr);

    /**
     * 회사그룹별 기준 작업일자 조회 (SZX0AA.HYUN_YMD)
     * 파워빌더 idt_workdate 표준: 모든 회사의 현재 작업일자(HYUN_YMD)를 조회한다.
     */
    String selectWorkDate(@Param("corpGr") String corpGr);

    /**
     * PB wue_lastopen에서 corp_gr='2402'인 경우 JUNYONG_YMD, 그 외 회사는 HYUN_YMD를 사용하는 화면 전용 조회
     */
    String selectWorkDateFor2402Junyong(@Param("corpGr") String corpGr);

    /**
     * 회사그룹별 전영업일 조회 (SZX0AA.JUNYONG_YMD)
     */
    String selectJunyongDate(@Param("corpGr") String corpGr);

    /**
     * 회사그룹별 최종 기준가계산일 조회 (SZX0AA.GIJUNGA_YMD, PB f_gijunga_ymd 대응)
     */
    String selectGijungaDate(@Param("corpGr") String corpGr);

    /**
     * 국가코드(NATION_CD)별 휴무일 목록 조회 (SZX0HL.HOLI_YMD, YYYY-MM-DD)
     */
    List<String> selectHolidays(@Param("nationCd") String nationCd);
}
