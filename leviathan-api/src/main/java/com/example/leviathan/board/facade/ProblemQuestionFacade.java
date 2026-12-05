package com.example.leviathan.board.facade;


import com.example.leviathan.board.db.entity.ProblemQuestion;
import com.example.leviathan.board.controller.request.UpdateArticleRequest;
import com.example.leviathan.board.facade.response.FindByAllArticleResponse;
import com.example.leviathan.board.facade.response.FindByArticleResponse;
import com.example.leviathan.board.facade.response.FindByProblemResponse;
import com.example.leviathan.board.controller.request.SaveArticleRequest;
import com.example.leviathan.board.facade.response.SaveArticleResponse;
import com.example.leviathan.board.service.ProblemQuestionLikesService;
import com.example.leviathan.board.service.ProblemQuestionService;
import com.example.leviathan.board.service.ProblemQuestionCommentService;
import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.member.service.MemberService;
import com.example.leviathan.problem.db.entity.Problem;
import com.example.leviathan.problem.service.ProblemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProblemQuestionFacade {

    private final ProblemQuestionService problemQuestionService;
    private final ProblemQuestionLikesService problemQuestionLikesService;
    private final ProblemQuestionCommentService problemQuestionCommentService;
    private final ProblemService problemService;
    private final MemberService memberService;

    @Transactional
    public SaveArticleResponse saveArticle(final String memberId, final SaveArticleRequest dto) {
        Member member = memberService.findByLoginId(memberId);

        Problem problem = dto.problemId() == null ? null : problemService.getProblem(dto.problemId());

        ProblemQuestion problemQuestion = problemQuestionService.write(member, problem, dto.title(), dto.content(), dto.code());

        return SaveArticleResponse.from(problemQuestion);
    }

    @Transactional
    public void deleteArticle(final String memberId, final Long articleId) {
        Member member = memberService.findByLoginId(memberId);
        problemQuestionService.delete(articleId, member);
    }

    @Transactional
    public void updateArticle(final String memberId, final UpdateArticleRequest dto, final Long articleId) {
        Member member = memberService.findByLoginId(memberId);

        problemQuestionService.update(articleId, member, dto.title(), dto.content(), dto.code());
    }

    public FindByArticleResponse findByArticle(final Long articleId) {
        ProblemQuestion problemQuestion = problemQuestionService.getById(articleId);
        return FindByArticleResponse.of(problemQuestion, problemQuestionLikesService.count(problemQuestion));
    }

    public List<FindByAllArticleResponse> findByAllArticle() {
		return problemQuestionService.findAll().stream()
				.map(article -> FindByAllArticleResponse.of(
						article,
						problemQuestionLikesService.count(article),
						problemQuestionCommentService.countByArticle(article)
				))
				.toList();
    }

    public List<FindByProblemResponse> findByProblemId(final Long problemId) {
        Problem problem = problemService.getProblem(problemId);

        return problemQuestionService.findByProblem(problem).stream()
                .map(article -> FindByProblemResponse.of(
                        article,
                        problemQuestionLikesService.count(article),
                        problemQuestionCommentService.countByArticle(article)
                ))
                .toList();
    }
}
