package com.kfp.aams.domain.dailyadvisory.mapper.querydsl;

import com.kfp.aams.domain.dailyadvisory.dto.ProposalCommentDto;
import com.kfp.aams.domain.dailyadvisory.dto.ProposalMasterDto;
import com.kfp.aams.domain.dailyadvisory.entity.ProposalAppend;
import com.kfp.aams.domain.dailyadvisory.entity.QProposalAppend;
import com.kfp.aams.home.entity.Proposal;
import com.kfp.aams.home.entity.ProposalId;
import com.kfp.aams.home.entity.QProposal;
import com.querydsl.jpa.impl.JPAQueryFactory;
import com.querydsl.core.types.Projections;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * QueryDSL Repository for PROPOSAL and PROPOSAL_APPEND single-table queries
 * - d_proposal_list.srd (PROPOSAL)
 * - d_proposal_2.srd (PROPOSAL_APPEND)
 * Adheres strictly to Guideline 1 & Guideline 4.
 */
@Repository
@RequiredArgsConstructor
public class ProposalQueryDslRepository {

    private final JPAQueryFactory queryFactory;
    private final EntityManager em;

    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public List<ProposalMasterDto> findProposalMasterList(String corpGr) {
        if (corpGr == null || corpGr.isBlank()) {
            return Collections.emptyList();
        }

        QProposal q = QProposal.proposal;
        LocalDate today = LocalDate.now();

        List<ProposalMasterDto> rows = queryFactory
                .select(Projections.bean(ProposalMasterDto.class,
                        q.corpGr.as("corpGr"), q.ymd.as("ymd"), q.proposer.as("proposer"),
                        q.title.as("title"), q.matter.as("matter"), q.contentYmd.as("contentYmd"),
                        q.content.as("content"), q.fexp.as("fexp"), q.orgFname.as("orgFname")))
                .from(q)
                .where(q.corpGr.eq(corpGr.trim()))
                .orderBy(q.ymd.desc())
                .fetch();

        return rows.stream().peek(row -> row.setSaveVisible(
                row.getYmd() != null && today.equals(row.getYmd().toLocalDate()) ? 1 : 0))
                .collect(Collectors.toList());
    }

    public List<ProposalCommentDto> findProposalCommentList(String corpGr, LocalDateTime pYmd, String proposer, String gsUser) {
        if (corpGr == null || corpGr.isBlank() || pYmd == null || proposer == null || proposer.isBlank()) {
            return Collections.emptyList();
        }

        QProposalAppend q = QProposalAppend.proposalAppend;

        List<ProposalAppend> entities = queryFactory
                .selectFrom(q)
                .where(
                        q.corpGr.eq(corpGr.trim()),
                        q.pYmd.eq(pYmd),
                        q.pProposer.eq(proposer.trim())
                )
                .orderBy(q.ymd.desc())
                .fetch();

        return entities.stream().map(e -> {
            boolean isCurrentUser = gsUser != null && gsUser.equals(e.getSbNm());
            int color = isCurrentUser ? 16711680 : 33554432;
            return ProposalCommentDto.builder()
                    .corpGr(e.getCorpGr())
                    .pYmd(e.getPYmd())
                    .pProposer(e.getPProposer())
                    .ymd(e.getYmd())
                    .sbNm(e.getSbNm())
                    .appending(e.getAppending())
                    .color(color)
                    .build();
        }).collect(Collectors.toList());
    }

    public List<ProposalCommentDto> findProposalCommentList(String corpGr, String ymdStr, String proposer, String gsUser) {
        return findProposalCommentList(corpGr, parseDateTime(ymdStr), proposer, gsUser);
    }

    public LocalDateTime parseDateTime(String text) {
        if (text == null || text.isBlank()) return null;
        try {
            return LocalDateTime.parse(text, DATETIME_FMT);
        } catch (Exception e1) {
            try {
                return LocalDate.parse(text, DateTimeFormatter.ofPattern("yyyy-MM-dd")).atStartOfDay();
            } catch (Exception e2) {
                return null;
            }
        }
    }

    public long updateAttachment(String corpGr, LocalDateTime ymd, String proposer,
                                 byte[] data, String name, String extension) {
        QProposal q = QProposal.proposal;
        return queryFactory.update(q)
                .set(q.data, data).set(q.orgFname, name).set(q.fexp, extension)
                .where(q.corpGr.eq(corpGr.trim()), q.ymd.eq(ymd), q.proposer.eq(proposer.trim()))
                .execute();
    }

    public void saveProposal(Proposal proposal) {
        if (proposal != null) {
            em.merge(proposal);
        }
    }

    public Proposal findProposal(String corpGr, LocalDateTime ymd, String proposer) {
        if (corpGr == null || ymd == null || proposer == null) return null;
        return em.find(Proposal.class, new ProposalId(corpGr.trim(), ymd, proposer.trim()));
    }

    public void saveProposalAppend(ProposalAppend append) {
        if (append != null) {
            em.merge(append);
        }
    }

    public ProposalAppend findProposalAppend(String corpGr, LocalDateTime pYmd, String pProposer, LocalDateTime ymd) {
        if (corpGr == null || pYmd == null || pProposer == null || ymd == null) return null;
        QProposalAppend q = QProposalAppend.proposalAppend;
        return queryFactory.selectFrom(q)
                .where(q.corpGr.eq(corpGr.trim()), q.pYmd.eq(pYmd), q.pProposer.eq(pProposer.trim()), q.ymd.eq(ymd))
                .fetchOne();
    }

    public long deleteProposalAppend(String corpGr, LocalDateTime pYmd, String pProposer, LocalDateTime ymd, String sbNm) {
        QProposalAppend q = QProposalAppend.proposalAppend;
        var clause = queryFactory.delete(q)
                .where(
                        q.corpGr.eq(corpGr),
                        q.pYmd.eq(pYmd),
                        q.pProposer.eq(pProposer),
                        q.ymd.eq(ymd)
                );
        if (sbNm != null && !sbNm.isBlank()) {
            clause.where(q.sbNm.eq(sbNm));
        }
        return clause.execute();
    }

    public long deleteProposal(String corpGr, LocalDateTime ymd, String proposer) {
        if (corpGr == null || ymd == null || proposer == null) return 0;
        // 1. 하위 댓글 선행 삭제
        QProposalAppend qa = QProposalAppend.proposalAppend;
        queryFactory.delete(qa)
                .where(qa.corpGr.eq(corpGr), qa.pYmd.eq(ymd), qa.pProposer.eq(proposer))
                .execute();

        // 2. 마스터 삭제
        QProposal qp = QProposal.proposal;
        return queryFactory.delete(qp)
                .where(qp.corpGr.eq(corpGr), qp.ymd.eq(ymd), qp.proposer.eq(proposer))
                .execute();
    }
}
