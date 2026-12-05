package com.example.leviathan.board.facade;

import com.example.leviathan.member.exception.MemberErrorCode;
import com.example.leviathan.member.exception.MemberException;

import com.example.leviathan.board.service.ProblemQuestionCommentLikesService;
import com.example.leviathan.board.service.ProblemQuestionCommentService;
import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProblemQuestionCommentLikesFacade {

    private final ProblemQuestionCommentLikesService problemQuestionCommentLikesService;
    private final ProblemQuestionCommentService problemQuestionCommentService;
    private final MemberService memberService;

    @Transactional
    public boolean toggleCommentLike(final Long commentId, final String memberId) {
        Member member = memberService.findByLoginId(memberId);

        return problemQuestionCommentLikesService.toggle(member, problemQuestionCommentService.getById(commentId));
    }

    public boolean toggleLikeCheck(final Long commentId, final String memberId) {
        Member member = memberService.findByLoginId(memberId);

        return !problemQuestionCommentLikesService.isLiked(member, problemQuestionCommentService.getById(commentId));
    }

    public long getCommentLikeCount(final Long commentId) {
        return problemQuestionCommentLikesService.count(problemQuestionCommentService.getById(commentId));
    }
}
