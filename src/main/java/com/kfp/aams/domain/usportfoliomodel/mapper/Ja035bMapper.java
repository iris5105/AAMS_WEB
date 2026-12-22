package com.kfp.aams.domain.usportfoliomodel.mapper;

import com.kfp.aams.domain.usportfoliomodel.dto.Ja035bDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * W_JA035B 해외주식 매매내역 MyBatis 매퍼
 */
@Mapper
public interface Ja035bMapper {

    /**
     * 해외주식 매매내역 목록 조회 (d_ja035b)
     */
    List<Ja035bDto> selectList(@Param("corpGr") String corpGr,
                               @Param("ymd") String ymd,
                               @Param("trCd") String trCd,
                               @Param("fundCd") String fundCd);

    /**
     * 해외주식 잔고 목록 조회 (매도 시 보유종목 자동 불러오기용: SYM0YZ + SYM0YA)
     */
    List<Ja035bDto> selectBalanceList(@Param("corpGr") String corpGr,
                                      @Param("ymd") String ymd,
                                      @Param("fundCd") String fundCd);

    /**
     * 당일 펀드별 최대 TR_SEQ 조회
     */
    Long selectMaxTrSeq(@Param("corpGr") String corpGr,
                        @Param("ymd") String ymd,
                        @Param("fundCd") String fundCd);

    /**
     * SYT0MG 신규 등록
     */
    int insertSyt0mg(Ja035bDto dto);

    int ensureExcelSecurity(Ja035bDto dto);

    /**
     * SYT0MG 수정
     */
    int updateSyt0mg(Ja035bDto dto);

    /**
     * SYT0MG 삭제
     */
    int deleteSyt0mg(Ja035bDto dto);

    /**
     * 통화별 환율 조회 (F_CURRENCY_RT)
     */
    BigDecimal selectCurrencyRate(@Param("corpGr") String corpGr,
                                  @Param("ymd") String ymd,
                                  @Param("currency") String currency);

    /**
     * 달력 하이라이트용 매매일자 목록 조회 (SYT0MG)
     */
    List<String> selectHighlightDates(@Param("corpGr") String corpGr,
                                      @Param("objId") String objId);
}
