package com.example.leviathan.review.service;

import com.example.leviathan.review.exception.ReviewErrorCode;
import com.example.leviathan.review.exception.ReviewException;

import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.problem.db.entity.Problem;
import com.example.leviathan.review.model.DailyActivity;
import com.example.leviathan.review.model.MemberStatistics;
import com.example.leviathan.review.model.ProblemStatistics;
import com.example.leviathan.review.db.entity.Review;
import com.example.leviathan.review.db.repository.ReviewRepository;
import com.example.leviathan.review.model.SolvedProblem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {

    private final ReviewRepository reviewRepository;

    public List<Review> findAll() {
        return reviewRepository.findAll();
    }

    public Review getById(final Long reviewId) {
        return reviewRepository.findDetailById(reviewId).orElseThrow(() -> new ReviewException(ReviewErrorCode.REVIEW_NOT_FOUND));
    }

    public List<Review> findByProblem(final Problem problem) {
        return reviewRepository.findByProblemId(problem);
    }

    public List<Review> findByProblemAndMember(final Problem problem, final Member member) {
        return reviewRepository.findByProblemIdAndMemberId(problem, member);
    }

    public List<Review> findByMember(final Member member) {
        return reviewRepository.findByMemberId(member);
    }

    public double correctRate(final Problem problem) {
        long totalSubmissions = reviewRepository.countByProblemId(problem);

        long correctSubmissions = reviewRepository.countByProblemIdAndIsRight(problem, Review.RIGHT);

        return Review.correctRate(totalSubmissions, correctSubmissions);
    }

    public List<SolvedProblem> findSolvedProblems(final Member member) {
        return reviewRepository.findByMemberIdAndIsRight(member, Review.RIGHT).stream()
                .map(review -> new SolvedProblem(review.getProblemId().getId()))
                .distinct()
                .toList();
    }

    public List<SolvedProblem> findWrongProblems(final Member member) {
        return reviewRepository.findWrongProblemsDetailedByMember(member);
    }

    public List<DailyActivity> getActivityHistory(final Member member) {
        return reviewRepository.countSolvedProblemsPerDay(member).stream()
                .map(row -> new DailyActivity(
                        row[0].toString(),
                        (Long) row[1]))
                .toList();
    }

    public MemberStatistics getStatistics(final Member member) {
        return new MemberStatistics(
                reviewRepository.countDistinctSolvedProblems(member),
                reviewRepository.countDistinctTriedProblems(member),
                reviewRepository.countAllSubmissions(member)
        );
    }

    public ProblemStatistics getProblemStatistics(final Problem problem) {
        return new ProblemStatistics(
                reviewRepository.countByProblemId(problem),
                reviewRepository.countByProblemIdAndIsRight(problem, Review.RIGHT),
                reviewRepository.countUniqueCorrectUsersByProblem(problem)
        );
    }
}
