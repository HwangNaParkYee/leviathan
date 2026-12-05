package com.example.leviathan.board.db.repository;

import com.example.leviathan.board.db.entity.ProblemQuestionLikes;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProblemQuestionLikesRepository extends JpaRepository<ProblemQuestionLikes, Long> {

    Optional<ProblemQuestionLikes> findByProblemQuestionIdAndMemberId(final Long articleId, final Long memberId);

    Long countByProblemQuestionId(final Long articleId);
}
