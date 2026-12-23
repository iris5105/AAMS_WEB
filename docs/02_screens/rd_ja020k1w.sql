SELECT tt.ymd
     , ia.fund_cd                                                  AS fund
     , ia.fund_nm
     , NVL(se.SERIES_NM,' ')                                       AS series_nm
     , ia.fst_seolj_ymd
     , t1.INVEST_AMT                                               AS wonbon
     , t1.TOTAL_ASSET
     , NVL(t1.BOND_S_UNDER,0)                                      AS BOND_S_UNDER
     , NVL(t1.BOND_S_B,0)                                          AS BOND
     , NVL(t1.STOCK_D,0)                                           AS STOCK_D
     , NVL(t1.STOCK_TOT,0)                                         AS STOCK_TOT
     , NVL(t1.STOCK_TOT,0) - NVL(t1.STOCK_D,0)                     AS STOCK_A
     , tt.jm_cd
     , tt.jm_nm
     , tt.pg_nm
     , NVL(SUM(tt.aekm), 0)                                        AS aekm
     , NVL(SUM(tt.aek), 0)                                         AS aek
     , NVL(CASE WHEN tt.jm_gr='1BOND'
                THEN SUM(CASE WHEN NVL(tt.pg_cd,'0100') Between '0210' AND '0330'
                              THEN tt.siga_aek END) END,0)         AS bond_under_aek
     , NVL(CASE WHEN tt.jm_gr='1BOND'
                THEN SUM(CASE WHEN NVL(tt.pg_cd,'0100') Between '0210' AND '0330'
                              THEN 0 ELSE tt.siga_aek END) END,0)  AS bond_wo_aek
     , NVL(CASE WHEN tt.jm_gr='2BOND'
                THEN SUM(CASE WHEN NVL(tt.pg_cd,'0100') Between '0210' AND '0330'
                              THEN tt.siga_aek END) END,0)         AS bond_s_under_aek
     , NVL(CASE WHEN tt.jm_gr='2BOND'
                THEN SUM(CASE WHEN NVL(tt.pg_cd,'0100') Between '0210' AND '0330'
                              THEN 0 ELSE tt.siga_aek END) END,0)  AS bond_s_wo_aek
     , NVL(SUM(CASE WHEN tt.jm_gr='3CASH'
                    THEN tt.siga_aek END), 0)                      AS cash_aek
  FROM SZM0IA ia
  LEFT OUTER JOIN szx0se se  ON se.corp_gr   = ia.corp_gr
                            AND se.SERIES_GB = ia.SERIES_GB
     , UZM0HY t1
     , (SELECT t1.ymd
             , '1BOND'                                       AS jm_gr
             , t1.jm_cd
             , cj.cj_nm || '_' || t1.buy_date                AS jm_nm
             , NVL(t1.BFIL_AEKM,0) + NVL(t1.MEIB_AEKM,0)
                                   - NVL(t1.MEDO_AEKM,0)     AS AEKM
             , NVL(t1.BFIL_CHUI_AEK,0) + NVL(t1.MEIB_AEK,0)
                                       - NVL(t1.MEDO_AEK,0)  AS aek
             , t1.siga_aek
             , j.pg_cd
             , F_SZX0GR ('Y5',j.pg_cd)                       AS pg_nm
          FROM SCM0CM t1
             , SCM0CJ cj
             , SCM1J  j
         WHERE t1.corp_gr = ':(corp_gr)'
           AND t1.fund_cd = ':(fund_cd)'
           AND t1.ymd     Between TO_DATE (':(fymd)','yyyymmdd') AND TO_DATE(':(tymd)','yyyymmdd')
           AND cj.corp_gr = t1.corp_gr
           AND cj.jm_cd   = t1.jm_cd
           AND j.corp_gr  = t1.corp_gr
           AND j.fund_cd  = t1.fund_cd
           AND j.jm_cd    = t1.jm_cd
           AND j.buy_date = t1.buy_date
        UNION ALL
        SELECT t1.ymd
             , CASE WHEN hj.cash_cd IN ('ZS','ZF')
                    THEN '2BOND'
                    ELSE '3CASH'
               END
             , t1.jm_cd
             , hj.hj_nm
             , NVL(t1.BFIL_AEKM,0) + NVL(t1.MEIB_AEKM,0)
                                   - NVL(t1.MEDO_AEKM,0)
             , NVL(t1.BFIL_CHUI_AEK,0) + NVL(t1.MEIB_AEK,0)
                                       - NVL(t1.MEDO_AEK,0)
             , t1.siga_aek
             , hj.pg_cd
             , F_SZX0GR ('Y6',hj.pg_cd)  AS pg_nm
          FROM SHM0HM t1
             , SHM0HJ hj
         WHERE t1.corp_gr = ':(corp_gr)'
           AND t1.fund_cd = ':(fund_cd)'
           AND t1.ymd     Between TO_DATE (':(fymd)','yyyymmdd') AND TO_DATE(':(tymd)','yyyymmdd')
           AND hj.corp_gr = t1.corp_gr
           AND hj.jm_cd   = t1.jm_cd
        UNION ALL
        SELECT t1.ymd
             , '3CASH'
             , t1.jm_cd
             , t1.jm_nm
             , 0
             , 0
             , t1.siga_aek
             , NULL
             , NULL
          FROM UZM0UI t1
         WHERE t1.corp_gr        = ':(corp_gr)'
           AND t1.fund_cd        = ':(fund_cd)'
           AND t1.ymd            Between TO_DATE (':(fymd)','yyyymmdd') AND TO_DATE(':(tymd)','yyyymmdd')
           AND LENGTH(t1.jm_cd)  = 5
           AND (t1.jm_nm LIKE '%미수입%' OR t1.jm_nm LIKE '%미지급%')
        ) tt
 WHERE ia.corp_gr = ':(corp_gr)'
   AND ia.fund_cd = ':(fund_cd)'
   AND t1.corp_gr = ia.corp_gr
   AND t1.fund_cd = ia.fund_cd
   AND tt.ymd     = t1.ymd
 GROUP BY tt.ymd          , ia.fund_cd      , ia.fund_nm      , se.SERIES_NM    , ia.fst_seolj_ymd
        , t1.INVEST_AMT   , t1.TOTAL_ASSET  , t1.BOND_S_UNDER , t1.BOND_S       , t1.BOND_B, t1.BOND_S_B

        , t1.STOCK_D      , t1.STOCK_TOT    , tt.jm_gr        , tt.jm_cd        , tt.jm_nm        , tt.pg_nm
 ORDER BY tt.ymd DESC, tt.jm_gr, tt.jm_cd, tt.jm_nm
