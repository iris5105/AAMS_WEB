package com.kfp.aams.domain.usportfoliomodel.service;

import com.kfp.aams.domain.usportfoliomodel.dto.Ja051cDetailDto;
import com.kfp.aams.domain.usportfoliomodel.dto.Ja051cFtpLogDto;
import com.kfp.aams.domain.usportfoliomodel.dto.Ja051cMasterDto;
import com.kfp.aams.domain.usportfoliomodel.dto.Ja051cSendRequestDto;
import com.kfp.aams.domain.usportfoliomodel.mapper.Ja051cMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * W_JA051C 핀케치 주문자료 발송 서비스
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class Ja051cService {

    @org.springframework.beans.factory.annotation.Value("${aams.exchange.upload-url:}")
    private String uploadUrl;

    private final Ja051cMapper mapper;
    private final JdbcTemplate jdbcTemplate;

    public List<Ja051cMasterDto> getMasterList(String ymd) {
        return mapper.selectMasterList(ymd);
    }

    public List<Ja051cDetailDto> getDetailList(String sendGroup) {
        return mapper.selectDetailList(sendGroup != null && !sendGroup.isBlank() ? sendGroup : "H2O%");
    }

    public List<Ja051cFtpLogDto> getFtpLogList(String corpGr, String ymd, String objId) {
        return mapper.selectFtpLogList(corpGr, ymd, objId != null && !objId.isBlank() ? objId : "table_conv_aams");
    }

    @Transactional
    public Map<String, Object> send(Ja051cSendRequestDto req, String userNm, String clientIp) {
        if (req == null || req.getYmd() == null || req.getYmd().isBlank()) {
            throw new IllegalArgumentException("발송일자가 필요합니다.");
        }

        List<Ja051cMasterDto> companies = req.getCompanies() != null
                ? req.getCompanies().stream().filter(c -> "1".equals(c.getChk())).toList()
                : List.of();
        if (companies.isEmpty()) {
            throw new IllegalArgumentException("선택된 회사가 없습니다.");
        }

        List<Ja051cDetailDto> selectedItems = req.getItems() != null
                ? req.getItems().stream().filter(i -> "1".equals(i.getChk())).toList()
                : List.of();
        if (selectedItems.isEmpty()) {
            throw new IllegalArgumentException("선택항목이 없습니다.");
        }

        List<Ja051cDetailDto> dbItems = mapper.selectDetailList("H2O%");
        Map<String, Ja051cDetailDto> dbItemMap = new HashMap<>();
        for (Ja051cDetailDto d : dbItems) {
            dbItemMap.put(d.getTableNm() + "_" + d.getTableSeq(), d);
        }

        List<String> targetDates = mapper.selectTargetDates(req.getYmd());
        if (targetDates == null || targetDates.isEmpty()) {
            targetDates = List.of(req.getYmd());
        }

        if (uploadUrl == null || uploadUrl.isBlank()) {
            throw new IllegalArgumentException("자료 업로드 주소(aams.exchange.upload-url)를 설정하세요.");
        }
        var copies = new HashMap<String, java.nio.file.Path>();
        var targets = new HashMap<String, Ja051cMasterDto>();
        for (var target : getMasterList(req.getYmd())) targets.put(target.getCorpGr(), target);
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        Map<String, String> itemBigoMap = new LinkedHashMap<>();

        for (Ja051cMasterDto company : companies) {
            String corpGr = company.getCorpGr();
            if (!targets.containsKey(corpGr)) throw new IllegalArgumentException("대상 회사를 다시 조회하세요.");
            String corpNm = Objects.toString(targets.get(corpGr).getCompanyName(), corpGr);
            String lsKey = corpGr + ts;

            for (Ja051cDetailDto reqItem : selectedItems) {
                String itemKey = reqItem.getTableNm() + "_" + reqItem.getTableSeq();
                Ja051cDetailDto dbItem = dbItemMap.get(itemKey);
                if (dbItem == null) {
                    throw new IllegalArgumentException("전송항목을 다시 조회하세요.");
                }

                for (String targetYmd : targetDates) {
                    String ymd8 = targetYmd.replaceAll("[^0-9]", "");
                    String ymdDot = ymd8.length() == 8
                            ? ymd8.substring(0, 4) + "." + ymd8.substring(4, 6) + "." + ymd8.substring(6, 8)
                            : targetYmd;
                    String seq5 = String.format("%05d", dbItem.getTableSeq() != null ? dbItem.getTableSeq() : 0L);
                    String saveFile = "0" + corpGr + "_" + dbItem.getTableNm() + seq5 + "_" + ymd8 + ".txt";

                    var file = ExchangeFile.file(ymd8, saveFile);
                    String status;
                    if ("1".equals(dbItem.getFileCopy()) && copies.containsKey(itemKey)) {
                        try {
                            java.nio.file.Files.createDirectories(file.getParent());
                            java.nio.file.Files.copy(copies.get(itemKey), file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                        } catch (java.io.IOException ex) {
                            throw new java.io.UncheckedIOException("자료 파일 복사 실패", ex);
                        }
                        status = "filecopy";
                    } else {
                        status = "filewrite : " + generateXmlFile(dbItem, corpGr, ymd8, ymdDot, saveFile) + "건";
                        copies.put(itemKey, file);
                    }

                    String qkey = "s" + lsKey + ymd8 + seq5;
                    String remoteDir = "/data/" + ymd8;
                    upload(file, remoteDir);

                    Map<String, Object> qlogParams = new HashMap<>();
                    qlogParams.put("qkey", qkey);
                    qlogParams.put("corpGr", corpGr);
                    qlogParams.put("ymd", ymd8);
                    qlogParams.put("sendIp", dbItem.getHostIp());
                    qlogParams.put("sendUser", userNm != null ? userNm : "");
                    qlogParams.put("title", corpNm + " 주문자료 핀케치 발송");
                    qlogParams.put("fname", saveFile);
                    qlogParams.put("sendPc", clientIp != null ? clientIp : "");
                    mapper.insertFtpQlog(qlogParams);

                    Map<String, Object> sftpParams = new HashMap<>();
                    sftpParams.put("sftpKey", qkey);
                    sftpParams.put("ymd", ymd8);
                    sftpParams.put("sftpIp", dbItem.getFtpIp());
                    sftpParams.put("sftpPort", dbItem.getFtpPort() != null ? dbItem.getFtpPort() : "22");
                    sftpParams.put("sftpUser", dbItem.getFtpUser());
                    sftpParams.put("sftpPw", dbItem.getFtpPw());
                    sftpParams.put("remoteDir", (dbItem.getFtpPath() != null ? dbItem.getFtpPath() : "/home/aams") + remoteDir);
                    sftpParams.put("fname", saveFile);
                    sftpParams.put("localDir", remoteDir);
                    mapper.insertSftpQ(sftpParams);

                    itemBigoMap.put(itemKey, corpGr + " : " + ymdDot + " " + status);
                }
            }
            mapper.updateSzx0aaH2o(corpGr);
        }

        return Map.of(
                "success", true,
                "message", "핀케치 자료 생성 및 발송 큐 등록을 완료했습니다.",
                "itemBigoMap", itemBigoMap
        );
    }

    void upload(java.nio.file.Path file, String directory) {
        var form = new org.springframework.util.LinkedMultiValueMap<String, Object>();
        form.add("filename", file.getFileName().toString());
        form.add("subdir", directory);
        form.add("overwrite", "true");
        form.add("file1", new org.springframework.core.io.FileSystemResource(file));
        var factory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10000);
        factory.setReadTimeout(60000);
        var response = new org.springframework.web.client.RestTemplate(factory)
                .postForEntity(uploadUrl, form, String.class);
        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null
                || !response.getBody().trim().startsWith("uploaded:")) {
            throw new IllegalStateException("자료 업로드 실패 " + file.getFileName());
        }
    }

    private int generateXmlFile(Ja051cDetailDto item, String corpGr, String ymd8, String ymdDot, String saveFile) {
        String sql = item.getSelectSql();
        if (sql == null || sql.isBlank()) {
            throw new IllegalArgumentException("전송항목 SQL이 없습니다.");
        }
        String safeCorp = corpGr.replace("'", "''");
        String resolvedSql = sql
                .replace("':corp_gr'", "'" + safeCorp + "'")
                .replace(":corp_gr", "'" + safeCorp + "'")
                .replace("2000.01.01", ymdDot)
                .replace("2000.12.31", ymdDot);

        String[] headers = item.getHeaderNm() != null ? item.getHeaderNm().split("@") : new String[0];
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(resolvedSql);

        ExchangeFile.write(ymd8, saveFile, Arrays.asList(headers), rows);
        return rows.size();
    }
}
