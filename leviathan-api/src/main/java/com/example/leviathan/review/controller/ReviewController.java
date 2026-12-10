package com.example.leviathan.review.controller;

import com.example.leviathan.common.LeviathanResponse;
import com.example.leviathan.common.annotation.LoginId;
import com.example.leviathan.review.facade.ReviewFacade;
import com.example.leviathan.review.facade.response.ActivityHistoryResponse;
import com.example.leviathan.review.facade.response.MyPageStatisticsResponse;
import com.example.leviathan.review.facade.response.ProblemStatisticsResponse;
import com.example.leviathan.review.facade.response.ReviewResponse;
import com.example.leviathan.review.facade.response.SolvedProblemResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController implements ReviewApi {

    private final ReviewFacade reviewFacade;

    @Override
    @GetMapping("/all")
    public ResponseEntity<LeviathanResponse<List<ReviewResponse>>> getAllReviews() {
        return ResponseEntity.ok().body(LeviathanResponse.success(reviewFacade.getAllReviews()));
    }

    @Override
    @GetMapping("/problem/{problemId}")
    public ResponseEntity<LeviathanResponse<List<ReviewResponse>>> getReviewsByProblemId(@PathVariable final Long problemId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(reviewFacade.findByProblemIdReview(problemId)));
    }

    @Override
    @GetMapping("/problem_member/{problemId}")
    public ResponseEntity<LeviathanResponse<List<ReviewResponse>>> getReviewsByProblemIdAndMemberId(@PathVariable final Long problemId, @LoginId final Long memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(reviewFacade.findByProblemIdMemberIdReview(problemId, memberId)));
    }

    @Override
    @GetMapping("/member")
    public ResponseEntity<LeviathanResponse<List<ReviewResponse>>> getReviewsByMemberId(@LoginId final Long memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(reviewFacade.findByMemberIdReview(memberId)));
    }

    @Override
    @GetMapping("/detail/{detailId}")
    public ResponseEntity<LeviathanResponse<ReviewResponse>> getReviewById(@PathVariable final Long detailId, @LoginId final Long memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(reviewFacade.findByReviewId(detailId, memberId)));
    }

    @Override
    @GetMapping("/my-page/solved-problems")
    public ResponseEntity<LeviathanResponse<List<SolvedProblemResponse>>> getSolvedProblems(@LoginId final Long memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(reviewFacade.findSolvedProblems(memberId)));
    }

    @Override
    @GetMapping("/my-page/wrong-problems")
    public ResponseEntity<LeviathanResponse<List<SolvedProblemResponse>>> getWrongProblems(@LoginId final Long memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(reviewFacade.findWrongProblems(memberId)));
    }

    @Override
    @GetMapping("/my-page/activity-history")
    public ResponseEntity<LeviathanResponse<List<ActivityHistoryResponse>>> getActivityHistory(@LoginId final Long memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(reviewFacade.getActivityHistory(memberId)));
    }

    @Override
    @GetMapping("/my-page/statistics")
    public ResponseEntity<LeviathanResponse<MyPageStatisticsResponse>> getStatistics(@LoginId final Long memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(reviewFacade.getStatistics(memberId)));
    }

    @Override
    @GetMapping("/problem-statistics/{problemId}")
    public ResponseEntity<LeviathanResponse<ProblemStatisticsResponse>> getProblemStatistics(@PathVariable final Long problemId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(reviewFacade.getProblemStatistics(problemId)));
    }
}
