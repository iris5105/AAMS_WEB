package com.kfp.aams.domain.dailyadvisory.mapper;

import com.kfp.aams.domain.dailyadvisory.dto.Ja010oMasterDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * MyBatis Mapper for w_ja010o (d_ja010o1.srd / SJM0JM + SJM0JM_COLL + SJM0JJ)
 */
@Mapper
public interface Ja010oMapper {

    /**
     * 주식 신용/대출잔고 내역 조회 (d_ja010o1.srd)
     */
    List<Ja010oMasterDto> selectJa010oList(@Param("corpGr") String corpGr, 
                                          @Param("ymd") java.time.LocalDate ymd, 
                                          @Param("fundCd") String fundCd);
}
