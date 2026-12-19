package com.example.leviathan.problem.facade;

import com.example.leviathan.member.exception.MemberErrorCode;
import com.example.leviathan.member.exception.MemberException;

import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.member.service.MemberService;
import com.example.leviathan.problem.db.entity.Problem;
import com.example.leviathan.problem.facade.response.FindByAllProblemResponse;
import com.example.leviathan.problem.facade.response.FindProblemResponse;
import com.example.leviathan.problem.facade.response.MyProblemResponse;
import com.example.leviathan.problem.facade.response.ProblemLikeResponse;
import com.example.leviathan.problem.facade.response.RunProblemResponse;
import com.example.leviathan.problem.controller.request.RunProblemRequest;
import com.example.leviathan.problem.controller.request.SaveProblemRequest;
import com.example.leviathan.problem.controller.request.SubmitProblemRequest;
import com.example.leviathan.problem.controller.request.UpdateProblemRequest;
import com.example.leviathan.problem.service.ProblemLikesService;
import com.example.leviathan.problem.service.ProblemGenerationService;
import com.example.leviathan.problem.service.ProblemService;
import com.example.leviathan.review.db.entity.Review;
import com.example.leviathan.review.service.ReviewService;
import com.example.leviathan.review.service.SubmissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProblemFacade {

    private final ProblemService problemService;
    private final ProblemLikesService problemLikesService;
    private final ProblemGenerationService problemGenerationService;
    private final ReviewService reviewService;
    private final SubmissionService submissionService;
    private final MemberService memberService;

    @Transactional
    public void saveProblem(final Long memberId, final SaveProblemRequest dto) {
        Member member = memberService.getMemberId(memberId);

        problemService.create(member, dto.title(), dto.question(), dto.hint(), dto.lv());
    }

    public FindProblemResponse findProblem(final Long problemId) {
        return toFindProblemResponse(problemService.getProblem(problemId));
    }

    private FindProblemResponse toFindProblemResponse(final Problem problem) {
        return FindProblemResponse.of(problem, problemLikesService.count(problem), reviewService.correctRate(problem));
    }

    public List<FindByAllProblemResponse> findByAllProblem() {
        return problemService.findAll().stream()
                .map(problem -> FindByAllProblemResponse.of(
                        problem,
                        problemLikesService.count(problem),
                        reviewService.correctRate(problem)
                ))
                .toList();
    }

    @Transactional
    public void updateProblem(final Long memberId, final UpdateProblemRequest dto) {
        Member member = memberService.getMemberId(memberId);

        problemService.update(member, dto.problemId(), dto.title(), dto.question(), dto.hint(), dto.lv());
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void startProblem(final Long memberId, final Long problemId) {
        Member member = memberService.getMemberId(memberId);
        Problem problem = problemService.getProblem(problemId);

        submissionService.start(member, problem);
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void stopProblem(final Long memberId) {
        submissionService.stop(memberService.getMemberId(memberId));
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public RunProblemResponse runProblem(final Long memberId, final RunProblemRequest dto) {
        Member member = memberService.getMemberId(memberId);
        Problem problem = problemService.getProblem(dto.problemId());

        return RunProblemResponse.from(submissionService.run(member, problem, dto.answer(), dto.typedCommand()));
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public String submitProblem(final Long memberId, final SubmitProblemRequest dto) {
        Member member = memberService.getMemberId(memberId);
        Problem problem = problemService.getProblem(dto.problemId());

        Review review = submissionService.submit(member, problem);

        return review.isCorrect() ? "맞았습니다!!" : "틀렸습니다";
    }

    @Transactional
    public String likeUpProblem(final Long memberId, final Long problemId) {
        Member member = memberService.getMemberId(memberId);
        Problem problem = problemService.getProblem(problemId);

        return problemLikesService.toggle(member, problem) ? "Favorite added." : "Favorite removed.";
    }

    public List<Long> getAllProblemIds() {
        return problemService.findAll().stream()
                .map(Problem::getId)
                .toList();
    }

    public Long getProblemLikeCount(final Long problemId) {
        return problemLikesService.count(problemService.getProblem(problemId));
    }

    public boolean checkProblemLike(final Long problemId, final Long memberId) {
        Member member = memberService.getMemberId(memberId);

        return problemLikesService.isLiked(member, problemService.getProblem(problemId));
    }

    public List<ProblemLikeResponse> getUserLikedProblems(final Long memberId) {
        Member member = memberService.getMemberId(memberId);

        return problemLikesService.findLikedProblems(member).stream()
                .map(ProblemLikeResponse::from)
                .toList();
    }

    public List<MyProblemResponse> getMyProblems(final Long memberId) {
        Member member = memberService.getMemberId(memberId);

        return problemGenerationService.findGeneratedBy(member).stream()
                .map(MyProblemResponse::from)
                .toList();
    }
}
