package com.kfp.aams.common.controller;

import com.kfp.aams.common.dto.DddwDto;
import com.kfp.aams.common.service.DddwService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/common/dddw")
@RequiredArgsConstructor
public class DddwController {

    private final DddwService dddwService;

    /**
     * REST Endpoint for DropDownDataWindow options
     * Example: GET /api/common/dddw?dddwNm=corp_gr_1&addWhere=USE_YN='Y'
     */
    @GetMapping
    public List<DddwDto> getDddwList(@RequestParam(name = "dddwId", required = false) String dddwId,
                                     @RequestParam(name = "dddwNm", required = false) String dddwNm,
                                     @RequestParam(name = "seq", defaultValue = "1") Integer seq,
                                     @RequestParam(name = "corpGr", required = false) String corpGr,
                                     @RequestParam(name = "addWhere", required = false) String addWhere,
                                     @RequestParam(name = "addOrderBy", required = false) String addOrderBy,
                                     HttpSession session) {
        String targetId = (dddwId != null && !dddwId.isBlank()) ? dddwId : dddwNm;
        return dddwService.getDddwList(targetId, seq, corpGr, addWhere, addOrderBy, session);
    }

    /**
     * DDDW 캐시 수동 초기화
     */
    @GetMapping("/clear-cache")
    public java.util.Map<String, Object> clearCache() {
        dddwService.clearCache();
        return java.util.Map.of("success", true, "message", "DDDW 캐시가 초기화되었습니다.");
    }
}
