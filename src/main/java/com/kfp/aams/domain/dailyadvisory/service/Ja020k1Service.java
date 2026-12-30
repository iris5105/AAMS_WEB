package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.common.jasper.JasperReportProvider;
import com.kfp.aams.common.jasper.JasperReportRequest;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.dailyadvisory.dto.GuganDto;
import com.kfp.aams.domain.dailyadvisory.dto.Ja020k1MasterDto;
import com.kfp.aams.domain.dailyadvisory.mapper.Uzm0hyMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class Ja020k1Service implements JasperReportProvider {

    @Override
    public String getReportKey() {
        return "ja020k1";
    }

    @Override
    public RdReportService.ExportResult generate(JasperReportRequest request) throws Exception {
        return generateReport(
                request.getCorpGr(),
                request.get("fundCd"),
                request.get("fundNm"),
                request.getDate("ymd"),
                request.get("gugan"),
                request.getFormat());
    }

    private final Uzm0hyMapper uzm0hyMapper;
    private final Ja020k1JasperReportService jasperReportService;
    private final com.kfp.aams.common.service.WorkDateService workDateService;

    /**
     * 회사그룹별 기준일자 조회
     */
    public String getWorkDate(String corpGr) {
        return workDateService.getWorkDate(corpGr);
    }

    public List<Ja020k1MasterDto> selectUzm0hyList(String corpGr, LocalDate ymd) {
        if (corpGr == null || corpGr.isBlank() || ymd == null) {
            return Collections.emptyList();
        }
        return uzm0hyMapper.selectUzm0hyList(corpGr, ymd);
    }

    public static class GuganReportParam {
        private String mrdName;
        private String guganText;
        private String fymd;
        private String tymd;

        public GuganReportParam() {}

        public GuganReportParam(String mrdName, String guganText, String fymd, String tymd) {
            this.mrdName = mrdName;
            this.guganText = guganText;
            this.fymd = fymd;
            this.tymd = tymd;
        }

        public String getMrdName() { return mrdName; }
        public void setMrdName(String mrdName) { this.mrdName = mrdName; }

        public String getGuganText() { return guganText; }
        public void setGuganText(String guganText) { this.guganText = guganText; }

        public String getFymd() { return fymd; }
        public void setFymd(String fymd) { this.fymd = fymd; }

        public String getTymd() { return tymd; }
        public void setTymd(String tymd) { this.tymd = tymd; }

        public static GuganReportParamBuilder builder() {
            return new GuganReportParamBuilder();
        }

        public static class GuganReportParamBuilder {
            private String mrdName;
            private String guganText;
            private String fymd;
            private String tymd;

            public GuganReportParamBuilder mrdName(String mrdName) { this.mrdName = mrdName; return this; }
            public GuganReportParamBuilder guganText(String guganText) { this.guganText = guganText; return this; }
            public GuganReportParamBuilder fymd(String fymd) { this.fymd = fymd; return this; }
            public GuganReportParamBuilder tymd(String tymd) { this.tymd = tymd; return this; }

            public GuganReportParam build() {
                return new GuganReportParam(mrdName, guganText, fymd, tymd);
            }
        }
    }

    public GuganReportParam calculateGuganParam(String corpGr, String fundCd, LocalDate ymd, String gugan) {
        GuganDto gu = uzm0hyMapper.selectGugan(corpGr, fundCd, ymd);

        String mrdName;
        String guganText;
        String fymd;
        String tymd;

        String guganClean = (gugan != null) ? gugan.trim() : "";
        String ymdStr = (ymd != null) ? ymd.toString() : "";
        String ymdDot = (ymd != null) ? ymd.toString().replace("-", ".") : "";

        if ("1".equals(guganClean)) {
            mrdName = "rd_ja020k1w.mrd";
            BigDecimal m3Gu = (gu != null && gu.getM3Gu() != null) ? gu.getM3Gu() : BigDecimal.ZERO;
            if (m3Gu.compareTo(new BigDecimal("2")) <= 0) {
                fymd = ymdStr;
                tymd = ymdStr;
                guganText = "설정 후 3개월 미경과 구간 : " + ymdDot;
            } else if (m3Gu.compareTo(new BigDecimal("999")) == 0) {
                fymd = ymdStr;
                tymd = ymdStr;
                guganText = "만기3개월 미만 충족구간";
            } else {
                fymd = (gu != null && gu.getM3Fymd() != null) ? gu.getM3Fymd().toString() : ymdStr;
                tymd = (gu != null && gu.getM3Tymd() != null) ? gu.getM3Tymd().toString() : ymdStr;
                guganText = (gu != null) ? gu.getG1Text() : "";
            }
        } else if ("2".equals(guganClean)) {
            mrdName = "rd_ja020k2w.mrd";
            BigDecimal g3Gu = (gu != null && gu.getG3Gu() != null) ? gu.getG3Gu() : BigDecimal.ZERO;
            if (g3Gu.compareTo(BigDecimal.ONE) == 0) {
                fymd = ymdStr;
                tymd = ymdStr;
                guganText = "설정 후 분기 3개월 미경과 구간 : " + ymdDot;
            } else if (g3Gu.compareTo(new BigDecimal("999")) == 0) {
                fymd = (gu != null && gu.getG3bFymd() != null) ? gu.getG3bFymd().toString() : ymdStr;
                tymd = (gu != null && gu.getG3bTymd() != null) ? gu.getG3bTymd().toString() : ymdStr;
                guganText = "만기전 3개월 제외구간 : " + fymd.replace("-", ".") + " - " + tymd.replace("-", ".");
            } else {
                fymd = (gu != null && gu.getG3bFymd() != null) ? gu.getG3bFymd().toString() : ymdStr;
                tymd = (gu != null && gu.getG3bTymd() != null) ? gu.getG3bTymd().toString() : ymdStr;
                guganText = (gu != null) ? gu.getG2Text() : "";
            }
        } else {
            mrdName = "rd_ja020k3w.mrd";
            fymd = (gu != null && gu.getB3Fymd() != null) ? gu.getB3Fymd().toString() : ymdStr;
            tymd = (gu != null && gu.getB3Tymd() != null) ? gu.getB3Tymd().toString() : ymdStr;
            guganText = (gu != null) ? gu.getG3Text() : "";
        }

        log.debug("[JA020K1-GUGAN] corpGr={}, fundCd={}, ymd={}, gugan='{}', fymd={}, tymd={}, guganText={}",
                corpGr, fundCd, ymdStr, guganClean, fymd, tymd, guganText);

        return GuganReportParam.builder()
                .mrdName(mrdName)
                .guganText(guganText)
                .fymd(fymd)
                .tymd(tymd)
                .build();
    }

    public RdReportService.ExportResult generateReport(String corpGr, String fundCd, String fundNm,
                                                      LocalDate ymd, String gugan, String format) throws Exception {
        GuganReportParam param = calculateGuganParam(corpGr, fundCd, ymd, gugan);
        return jasperReportService.generateReport(
                corpGr, fundCd, fundNm, param.getGuganText(), param.getFymd(), param.getTymd(), format);
    }
}
