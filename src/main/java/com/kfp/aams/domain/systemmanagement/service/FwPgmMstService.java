package com.kfp.aams.domain.systemmanagement.service;

import com.kfp.aams.domain.systemmanagement.dto.FwPgmMstDto;
import com.kfp.aams.domain.systemmanagement.mapper.FwPgmMstMapper;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FwPgmMstService {
    private static final DateTimeFormatter REG_DT_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final FwPgmMstMapper mapper;

    public List<FwPgmMstDto> getTreeList() {
        return mapper.selectTreeList();
    }

    public FwPgmMstDto getDetail(String sysId, String pgmNo) {
        if (sysId == null || sysId.isBlank() || pgmNo == null || pgmNo.isBlank()) {
            throw new IllegalArgumentException("시스템ID와 프로그램번호가 필요합니다.");
        }
        return mapper.selectDetail(sysId.trim(), pgmNo.trim());
    }

    @Transactional
    public FwPgmMstDto save(FwPgmMstDto dto, String userId) {
        if (dto == null) {
            throw new IllegalArgumentException("저장할 데이터가 없습니다.");
        }
        String kind = dto.getPgmKindCode() != null ? dto.getPgmKindCode().trim() : "";
        if (kind.isEmpty()) {
            throw new IllegalArgumentException("폴더/프로그램 구분을 입력하세요.");
        }
        if ("P".equalsIgnoreCase(kind) && (dto.getPgmId() == null || dto.getPgmId().isBlank())) {
            throw new IllegalArgumentException("프로그램ID를 입력하세요.");
        }
        if (dto.getPgmNm() == null || dto.getPgmNm().isBlank()) {
            throw new IllegalArgumentException("프로그램 명칭을 입력하세요.");
        }
        if (dto.getParentPgm() == null || dto.getParentPgm().isBlank()) {
            throw new IllegalArgumentException("먼저 상위 메뉴를 선택하세요.");
        }

        String sysId = (dto.getSysId() != null && !dto.getSysId().isBlank()) ? dto.getSysId().trim() : "SY";
        dto.setSysId(sysId);

        String p1 = "1".equals(dto.getPlatformType1()) ? "1" : "0";
        String p2 = "1".equals(dto.getPlatformType2()) ? "1" : "0";
        String p3 = "1".equals(dto.getPlatformType3()) ? "1" : "0";
        dto.setPlatformType(p1 + p2 + p3);

        boolean isNew = Boolean.TRUE.equals(dto.getIsNew()) || dto.getPgmNo() == null || dto.getPgmNo().isBlank();
        if (isNew) {
            String newPgmNo = mapper.selectNewPgmNo();
            dto.setPgmNo(newPgmNo);
            mapper.insertPgmMst(dto);

            if (mapper.countRolePgmDefault(sysId, newPgmNo) == 0) {
                String regDt = LocalDateTime.now().format(REG_DT_FMT);
                mapper.insertRolePgmDefault(sysId, newPgmNo, regDt, userId != null ? userId : "");
            }
        } else {
            mapper.updatePgmMst(dto);
        }

        mapper.updateFullPgmHierarchy(sysId, dto.getPgmNo());
        return mapper.selectDetail(sysId, dto.getPgmNo());
    }

    @Transactional
    public void delete(String sysId, String pgmNo) {
        if (sysId == null || sysId.isBlank() || pgmNo == null || pgmNo.isBlank()) {
            throw new IllegalArgumentException("삭제할 항목이 선택되지 않았습니다.");
        }
        String sId = sysId.trim();
        String pNo = pgmNo.trim();
        if (mapper.countChildren(sId, pNo) > 0) {
            throw new IllegalStateException("하위 항목이 존재하기 때문에 삭제할 수 없습니다. 먼저 하위 항목을 삭제해 주세요.");
        }
        mapper.deletePgmMst(sId, pNo);
        mapper.deleteRolePgm(sId, pNo);
        mapper.deleteUserFavor(sId, pNo);
        mapper.deletePgmHelp(sId, pNo);
    }

    @Transactional
    public void reorderSiblings(List<Map<String, Object>> orders) {
        if (orders == null || orders.isEmpty()) {
            return;
        }
        for (Map<String, Object> item : orders) {
            String sysId = item.get("sysId") != null ? item.get("sysId").toString() : "SY";
            String pgmNo = item.get("pgmNo") != null ? item.get("pgmNo").toString() : "";
            Integer sortOrder = item.get("sortOrder") != null ? Integer.valueOf(item.get("sortOrder").toString()) : 0;
            if (!pgmNo.isBlank()) {
                mapper.updateSortOrder(sysId, pgmNo, sortOrder);
            }
        }
    }
}
