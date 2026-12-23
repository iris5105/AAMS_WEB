package com.kfp.aams.common.service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.export.HtmlExporter;
import net.sf.jasperreports.engine.type.OrientationEnum;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleHtmlExporterOutput;
import net.sf.jasperreports.export.SimpleHtmlReportConfiguration;

/**
 * JasperReports HTML 미리보기 공통 유틸리티.
 * - 세로(Portrait) 리포트: 기본 확대 비율(150%, zoomRatio=1.5f) 적용
 * - 가로(Landscape) 리포트: 뷰어 좌우 폭에 꽉 차도록 자동 맞춤(fit-to-width) 스타일/스크립트 주입
 */
public final class JasperHtmlExportSupport {

    public static final float DEFAULT_PORTRAIT_ZOOM_RATIO = 1.5f;

    private static final String LANDSCAPE_FIT_SNIPPET = """
            <style>
              html, body { margin: 0 !important; padding: 0 !important; width: 100% !important; overflow-x: hidden !important; background: #ffffff; }
              body > table { width: 100% !important; }
              body > table > tbody > tr > td[width="50%"] { display: none !important; width: 0 !important; padding: 0 !important; }
              body > table > tbody > tr > td[align="center"] { padding: 0 !important; }
              table.jrPage { margin: 0 auto !important; }
            </style>
            <script>
            (function () {
              var baseWidth = 0;
              function fitLandscapeToWidth() {
                var page = document.querySelector('table.jrPage');
                if (!page) return;
                if (!baseWidth) {
                  document.body.style.zoom = '1';
                  baseWidth = page.getBoundingClientRect().width || page.offsetWidth || 0;
                }
                if (!baseWidth) return;
                var avail = document.documentElement.clientWidth || window.innerWidth;
                if (avail > 0) {
                  var scale = (avail - 4) / baseWidth;
                  document.body.style.zoom = String(scale);
                }
              }
              window.addEventListener('resize', fitLandscapeToWidth);
              if (document.readyState === 'loading') {
                document.addEventListener('DOMContentLoaded', fitLandscapeToWidth);
              } else {
                fitLandscapeToWidth();
              }
              setTimeout(fitLandscapeToWidth, 50);
            })();
            </script>
            """;

    private JasperHtmlExportSupport() {
    }

    public static boolean isLandscape(JasperPrint jasperPrint) {
        if (jasperPrint == null) {
            return false;
        }
        if (jasperPrint.getOrientationValue() == OrientationEnum.LANDSCAPE) {
            return true;
        }
        return jasperPrint.getPageWidth() > jasperPrint.getPageHeight();
    }

    public static byte[] exportHtml(JasperPrint jasperPrint) throws Exception {
        return exportHtml(jasperPrint, DEFAULT_PORTRAIT_ZOOM_RATIO);
    }

    public static byte[] exportHtml(JasperPrint jasperPrint, float portraitZoomRatio) throws Exception {
        boolean landscape = isLandscape(jasperPrint);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            HtmlExporter exporter = new HtmlExporter();
            exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
            exporter.setExporterOutput(new SimpleHtmlExporterOutput(out, "UTF-8"));
            SimpleHtmlReportConfiguration config = new SimpleHtmlReportConfiguration();
            // 가로 리포트는 1.0 기준으로 출력 후 브라우저 뷰어 폭에 맞춰 좌우 꽉 차게 자동 스케일링
            config.setZoomRatio(landscape ? 1.0f : portraitZoomRatio);
            exporter.setConfiguration(config);
            exporter.exportReport();

            byte[] rawBytes = out.toByteArray();
            if (!landscape) {
                return rawBytes;
            }

            String html = new String(rawBytes, StandardCharsets.UTF_8);
            int bodyCloseIdx = html.lastIndexOf("</body>");
            if (bodyCloseIdx >= 0) {
                html = html.substring(0, bodyCloseIdx) + LANDSCAPE_FIT_SNIPPET + html.substring(bodyCloseIdx);
            } else {
                html = html + LANDSCAPE_FIT_SNIPPET;
            }
            return html.getBytes(StandardCharsets.UTF_8);
        }
    }
}
