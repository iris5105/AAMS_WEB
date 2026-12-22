package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.common.service.KoreanReportFontResolver;
import com.kfp.aams.common.service.RdReportService;
import com.kfp.aams.domain.dailyadvisory.dto.Ja010m3ReportDto;
import com.kfp.aams.domain.dailyadvisory.mapper.Ja010m3Mapper;
import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

/**
 * 결산현황 (W_JA010M3) OpenHTMLtoPDF 3페이지 공식 보고서 생성 서비스.
 * - 원본 RD(rd_ja010m3_2402.mrd) 양식과 동일한 3페이지 구성:
 *   1) 계약만기 및 계약변경 안내 공문
 *   2) 일임계약만기 안내문
 *   3) 투자일임계약 만기정산 성과수수료 정산서
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class Ja010m3OpenHtmlReportService {

    private static final String TEMPLATE_NAME = "reports/ja010m3_settlement";

    private final Ja010m3Mapper ja010m3Mapper;
    private final SpringTemplateEngine templateEngine;
    private final KoreanReportFontResolver fontResolver;

    public RdReportService.ExportResult generateReport(
            String corpGr,
            String fundCd,
            String fundNm,
            String gyulYmd,
            String format) throws Exception {

        String gyulYmdClean = cleanCompactYmd(gyulYmd);
        Ja010m3ReportDto report = ja010m3Mapper.selectJa010m3FullReport(corpGr, fundCd, gyulYmdClean);

        if (report == null) {
            String companyName = ja010m3Mapper.selectCompanyName(corpGr);
            report = Ja010m3ReportDto.builder()
                    .corpGr(corpGr)
                    .fundCd(fundCd)
                    .fundNm(fundNm)
                    .gyulYmd(gyulYmdClean)
                    .companyName(companyName)
                    .officialCompanyName(companyName)
                    .build();
        } else {
            populateCommissionValues(report, corpGr, fundCd, gyulYmdClean);
        }

        log.info("[JA010M3-OPENHTML] corpGr={}, fundCd={}, gyulYmd={}, realized={}, unrealized={}, comm={}, format={}",
                corpGr, fundCd, gyulYmdClean,
                report.getRealizedSonik(), report.getUnrealizedSonik(), report.getCommissionAmt(), format);

        return renderReport(report, format);
    }

    private void populateCommissionValues(Ja010m3ReportDto report, String corpGr, String fundCd, String gyulYmdClean) {
        try {
            LinkedHashMap<String, Object> commRow = ja010m3Mapper.selectJa010m3Commission(corpGr, fundCd, gyulYmdClean);
            if (commRow != null && !commRow.isEmpty()) {
                // COMMISSION_REC 순서: (0) fund_cd, (1) sonik(실현), (2) pyunga_sonik(미실현), (3) commission_sonik(합계), (4) commission(수수료)
                List<Object> vals = new ArrayList<>(commRow.values());
                BigDecimal realized = extractDecimal(commRow, vals, 1, "SONIK", "REALIZED_SONIK");
                BigDecimal unrealized = extractDecimal(commRow, vals, 2, "PYUNGA_SONIK", "STOCK_PYUNGA", "UNREALIZED_SONIK");
                BigDecimal commBase = extractDecimal(commRow, vals, 3, "COMMISSION_SONIK", "TOTAL_SONIK");
                BigDecimal commAmt = extractDecimal(commRow, vals, 4, "COMMISSION", "SUCCESS_BOSU");

                report.setRealizedSonik(realized);
                report.setUnrealizedSonik(unrealized);
                report.setCommissionBaseSonik(commBase);
                report.setCommissionAmt(commAmt);
            }
        } catch (Exception e) {
            log.warn("[JA010M3-OPENHTML] F_COMMISSION 조회 실패(기본값 폴백): corpGr={}, fundCd={}, err={}",
                    corpGr, fundCd, e.getMessage());
        }
    }

    private BigDecimal extractDecimal(Map<String, Object> map, List<Object> orderedVals, int index, String... keys) {
        for (String key : keys) {
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
                    BigDecimal converted = toBigDecimal(entry.getValue());
                    if (converted != null) return converted;
                }
            }
        }
        if (orderedVals.size() > index) {
            return toBigDecimal(orderedVals.get(index));
        }
        return null;
    }

    private BigDecimal toBigDecimal(Object v) {
        if (v == null) return null;
        if (v instanceof BigDecimal bd) return bd;
        if (v instanceof Number n) return new BigDecimal(n.toString());
        try {
            return new BigDecimal(v.toString().trim());
        } catch (Exception ignored) {
            return null;
        }
    }

    /**
     * 테스트 및 재사용을 위한 순수 렌더링 메서드 (DB 호출 분리)
     */
    public RdReportService.ExportResult renderReport(Ja010m3ReportDto r, String format) throws Exception {
        String corpGr = safeStr(r.getCorpGr());
        String fundCd = safeStr(r.getFundCd());
        String fundNm = notBlank(r.getFundNm()) ? r.getFundNm().trim() : "결산보고서";
        String gyulYmd = cleanCompactYmd(r.getGyulYmd());

        String companyName = notBlank(r.getCompanyName()) ? r.getCompanyName().trim() : "AAMS";
        String officialCompanyName = notBlank(r.getOfficialCompanyName()) ? r.getOfficialCompanyName().trim() : companyName;
        if (!officialCompanyName.contains("주식회사") && !officialCompanyName.contains("(주)")) {
            officialCompanyName = "주식회사 " + officialCompanyName;
        }

        String shortCompanyName = companyName
                .replace("주식회사", "")
                .replace("(주)", "")
                .trim();
        String spacedCompanyName = "(주)\u00A0\u00A0" + spaceOutKorean(shortCompanyName, "\u00A0\u00A0");

        String tel = safeStr(r.getCompanyTel());
        String fax = safeStr(r.getCompanyFax());
        String telFax = "";
        if (!tel.isEmpty() && !fax.isEmpty()) {
            telFax = "Tel " + tel + ", Fax " + fax;
        } else if (!tel.isEmpty()) {
            telFax = "Tel " + tel;
        } else if (!fax.isEmpty()) {
            telFax = "Fax " + fax;
        }

        String docNoDisplay = notBlank(r.getDocNo())
                ? r.getDocNo().trim()
                : ("2402".equals(corpGr) ? "리코 경영" : shortCompanyName + " 경영");

        String brokerAcct = joinNonEmpty(" ", r.getBrokerNm(), r.getAcctNo());
        String fstSeoljYmdKr = formatKoreanYmd(r.getFstSeoljYmd());
        String renewYmdRaw = notBlank(r.getReSeoljYmd()) ? r.getReSeoljYmd()
                : (notBlank(r.getBfGyulYmd()) ? r.getBfGyulYmd() : r.getFstSeoljYmd());
        String renewYmdKr = formatKoreanYmd(renewYmdRaw);
        String gyulYmdKr = formatKoreanYmd(gyulYmd);
        String writeYmdKr = formatKoreanYmd(notBlank(r.getWriteYmd()) ? r.getWriteYmd() : gyulYmd);
        String payDueYmdKr = formatKoreanYmd(notBlank(r.getPayDueYmd()) ? r.getPayDueYmd() : gyulYmd);

        // 연장일 / 연장만기일 (재계약이 확정된 경우만 표시, 결산일과 동일하면 공란 유지)
        String extendStartYmdKr = "";
        String extendEndYmdKr = "";
        String afYmdClean = cleanCompactYmd(r.getAfGyulYmd());
        if (afYmdClean.length() == 8 && gyulYmd.length() == 8 && afYmdClean.compareTo(gyulYmd) > 0) {
            extendEndYmdKr = formatKoreanYmd(afYmdClean);
        }

        BigDecimal contractAek = r.getContractAek() != null ? r.getContractAek() : r.getTujaAek();
        BigDecimal nav = r.getNav();
        BigDecimal recontractAek = r.getRecontractAek() != null ? r.getRecontractAek() : nav;
        BigDecimal basicPer = r.getBasicPer();
        BigDecimal successPer = r.getSuccessPer();
        BigDecimal totalBosu = r.getTotalBosu() != null ? r.getTotalBosu() : BigDecimal.ZERO;
        BigDecimal successBosu = r.getSuccessBosu() != null ? r.getSuccessBosu() : BigDecimal.ZERO;

        boolean hasBasicFee = basicPer != null && basicPer.compareTo(BigDecimal.ZERO) > 0;
        boolean hasSuccessFee = successPer != null && successPer.compareTo(BigDecimal.ZERO) > 0;

        String basicFeeText = hasBasicFee ? ("연 " + formatRate(basicPer) + "%") : "없음";
        String profitBasis = "+J".equalsIgnoreCase(safeStr(r.getTargetJasan())) ? "주식수익의" : "운용수익의";
        String successRateShortText = hasSuccessFee ? (profitBasis + " " + formatRate(successPer) + "%") : "없음";
        String successCondText = hasSuccessFee ? (successRateShortText + ", 만원미만 절사") : "없음";
        String successCondCompactText = hasSuccessFee ? (successRateShortText + ", 만원미만절사") : "없음";

        String feeTypeText;
        if (hasBasicFee && hasSuccessFee) {
            feeTypeText = "기본 + 성과보수형";
        } else if (hasSuccessFee) {
            feeTypeText = "성과보수형";
        } else {
            feeTypeText = "기본보수형";
        }

        String successBosuDetailText = hasSuccessFee
                ? (formatAmount(successBosu) + "원 (" + successCondText + ")")
                : (formatAmount(successBosu) + "원");

        String ceoNm = safeStr(r.getCeoNm());
        String ceoSignLine = "(주)  " + shortCompanyName + "  대표이사"
                + (ceoNm.isEmpty() ? "" : ("  " + spaceOutKorean(ceoNm)));

        // 페이지 3 정산내역 (F_COMMISSION 값 우선, 없으면 결산 손익/성과보수로 폴백)
        BigDecimal realizedSonik = r.getRealizedSonik() != null ? r.getRealizedSonik() : BigDecimal.ZERO;
        BigDecimal unrealizedSonik = r.getUnrealizedSonik() != null ? r.getUnrealizedSonik() : BigDecimal.ZERO;
        BigDecimal commissionBaseSonik = r.getCommissionBaseSonik() != null
                ? r.getCommissionBaseSonik()
                : (r.getRealizedSonik() != null || r.getUnrealizedSonik() != null
                        ? realizedSonik.add(unrealizedSonik)
                        : (r.getSonik() != null ? r.getSonik() : BigDecimal.ZERO));
        BigDecimal commissionAmt = r.getCommissionAmt() != null ? r.getCommissionAmt() : successBosu;

        Context ctx = new Context(Locale.KOREAN);
        ctx.setVariable("logoDataUri", loadImageDataUri("static/img/report/logo_" + corpGr + ".png"));
        ctx.setVariable("stampDataUri", loadImageDataUri("static/img/report/stamp_" + corpGr + ".png"));

        ctx.setVariable("officialCompanyName", officialCompanyName);
        ctx.setVariable("spacedCompanyName", spacedCompanyName);
        ctx.setVariable("companyAddr", safeStr(r.getCompanyAddr()));
        ctx.setVariable("companyTelFax", telFax);
        ctx.setVariable("ceoSignLine", ceoSignLine);

        ctx.setVariable("docNoDisplay", docNoDisplay);
        ctx.setVariable("fundNm", fundNm);
        ctx.setVariable("productNm", notBlank(r.getProductNm()) ? r.getProductNm().trim() : "기관일임");
        ctx.setVariable("brokerAcct", brokerAcct);
        ctx.setVariable("fstSeoljYmdKr", fstSeoljYmdKr);
        ctx.setVariable("renewYmdKr", renewYmdKr);
        ctx.setVariable("gyulYmdKr", gyulYmdKr);
        ctx.setVariable("writeYmdKr", writeYmdKr);
        ctx.setVariable("payDueYmdKr", payDueYmdKr);
        ctx.setVariable("extendStartYmdKr", extendStartYmdKr);
        ctx.setVariable("extendEndYmdKr", extendEndYmdKr);

        ctx.setVariable("contractAekWonSp", formatAmount(contractAek) + " 원");
        ctx.setVariable("navWonSp", formatAmount(nav) + " 원");
        ctx.setVariable("recontractAekWonSp", formatAmount(recontractAek) + " 원");
        ctx.setVariable("successBosuWonSp", formatAmount(successBosu) + " 원");
        ctx.setVariable("successBosuWon", formatAmount(successBosu) + "원");
        ctx.setVariable("totalBosuWon", formatAmount(totalBosu) + "원");
        ctx.setVariable("successBosuDetailText", successBosuDetailText);

        ctx.setVariable("basicFeeText", basicFeeText);
        ctx.setVariable("feeTypeText", feeTypeText);
        ctx.setVariable("successRateShortText", successRateShortText);
        ctx.setVariable("successCondText", successCondText);
        ctx.setVariable("successCondCompactText", successCondCompactText);
        ctx.setVariable("depositAccount", safeStr(r.getDepositAccount()));

        ctx.setVariable("realizedSonikFmt", formatAmount(realizedSonik));
        ctx.setVariable("unrealizedSonikFmt", formatAmount(unrealizedSonik));
        ctx.setVariable("commissionBaseSonikFmt", formatAmount(commissionBaseSonik));
        ctx.setVariable("commissionAmtFmt", formatAmount(commissionAmt));

        String html = templateEngine.process(TEMPLATE_NAME, ctx);

        String safeFundNm = fundNm.replaceAll("[\\\\/:*?\"<>|]", "_");
        String baseName = gyulYmd + "_" + safeFundNm + "(" + fundCd + ")";

        String fmt = format == null ? "pdf" : format.trim().toLowerCase(Locale.ROOT);
        if (fmt.contains("htm")) {
            return new RdReportService.ExportResult(
                    html.getBytes(StandardCharsets.UTF_8),
                    baseName + ".html",
                    "text/html; charset=UTF-8");
        }

        byte[] pdfBytes = htmlToPdf(html);
        return new RdReportService.ExportResult(pdfBytes, baseName + ".pdf", "application/pdf");
    }

    private byte[] htmlToPdf(String xhtml) throws Exception {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();

            File regularFont = fontResolver.resolveRegularFont();
            if (regularFont != null && regularFont.isFile()) {
                builder.useFont(regularFont, "MalgunGothic", 400, BaseRendererBuilder.FontStyle.NORMAL, true);
            }
            File boldFont = fontResolver.resolveBoldFont();
            if (boldFont != null && boldFont.isFile()) {
                builder.useFont(boldFont, "MalgunGothic", 700, BaseRendererBuilder.FontStyle.NORMAL, true);
            }

            builder.withHtmlContent(xhtml, null);
            builder.toStream(out);
            builder.run();
            return out.toByteArray();
        }
    }

    private String loadImageDataUri(String classpathLocation) {
        ClassPathResource res = new ClassPathResource(classpathLocation);
        if (!res.exists()) {
            return null;
        }
        try (InputStream in = res.getInputStream()) {
            byte[] bytes = in.readAllBytes();
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(bytes);
        } catch (Exception e) {
            log.warn("[JA010M3-OPENHTML] 리포트 이미지 로드 실패 ({}): {}", classpathLocation, e.getMessage());
            return null;
        }
    }

    private String spaceOutKorean(String s) {
        return spaceOutKorean(s, " ");
    }

    private String spaceOutKorean(String s, String gap) {
        if (s == null || s.isBlank()) return "";
        String cleaned = s.replaceAll("\\s+", "");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cleaned.length(); i++) {
            if (i > 0) sb.append(gap);
            sb.append(cleaned.charAt(i));
        }
        return sb.toString();
    }

    private String joinNonEmpty(String sep, String a, String b) {
        String s1 = safeStr(a);
        String s2 = safeStr(b);
        if (!s1.isEmpty() && !s2.isEmpty()) return s1 + sep + s2;
        return !s1.isEmpty() ? s1 : s2;
    }

    private String formatAmount(BigDecimal val) {
        if (val == null) return "0";
        return new DecimalFormat("#,##0").format(val);
    }

    private String formatRate(BigDecimal val) {
        if (val == null) return "0";
        BigDecimal stripped = val.stripTrailingZeros();
        if (stripped.scale() <= 0) {
            return stripped.toPlainString();
        }
        return stripped.toPlainString();
    }

    private String formatKoreanYmd(String raw) {
        String compact = cleanCompactYmd(raw);
        if (compact.length() != 8) return "";
        return compact.substring(0, 4) + "년 " + compact.substring(4, 6) + "월 " + compact.substring(6, 8) + "일";
    }

    private String cleanCompactYmd(String raw) {
        if (raw == null) return "";
        String digits = raw.replaceAll("[^0-9]", "");
        return digits.length() >= 8 ? digits.substring(0, 8) : digits;
    }

    private boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    private String safeStr(String s) {
        return s == null ? "" : s.trim();
    }
}
