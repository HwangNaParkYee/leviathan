package com.example.leviathan.board.facade;

import com.example.leviathan.board.db.entity.ProblemQuestion;
import com.example.leviathan.board.facade.response.SaveCommentResponse;
import com.example.leviathan.board.facade.response.UpdateCommentResponse;
import com.example.leviathan.board.facade.response.FindByArticleIdCommentResponse;
import com.example.leviathan.board.controller.request.SaveCommentRequest;
import com.example.leviathan.board.controller.request.UpdateCommentRequest;
import com.example.leviathan.board.service.ProblemQuestionService;
import com.example.leviathan.board.service.ProblemQuestionCommentLikesService;
import com.example.leviathan.board.service.ProblemQuestionCommentService;
import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProblemQuestionCommentFacade {

    private final ProblemQuestionCommentService problemQuestionCommentService;
    private final ProblemQuestionCommentLikesService problemQuestionCommentLikesService;
    private final ProblemQuestionService problemQuestionService;
    private final MemberService memberService;

    @Transactional
    public SaveCommentResponse saveComment(final SaveCommentRequest dto, final String memberId) {
        Member member = memberService.findByLoginId(memberId);
        ProblemQuestion problemQuestion = problemQuestionService.getById(dto.articleId());

        return SaveCommentResponse.from(problemQuestionCommentService.write(member, problemQuestion, dto.content()));
    }

    @Transactional
    public UpdateCommentResponse updateComment(final Long commentId, final UpdateCommentRequest dto, final String memberId) {
        Member member = memberService.findByLoginId(memberId);

        return UpdateCommentResponse.from(problemQuestionCommentService.edit(commentId, member, dto.content()));
    }

    @Transactional
    public void deleteComment(final Long commentId, final String memberId) {
        Member member = memberService.findByLoginId(memberId);
        problemQuestionCommentService.delete(commentId, member);
    }

    public List<FindByArticleIdCommentResponse> getCommentsByArticleId(final Long articleId) {
        ProblemQuestion problemQuestion = problemQuestionService.getById(articleId);

        return problemQuestionCommentService.findByArticle(problemQuestion).stream()
                .map(comment -> FindByArticleIdCommentResponse.of(comment, problemQuestionCommentLikesService.count(comment)))
                .toList();
    }
}
