package com.example.leviathan.review.db.repository;

import com.example.leviathan.review.db.entity.Review;
import com.example.leviathan.review.model.SolvedProblem;
import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.problem.db.entity.Problem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    @Query("SELECT r.memberId.id, r.isRight " +
            "FROM Review r " +
            "WHERE r.problemId.id = :problemId " +
            "ORDER BY r.memberId.id, r.createDate ASC")
    List<Object[]> findFirstReviewByProblem(@Param("problemId") final Long problemId);


    @Query("SELECT r FROM Review r LEFT JOIN FETCH r.memberId LEFT JOIN FETCH r.problemId WHERE r.id = :reviewId")
    Optional<Review> findDetailById(@Param("reviewId") final Long reviewId);

    List<Review> findByProblemId(final Problem problemId);

    List<Review> findByProblemIdAndMemberId(final Problem problemId, final Member memberId);

    List<Review> findByMemberId(final Member memberId);

    // 특정 문제(problemId)의 전체 제출 횟수
    long countByProblemId(final Problem problemId);

    // 특정 문제(problemId)의 맞춘 횟수 (isRight = 1)
    long countByProblemIdAndIsRight(final Problem problemId, final Long isRight);

    List<Review> findByMemberIdAndIsRight(final Member member, final Long isRight);

    @Query("SELECT DISTINCT new com.example.leviathan.review.model.SolvedProblem(r.problemId.id) " +
            "FROM Review r " +
            "WHERE r.memberId = :member " +
            "AND r.problemId.id NOT IN (" +
            "   SELECT r2.problemId.id FROM Review r2 " +
            "   WHERE r2.memberId = :member AND r2.isRight = 1" +
            ") ")
    List<SolvedProblem> findWrongProblemsDetailedByMember(@Param("member") final Member member);


    @Query("SELECT FUNCTION('DATE', r.createDate), COUNT(r) " +
            "FROM Review r " +
            "WHERE r.memberId = :member " +
            "GROUP BY FUNCTION('DATE', r.createDate) " +
            "ORDER BY FUNCTION('DATE', r.createDate) ASC")
    List<Object[]> countSolvedProblemsPerDay(@Param("member") final Member member);

    @Query("SELECT COUNT(DISTINCT r.problemId.id) " +
            "FROM Review r " +
            "WHERE r.memberId = :member AND r.isRight = 1")
    Long countDistinctSolvedProblems(@Param("member") final Member member);

    @Query("SELECT COUNT(DISTINCT r.problemId.id) " +
            "FROM Review r " +
            "WHERE r.memberId = :member")
    Long countDistinctTriedProblems(@Param("member") final Member member);

    @Query("SELECT COUNT(r) FROM Review r WHERE r.memberId = :member")
    Long countAllSubmissions(@Param("member") final Member member);
    
    // 문제별 통계를 위한 쿼리
    @Query("SELECT COUNT(DISTINCT r.memberId.id) FROM Review r WHERE r.problemId = :problem AND r.isRight = 1")
    Long countUniqueCorrectUsersByProblem(@Param("problem") final Problem problem);
}
