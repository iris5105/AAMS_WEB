package com.kfp.aams.domain.dailyadvisory.mapper;

import com.kfp.aams.domain.dailyadvisory.dto.Ja010hIoRowDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010hMasterDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010hReportRowDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * MyBatis Mapper for w_ja010h (d_szm0ia.srd / SZM0IA + UZM0UI UNION SKT0GS)
 */
@Mapper
public interface Ja010hMapper {

    /**
     * 마스터 펀드 목록 조회 (d_szm0ia.srd)
     */
    List<Ja010hMasterDto> selectFundList(@Param("corpGr") String corpGr, @Param("ymd") LocalDate ymd);

    /**
     * 담보 존재 여부 체크 (SJM0JM: coll_pass <> 0 OR coll_up <> 0 OR coll_dw <> 0)
     */
    int checkCollCount(@Param("corpGr") String corpGr, @Param("ymd") LocalDate ymd, @Param("fundCd") String fundCd);

    /**
     * 데이터가 존재하는 일자 목록 (캘린더 하이라이트용)
     */
    List<LocalDate> selectDistinctDates(@Param("corpGr") String corpGr);

    /**
     * 평잔 재계산 프로시저 호출 (SR_PYUNGJAN)
     */
    void callSrPyungjan(@Param("corpGr") String corpGr, @Param("fundCd") String fundCd, @Param("ymd") String ymd);

    /**
     * 2402 회사 원장생성 불일치 건수 체크 (UZM0UI NAV vs SKT0GI sun_jasan_aek)
     */
    Integer checkLedgerDiffCount(@Param("corpGr") String corpGr, @Param("ymd") LocalDate ymd);

    /**
     * 최종 원장작업자 및 작업시간 조회
     */
    java.util.Map<String, Object> selectLastLedgerWorker(@Param("corpGr") String corpGr, @Param("ymd") LocalDate ymd);

    /**
     * 총 순자산시가액 조회 (w_ja010h1.srw cb_1 종합 엑셀용)
     */
    String selectSunJasanSigaAek(@Param("corpGr") String corpGr, @Param("ymd") LocalDate ymd);

    /**
     * W_JA010H JasperReports용 자산명세표 보유종목 조회
     */
    List<Ja010hReportRowDto> selectJa010hReportRows(
            @Param("corpGr") String corpGr,
            @Param("ymd") LocalDate ymd,
            @Param("fundCd") String fundCd);

    /**
     * W_JA010H JasperReports용 순자산/투자평잔/설정원본 요약 조회 (rd_ja010h.mrd 쿼리 2)
     */
    Map<String, Object> selectJa010hSummary(
            @Param("corpGr") String corpGr,
            @Param("ymd") LocalDate ymd,
            @Param("fundCd") String fundCd);

    /**
     * W_JA010H JasperReports용 입출금(원본증감) 내역 조회 (rd_ja010h.mrd 쿼리 3)
     */
    List<Ja010hIoRowDto> selectJa010hIoList(
            @Param("corpGr") String corpGr,
            @Param("ymd") LocalDate ymd,
            @Param("fundCd") String fundCd);

    /**
     * 회사명 조회 (SZX0AA)
     */
    String selectCompanyName(@Param("corpGr") String corpGr);
}
