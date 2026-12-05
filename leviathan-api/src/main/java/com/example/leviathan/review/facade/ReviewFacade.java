package com.example.leviathan.review.facade;

import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.member.service.MemberService;
import com.example.leviathan.problem.db.entity.Problem;
import com.example.leviathan.problem.service.ProblemService;
import com.example.leviathan.review.db.entity.Review;
import com.example.leviathan.review.model.SolvedProblem;
import com.example.leviathan.review.facade.response.ActivityHistoryResponse;
import com.example.leviathan.review.facade.response.MyPageStatisticsResponse;
import com.example.leviathan.review.facade.response.ProblemStatisticsResponse;
import com.example.leviathan.review.facade.response.ReviewResponse;
import com.example.leviathan.review.facade.response.SolvedProblemResponse;
import com.example.leviathan.review.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewFacade {

    private final ReviewService reviewService;
    private final ProblemService problemService;
    private final MemberService memberService;

    public List<ReviewResponse> getAllReviews() {
        return toReviewResponses(reviewService.findAll());
    }

    public List<ReviewResponse> findByProblemIdReview(final Long problemId) {
        Problem problem = problemService.getProblem(problemId);
        return toReviewResponses(reviewService.findByProblem(problem));
    }

    public List<ReviewResponse> findByProblemIdMemberIdReview(final Long problemId, final String memberId) {
        Member member = memberService.findByLoginId(memberId);
        Problem problem = problemService.getProblem(problemId);
        return toReviewResponses(reviewService.findByProblemAndMember(problem, member));
    }

    public List<ReviewResponse> findByMemberIdReview(final String memberId) {
        Member member = memberService.findByLoginId(memberId);
        return toReviewResponses(reviewService.findByMember(member));
    }

    public ReviewResponse findByReviewId(final Long reviewId) {
        return ReviewResponse.from(reviewService.getById(reviewId));
    }

    public List<SolvedProblemResponse> findSolvedProblems(final String memberId) {
        Member member = memberService.findByLoginId(memberId);
        return toSolvedProblemResponses(reviewService.findSolvedProblems(member));
    }

    public List<SolvedProblemResponse> findWrongProblems(final String memberId) {
        Member member = memberService.findByLoginId(memberId);
        return toSolvedProblemResponses(reviewService.findWrongProblems(member));
    }

    public List<ActivityHistoryResponse> getActivityHistory(final String memberId) {
        Member member = memberService.findByLoginId(memberId);
        return reviewService.getActivityHistory(member).stream()
                .map(ActivityHistoryResponse::from)
                .toList();
    }

    public MyPageStatisticsResponse getStatistics(final String memberId) {
        Member member = memberService.findByLoginId(memberId);
        return MyPageStatisticsResponse.from(reviewService.getStatistics(member));
    }

    public ProblemStatisticsResponse getProblemStatistics(final Long problemId) {
        return ProblemStatisticsResponse.from(reviewService.getProblemStatistics(problemService.getProblem(problemId)));
    }

    private List<ReviewResponse> toReviewResponses(final List<Review> reviews) {
        return reviews.stream()
                .map(ReviewResponse::from)
                .toList();
    }

    private List<SolvedProblemResponse> toSolvedProblemResponses(final List<SolvedProblem> problems) {
        return problems.stream()
                .map(SolvedProblemResponse::from)
                .toList();
    }
}
