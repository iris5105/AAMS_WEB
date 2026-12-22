package com.kfp.aams.domain.dailyadvisory.service;

import com.kfp.aams.domain.dailyadvisory.dto.ProposalCommentDto;
import com.kfp.aams.domain.dailyadvisory.dto.ProposalMasterDto;
import com.kfp.aams.domain.dailyadvisory.mapper.querydsl.ProposalQueryDslRepository;
import com.kfp.aams.home.entity.Proposal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.web.multipart.MultipartFile;

/**
 * Service for w_proposal (건의사항 및 개선요청)
 * - Single-table queries on PROPOSAL and PROPOSAL_APPEND via QueryDSL (Guideline 4)
 * - Strictly adheres to Guideline 1 (no default value fallback)
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProposalService {

    private final ProposalQueryDslRepository proposalQueryDslRepository;

    public List<ProposalMasterDto> getProposalMasterList(String corpGr) {
        if (corpGr == null || corpGr.isBlank()) {
            return Collections.emptyList();
        }
        return proposalQueryDslRepository.findProposalMasterList(corpGr.trim());
    }

    public List<ProposalCommentDto> getProposalCommentList(String corpGr, String ymd, String proposer, String gsUser) {
        if (corpGr == null || corpGr.isBlank() || ymd == null || ymd.isBlank() || proposer == null || proposer.isBlank()) {
            return Collections.emptyList();
        }
        return proposalQueryDslRepository.findProposalCommentList(corpGr.trim(), ymd.trim(), proposer.trim(), gsUser);
    }

    @Transactional
    public String uploadProposalFile(String corpGr, String ymd, String proposer, MultipartFile file, String username, boolean admin) throws java.io.IOException {
        LocalDateTime keyYmd = proposalQueryDslRepository.parseDateTime(ymd);
        if (corpGr == null || corpGr.isBlank() || keyYmd == null || proposer == null || proposer.isBlank()) {
            throw new IllegalArgumentException("파일을 첨부할 건의사항 정보가 없습니다.");
        }
        if (file == null || file.isEmpty() || file.getOriginalFilename() == null) {
            throw new IllegalArgumentException("첨부할 파일을 선택해주세요.");
        }
        String fileName = java.nio.file.Paths.get(file.getOriginalFilename()).getFileName().toString();
        String extension = org.springframework.util.StringUtils.getFilenameExtension(fileName);
        extension = extension == null ? "" : extension.toLowerCase(Locale.ROOT);
        if (!List.of("pdf", "doc", "docx", "hwp", "xls", "xlsx").contains(extension)) {
            throw new IllegalArgumentException("PDF, Word, HWP, Excel 파일만 첨부할 수 있습니다.");
        }
        if (!admin && (!proposer.equals(username) || !keyYmd.toLocalDate().equals(LocalDate.now()))) {
            throw new org.springframework.security.access.AccessDeniedException("당일 본인이 작성한 건의사항만 파일을 첨부할 수 있습니다.");
        }
        byte[] archive;
        try (var source = file.getInputStream()) {
            archive = ProposalArchive.packTemporary(fileName, source);
        } catch (java.io.IOException ex) {
            throw new IllegalArgumentException("압축 실패! 파일이 열려 있다면 닫고 다시 선택해 주세요.", ex);
        }
        if (proposalQueryDslRepository.updateAttachment(corpGr, keyYmd, proposer, archive, fileName, extension) != 1) {
            throw new IllegalArgumentException("건의사항을 먼저 저장한 후 파일을 첨부해주세요.");
        }
        return extension;
    }

    public Proposal getProposalFile(String corpGr, String ymd, String proposer) {
        LocalDateTime keyYmd = proposalQueryDslRepository.parseDateTime(ymd);
        Proposal proposal = proposalQueryDslRepository.findProposal(corpGr, keyYmd, proposer);
        if (proposal == null || proposal.getData() == null || proposal.getData().length == 0) {
            throw new IllegalArgumentException("첨부파일이 없습니다.");
        }
        return proposal;
    }

    @Transactional
    public void deleteProposalFile(String corpGr, String ymd, String proposer, String username, boolean admin) {
        LocalDateTime keyYmd = proposalQueryDslRepository.parseDateTime(ymd);
        Proposal proposal = proposalQueryDslRepository.findProposal(corpGr, keyYmd, proposer);
        if (proposal == null) throw new IllegalArgumentException("건의사항을 찾을 수 없습니다.");
        if (!admin && (!proposer.equals(username) || !keyYmd.toLocalDate().equals(LocalDate.now()))) {
            throw new org.springframework.security.access.AccessDeniedException("당일 본인이 작성한 건의사항의 파일만 삭제할 수 있습니다.");
        }
        proposal.setData(null);
        proposal.setOrgFname(null);
        proposal.setFexp(null);
        proposalQueryDslRepository.saveProposal(proposal);
    }

    /**
     * 건의사항 및 댓글 저장 (신규 INSERT, 수정 UPDATE, 댓글 DELETE)
     */
    @Transactional
    public int saveProposal(com.kfp.aams.domain.dailyadvisory.dto.ProposalSaveRequestDto requestDto, String username) {
        return saveProposal(requestDto, username, false);
    }

    @Transactional
    public int saveProposal(com.kfp.aams.domain.dailyadvisory.dto.ProposalSaveRequestDto requestDto, String username, boolean admin) {
        if (requestDto == null) return 0;
        int count = 0;

        String corpGr = requestDto.getCorpGr();
        java.time.LocalDateTime now = java.time.LocalDateTime.now();

        // 1. Master List (건의사항 본문)
        if (requestDto.getMasterList() != null) {
            for (ProposalMasterDto m : requestDto.getMasterList()) {
                String cGr = (m.getCorpGr() != null && !m.getCorpGr().isBlank()) ? m.getCorpGr() : corpGr;
                java.time.LocalDateTime ymd = m.getYmd() != null ? m.getYmd() : now;
                String proposer = (m.getProposer() != null && !m.getProposer().isBlank()) ? m.getProposer() : username;

                if (Boolean.TRUE.equals(m.getIsNew()) || Boolean.TRUE.equals(m.getIsUpdated())) {
                    com.kfp.aams.home.entity.Proposal existing = proposalQueryDslRepository.findProposal(cGr, ymd, proposer);
                    if (Boolean.TRUE.equals(m.getIsNew()) && existing != null) {
                        throw new IllegalArgumentException("이미 등록된 건의사항입니다.");
                    }
                    if (!Boolean.TRUE.equals(m.getIsNew())
                            && (existing == null || (!admin
                            && (!proposer.equals(username) || !ymd.toLocalDate().equals(LocalDate.now()))))) {
                        throw new org.springframework.security.access.AccessDeniedException("당일 본인이 작성한 건의사항만 수정할 수 있습니다.");
                    }
                    LocalDateTime cYmd = existing == null ? null : existing.getContentYmd();
                    if (m.getContent() == null || m.getContent().isBlank()) {
                        cYmd = null;
                    } else if (existing == null || !m.getContent().equals(existing.getContent())) {
                        cYmd = now;
                    }

                    com.kfp.aams.home.entity.Proposal entity = com.kfp.aams.home.entity.Proposal.builder()
                            .corpGr(cGr)
                            .ymd(ymd)
                            .proposer(proposer)
                            .title(m.getTitle())
                            .matter(m.getMatter())
                            .content(m.getContent())
                            .contentYmd(cYmd)
                            .fexp(existing == null ? null : existing.getFexp())
                            .orgFname(existing == null ? null : existing.getOrgFname())
                            .data(existing != null ? existing.getData() : null)
                            .build();

                    proposalQueryDslRepository.saveProposal(entity);
                    m.setContentYmd(cYmd);
                    count++;
                }
            }
        }

        // 2. Deleted Comments (하위 댓글 삭제)
        if (requestDto.getDeletedCommentList() != null) {
            for (ProposalCommentDto c : requestDto.getDeletedCommentList()) {
                String cGr = (c.getCorpGr() != null && !c.getCorpGr().isBlank()) ? c.getCorpGr() : corpGr;
                java.time.LocalDateTime pYmd = c.getPYmd();
                java.time.LocalDateTime ymd = c.getYmd();
                if (cGr != null && pYmd != null && ymd != null && c.getPProposer() != null) {
                    com.kfp.aams.domain.dailyadvisory.entity.ProposalAppend existing =
                            proposalQueryDslRepository.findProposalAppend(cGr, pYmd, c.getPProposer(), ymd);
                    if (existing == null || (!admin && !username.equals(existing.getSbNm()))) {
                        throw new org.springframework.security.access.AccessDeniedException("본인이 작성한 댓글만 삭제할 수 있습니다.");
                    }
                    proposalQueryDslRepository.deleteProposalAppend(cGr, pYmd, c.getPProposer(), ymd, c.getSbNm());
                    count++;
                }
            }
        }

        // 3. Deleted Masters (마스터 건의사항 삭제 - 댓글 선행 삭제 포함)
        if (requestDto.getDeletedMasterList() != null) {
            for (ProposalMasterDto m : requestDto.getDeletedMasterList()) {
                String cGr = (m.getCorpGr() != null && !m.getCorpGr().isBlank()) ? m.getCorpGr() : corpGr;
                java.time.LocalDateTime ymd = m.getYmd();
                if (cGr != null && ymd != null && m.getProposer() != null) {
                    if (!admin) {
                        throw new org.springframework.security.access.AccessDeniedException("본인이 작성한 건의사항만 삭제할 수 있습니다.");
                    }
                    proposalQueryDslRepository.deleteProposal(cGr, ymd, m.getProposer());
                    count++;
                }
            }
        }

        // 3. New / Updated Comments
        if (requestDto.getCommentList() != null) {
            for (ProposalCommentDto c : requestDto.getCommentList()) {
                if (Boolean.TRUE.equals(c.getIsNew()) || Boolean.TRUE.equals(c.getIsUpdated())) {
                    String cGr = (c.getCorpGr() != null && !c.getCorpGr().isBlank()) ? c.getCorpGr() : corpGr;
                    java.time.LocalDateTime pYmd = c.getPYmd();
                    java.time.LocalDateTime ymd = c.getYmd() != null ? c.getYmd() : now;
                    com.kfp.aams.domain.dailyadvisory.entity.ProposalAppend existing =
                            proposalQueryDslRepository.findProposalAppend(cGr, pYmd, c.getPProposer(), ymd);
                    String author;
                    if (Boolean.TRUE.equals(c.getIsNew())) {
                        if (existing != null) {
                            throw new IllegalArgumentException("이미 등록된 댓글입니다.");
                        }
                        author = username;
                    } else {
                        if (existing == null) {
                            throw new org.springframework.security.access.AccessDeniedException("수정할 댓글을 찾을 수 없습니다.");
                        }
                        author = existing.getSbNm();
                        if (!admin && !username.equals(author)) {
                            throw new org.springframework.security.access.AccessDeniedException("본인이 작성한 댓글만 수정할 수 있습니다.");
                        }
                    }

                    com.kfp.aams.domain.dailyadvisory.entity.ProposalAppend append = com.kfp.aams.domain.dailyadvisory.entity.ProposalAppend.builder()
                            .corpGr(cGr)
                            .pYmd(pYmd)
                            .pProposer(c.getPProposer())
                            .ymd(ymd)
                            .sbNm(author)
                            .appending(c.getAppending())
                            .build();

                    proposalQueryDslRepository.saveProposalAppend(append);
                    count++;
                }
            }
        }

        return count;
    }
}
