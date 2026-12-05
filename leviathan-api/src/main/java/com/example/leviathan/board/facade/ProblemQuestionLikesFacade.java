package com.example.leviathan.board.facade;

import com.example.leviathan.board.db.entity.ProblemQuestion;
import com.example.leviathan.board.service.ProblemQuestionLikesService;
import com.example.leviathan.board.service.ProblemQuestionService;
import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.member.exception.MemberErrorCode;
import com.example.leviathan.member.exception.MemberException;
import com.example.leviathan.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProblemQuestionLikesFacade {

    private final ProblemQuestionLikesService problemQuestionLikesService;
    private final ProblemQuestionService problemQuestionService;
    private final MemberService memberService;

    @Transactional
    public void toggleLike(final String memberId, final Long articleId) {
        Member member = getMember(memberId);
        ProblemQuestion problemQuestion = problemQuestionService.getById(articleId);

        problemQuestionLikesService.toggle(member, problemQuestion);
    }

    public boolean isLiked(final String memberId, final Long articleId) {
        Member member = getMember(memberId);
        ProblemQuestion problemQuestion = problemQuestionService.getById(articleId);

        return problemQuestionLikesService.isLiked(member, problemQuestion);
    }

    private Member getMember(final String memberId) {
        Member member = memberService.findByLoginId(memberId);

        return member;
    }
}
