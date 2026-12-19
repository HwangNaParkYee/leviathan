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
import com.example.leviathan.review.service.CommandHistoryService;
import com.example.leviathan.review.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewFacade {

    private final ReviewService reviewService;
    private final ProblemService problemService;
    private final MemberService memberService;
    private final CommandHistoryService commandHistoryService;

    public List<ReviewResponse> getAllReviews() {
        return toPublicReviewResponses(reviewService.findAll());
    }

    public List<ReviewResponse> findByProblemIdReview(final Long problemId) {
        Problem problem = problemService.getProblem(problemId);
        return toPublicReviewResponses(reviewService.findByProblem(problem));
    }

    public List<ReviewResponse> findByProblemIdMemberIdReview(final Long problemId, final Long memberId) {
        Member member = memberService.getMemberId(memberId);
        Problem problem = problemService.getProblem(problemId);
        return toReviewResponses(reviewService.findByProblemAndMember(problem, member));
    }

    public List<ReviewResponse> findByMemberIdReview(final Long memberId) {
        Member member = memberService.getMemberId(memberId);
        return toReviewResponses(reviewService.findByMember(member));
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public ReviewResponse findByReviewId(final Long reviewId, final Long memberId) {
        Member member = memberService.getMemberId(memberId);
        Review review = reviewService.getById(reviewId);
        String answer = review.isAnswerVisibleTo(member) ? commandHistoryService.read(review) : null;

        return ReviewResponse.of(review, answer);
    }

    public List<SolvedProblemResponse> findSolvedProblems(final Long memberId) {
        Member member = memberService.getMemberId(memberId);
        return toSolvedProblemResponses(reviewService.findSolvedProblems(member));
    }

    public List<SolvedProblemResponse> findWrongProblems(final Long memberId) {
        Member member = memberService.getMemberId(memberId);
        return toSolvedProblemResponses(reviewService.findWrongProblems(member));
    }

    public List<ActivityHistoryResponse> getActivityHistory(final Long memberId) {
        Member member = memberService.getMemberId(memberId);
        return reviewService.getActivityHistory(member).stream()
                .map(ActivityHistoryResponse::from)
                .toList();
    }

    public MyPageStatisticsResponse getStatistics(final Long memberId) {
        Member member = memberService.getMemberId(memberId);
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

    private List<ReviewResponse> toPublicReviewResponses(final List<Review> reviews) {
        return reviews.stream()
                .map(ReviewResponse::forPublic)
                .toList();
    }

    private List<SolvedProblemResponse> toSolvedProblemResponses(final List<SolvedProblem> problems) {
        return problems.stream()
                .map(SolvedProblemResponse::from)
                .toList();
    }
}
