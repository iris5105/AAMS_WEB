package com.kfp.aams.domain.codemanagement.service;

import com.kfp.aams.domain.codemanagement.dto.ManualDto;
import com.kfp.aams.domain.codemanagement.dto.ManualDetailDto;
import com.kfp.aams.domain.codemanagement.dto.ManualSaveRequest;
import com.kfp.aams.domain.codemanagement.mapper.ManualMapper;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ManualService {
    private static final DateTimeFormatter BFNAME_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
    private final ManualMapper mapper;

    public List<ManualDto> master(String bun, String userId, String keyword) { return mapper.selectMaster(bun, userId, keyword); }
    public List<ManualDetailDto> detail(String bun, String bfname) { return mapper.selectDetail(bun, bfname); }

    @Transactional
    public int save(String userId, String userNm, boolean canDelete, ManualSaveRequest request) {
        if (request == null) return 0;
        int count = 0;
        String actor = (userNm != null && !userNm.isBlank()) ? userNm : userId;

        if (request.getMasters() != null) {
            for (ManualDto dto : request.getMasters()) {
                if (dto == null) continue;
                boolean isDeleted = Boolean.TRUE.equals(dto.getIsDeleted()) || "D".equalsIgnoreCase(dto.getRowStatus());
                boolean isNew = Boolean.TRUE.equals(dto.getIsNew()) || "C".equalsIgnoreCase(dto.getRowStatus());
                boolean isUpdated = Boolean.TRUE.equals(dto.getIsUpdated()) || "U".equalsIgnoreCase(dto.getRowStatus());

                if (isDeleted) {
                    if (!canDelete) {
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "삭제 권한이 없습니다.");
                    }
                    if (dto.getBfname() != null && !dto.getBfname().isBlank()) {
                        mapper.deleteDetailsByBfname(dto.getBfname());
                        count += mapper.deleteMaster(dto.getBfname());
                    }
                } else if (isNew) {
                    if (dto.getBun() == null || dto.getBun().isBlank()) dto.setBun(request.getBun());
                    if (dto.getBfname() == null || dto.getBfname().isBlank()) {
                        dto.setBfname(LocalDateTime.now().format(BFNAME_FMT) + "_" + userId);
                    }
                    if (dto.getWorkUser() == null || dto.getWorkUser().isBlank()) dto.setWorkUser(actor);
                    dto.setUpdateUser(actor);
                    count += mapper.insertMaster(dto);
                } else if (isUpdated) {
                    if (!canDelete && dto.getWorkUser() != null && !dto.getWorkUser().equals(actor)
                            && dto.getUpdateUser() != null && !dto.getUpdateUser().equals(actor)
                            && !"%".equals(dto.getUpdateUser())) {
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "수정 권한이 없습니다.");
                    }
                    dto.setUpdateUser(actor);
                    count += mapper.updateMaster(dto);
                }
            }
        }

        if (request.getDetails() != null) {
            AtomicInteger offset = new AtomicInteger(0);
            for (ManualDetailDto dto : request.getDetails()) {
                if (dto == null) continue;
                boolean isDeleted = Boolean.TRUE.equals(dto.getIsDeleted()) || "D".equalsIgnoreCase(dto.getRowStatus());
                boolean isNew = Boolean.TRUE.equals(dto.getIsNew()) || "C".equalsIgnoreCase(dto.getRowStatus());
                boolean isUpdated = Boolean.TRUE.equals(dto.getIsUpdated()) || "U".equalsIgnoreCase(dto.getRowStatus());

                if (isDeleted) {
                    if (!canDelete) {
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "삭제 권한이 없습니다.");
                    }
                    count += mapper.deleteDetail(dto);
                } else if (isNew) {
                    if (dto.getCreDt() == null) {
                        dto.setCreDt(LocalDateTime.now().plusNanos(offset.getAndIncrement() * 1_000_000L));
                    }
                    if (dto.getPoint() == null || dto.getPoint().isBlank()) dto.setPoint("0");
                    count += mapper.insertDetail(dto);
                } else if (isUpdated) {
                    count += mapper.updateDetail(dto);
                }
            }
        }

        return count;
    }

    @Transactional
    public String prepareReportKey(String corpGr, String userId, String prevRtKey, List<String> bfnames) {
        if (prevRtKey != null && !prevRtKey.isBlank()) {
            mapper.deleteRowidIn(prevRtKey);
        }
        String nextRtKey = (corpGr != null ? corpGr.trim() : "") + (userId != null ? userId.trim() : "")
                + LocalDateTime.now().format(BFNAME_FMT);
        if (bfnames != null) {
            for (String bfname : bfnames) {
                if (bfname != null && !bfname.isBlank()) {
                    mapper.insertRowidIn(nextRtKey, bfname);
                }
            }
        }
        return nextRtKey;
    }
}
