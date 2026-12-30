package com.kfp.aams.common.jasper;

import com.kfp.aams.common.service.RdReportService;
import java.util.Set;

/**
 * 개별 JasperReports 리포트 데이터 공급자 인터페이스.
 * 각 업무 리포트는 이 인터페이스만 구현하면 공통 컨트롤러(/api/common/jasper/**)에 자동 등록된다.
 */
public interface JasperReportProvider {

    /**
     * 대표 리포트 구분자 (예: "ja020k", "ja020k1", "ja010h")
     */
    String getReportKey();

    /**
     * 하나의 Provider가 복수 구분자(별칭 포함)를 처리할 경우 오버라이드한다.
     */
    default Set<String> getReportKeys() {
        return Set.of(getReportKey());
    }

    /** 프로그램 권한이 필요한 보고서의 메뉴 ID를 반환한다. */
    default String getRequiredProgramId() {
        return null;
    }

    /**
     * 요청 파라미터를 기반으로 JasperReports 결과물을 생성한다.
     */
    RdReportService.ExportResult generate(JasperReportRequest request) throws Exception;
}
