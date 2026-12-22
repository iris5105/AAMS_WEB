package com.kfp.aams.domain.dailyadvisory.controller;

import com.kfp.aams.domain.dailyadvisory.dto.ProposalCommentDto;
import com.kfp.aams.domain.dailyadvisory.dto.ProposalMasterDto;
import com.kfp.aams.domain.dailyadvisory.service.ProposalService;
import com.kfp.aams.menu.service.MenuService;
import com.kfp.aams.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import java.nio.charset.StandardCharsets;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class ProposalController {

    private final ProposalService proposalService;
    private final MenuService menuService;
    private final com.kfp.aams.common.service.DddwService dddwService;

    @GetMapping({ "/views/w_proposal", "/views/dailyadvisory/w_proposal" })
    public String viewProposal(@AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(name = "corpGr", required = false) String paramCorpGr,
            @CookieValue(name = "savedCorpGr", required = false) String cookieCorpGr1,
            @CookieValue(name = "corpGr", required = false) String cookieCorpGr2,
            Model model,
            jakarta.servlet.http.HttpSession session) {
        String corpGr = resolveCorpGr(paramCorpGr, cookieCorpGr1, cookieCorpGr2, principal);
        String adminYn = (principal != null && principal.getAdminYn() != null) ? principal.getAdminYn() : "N";

        String addWhere = null;
        if (!"Y".equalsIgnoreCase(adminYn)) {
            addWhere = "corp_gr = '" + corpGr + "'";
        }

        var corpList = dddwService.getDddwList("CORP_GR", 1, addWhere, null, session);

        model.addAttribute("corpGr", corpGr);
        model.addAttribute("adminYn", adminYn);
        model.addAttribute("corpList", corpList);
        model.addAttribute("masterList", java.util.Collections.emptyList());

        var menuDto = menuService.getMenuByPgmId("w_proposal");
        String fullpgm2 = (menuDto != null) ? menuDto.getFullpgm2() : "시스템관리 > System > 건의사항/개선요청 관리";
        model.addAttribute("fullpgm2", fullpgm2);

        return "views/dailyadvisory/w_proposal";
    }

    @GetMapping("/api/proposal/master")
    @ResponseBody
    public List<ProposalMasterDto> getMasterList(@AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(name = "corpGr", required = false) String paramCorpGr,
            @CookieValue(name = "savedCorpGr", required = false) String cookieCorpGr1,
            @CookieValue(name = "corpGr", required = false) String cookieCorpGr2) {
        String corpGr = resolveCorpGr(paramCorpGr, cookieCorpGr1, cookieCorpGr2, principal);
        return proposalService.getProposalMasterList(corpGr);
    }

    @GetMapping("/api/proposal/comment")
    @ResponseBody
    public List<ProposalCommentDto> getCommentList(@AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(name = "corpGr", required = false) String paramCorpGr,
            @CookieValue(name = "savedCorpGr", required = false) String cookieCorpGr1,
            @CookieValue(name = "corpGr", required = false) String cookieCorpGr2,
            @RequestParam(name = "ymd", required = false) String ymd,
            @RequestParam(name = "proposer", required = false) String proposer) {
        String corpGr = resolveCorpGr(paramCorpGr, cookieCorpGr1, cookieCorpGr2, principal);
        String gsUser = (principal != null && principal.getUserNm() != null && !principal.getUserNm().isBlank())
                ? principal.getUserNm()
                : (principal != null ? principal.getUserId() : "");
        return proposalService.getProposalCommentList(corpGr, ymd, proposer, gsUser);
    }

    @org.springframework.web.bind.annotation.PostMapping("/api/proposal/save")
    @ResponseBody
    public java.util.Map<String, Object> saveProposal(@AuthenticationPrincipal UserPrincipal principal,
                                                      @org.springframework.web.bind.annotation.RequestBody com.kfp.aams.domain.dailyadvisory.dto.ProposalSaveRequestDto requestDto,
                                                      @RequestParam(name = "corpGr", required = false) String paramCorpGr,
                                                      @CookieValue(name = "savedCorpGr", required = false) String cookieCorpGr1,
                                                      @CookieValue(name = "corpGr", required = false) String cookieCorpGr2) {
        String corpGr = resolveCorpGr(paramCorpGr, cookieCorpGr1, cookieCorpGr2, principal);
        if (requestDto.getCorpGr() == null || requestDto.getCorpGr().isBlank()) {
            requestDto.setCorpGr(corpGr);
        }
        String username = (principal != null && principal.getUserNm() != null && !principal.getUserNm().isBlank())
                ? principal.getUserNm()
                : (principal != null ? principal.getUserId() : "USER");

        boolean admin = principal != null && "Y".equalsIgnoreCase(principal.getAdminYn());
        int count = proposalService.saveProposal(requestDto, username, admin);
        if (requestDto.getMasterList() != null && requestDto.getMasterList().size() == 1) {
            var completed = requestDto.getMasterList().get(0).getContentYmd();
            return java.util.Map.of("success", true, "count", count, "message", "저장되었습니다.",
                    "contentYmd", completed == null ? "" : completed.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }
        return java.util.Map.of("success", true, "count", count, "message", "저장되었습니다.");
    }

    @org.springframework.web.bind.annotation.PostMapping("/api/proposal/file")
    @ResponseBody
    public java.util.Map<String, Object> uploadProposalFile(@AuthenticationPrincipal UserPrincipal principal,
            @RequestParam String corpGr, @RequestParam String ymd, @RequestParam String proposer,
            @RequestParam("file") MultipartFile file) throws java.io.IOException {
        String username = principal == null ? "" : (principal.getUserNm() != null && !principal.getUserNm().isBlank()
                ? principal.getUserNm() : principal.getUserId());
        boolean admin = principal != null && "Y".equalsIgnoreCase(principal.getAdminYn());
        String extension = proposalService.uploadProposalFile(corpGr, ymd, proposer, file, username, admin);
        return java.util.Map.of("success", true, "extension", extension,
                "fileName", file.getOriginalFilename(), "message", "파일이 첨부되었습니다.");
    }

    @org.springframework.web.bind.annotation.PostMapping("/api/proposal/file/open")
    @ResponseBody
    public ResponseEntity<Void> openProposalFile(@AuthenticationPrincipal UserPrincipal principal,
            @RequestParam String corpGr, @RequestParam String ymd, @RequestParam String proposer,
            jakarta.servlet.http.HttpServletRequest request) throws java.io.IOException {
        if (principal == null || !System.getProperty("os.name").startsWith("Windows")
                || !java.net.InetAddress.getByName(request.getRemoteAddr()).isLoopbackAddress()
                || !List.of("localhost", "127.0.0.1", "[::1]", "::1").contains(request.getServerName())
                || !"same-origin".equals(request.getHeader("Sec-Fetch-Site"))
                || (!"Y".equalsIgnoreCase(principal.getAdminYn()) && !corpGr.equals(principal.getCorpGr()))) {
            return ResponseEntity.status(403).build();
        }
        var proposal = proposalService.getProposalFile(corpGr, ymd, proposer);
        com.kfp.aams.domain.dailyadvisory.service.ProposalFileOpener.open(proposal);
        return ResponseEntity.noContent().build();
    }

    @org.springframework.web.bind.annotation.GetMapping("/api/proposal/file")
    public ResponseEntity<byte[]> downloadProposalFile(@RequestParam String corpGr, @RequestParam String ymd,
            @RequestParam String proposer) throws java.io.IOException {
        var proposal = proposalService.getProposalFile(corpGr, ymd, proposer);
        String fileName = proposal.getOrgFname() == null || proposal.getOrgFname().isBlank()
                ? "proposal." + proposal.getFexp() : proposal.getOrgFname();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(fileName, StandardCharsets.UTF_8).build().toString())
                .body(com.kfp.aams.domain.dailyadvisory.service.ProposalArchive.unpack(
                        proposal.getOrgFname(), proposal.getData()));
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/api/proposal/file")
    @ResponseBody
    public java.util.Map<String, Object> deleteProposalFile(@AuthenticationPrincipal UserPrincipal principal,
            @RequestParam String corpGr, @RequestParam String ymd, @RequestParam String proposer) {
        String username = principal == null ? "" : (principal.getUserNm() != null && !principal.getUserNm().isBlank()
                ? principal.getUserNm() : principal.getUserId());
        boolean admin = principal != null && "Y".equalsIgnoreCase(principal.getAdminYn());
        proposalService.deleteProposalFile(corpGr, ymd, proposer, username, admin);
        return java.util.Map.of("success", true, "message", "첨부파일이 삭제되었습니다.");
    }

    private String resolveCorpGr(String paramCorpGr, String cookieCorpGr1, String cookieCorpGr2,
            UserPrincipal principal) {
        if (paramCorpGr != null && !paramCorpGr.isBlank())
            return paramCorpGr;
        if (principal != null && principal.getCorpGr() != null && !principal.getCorpGr().isBlank())
            return principal.getCorpGr();
        if (cookieCorpGr1 != null && !cookieCorpGr1.isBlank())
            return cookieCorpGr1;
        if (cookieCorpGr2 != null && !cookieCorpGr2.isBlank())
            return cookieCorpGr2;
        return "";
    }
}
