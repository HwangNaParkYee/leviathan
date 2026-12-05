package com.example.leviathan.board.db.repository;

import com.example.leviathan.board.db.entity.ProblemQuestion;
import com.example.leviathan.board.db.entity.ProblemQuestionComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProblemQuestionCommentRepository extends JpaRepository<ProblemQuestionComment, Long> {
    Long countByProblemQuestionId(final ProblemQuestion problemQuestionId);

    List<ProblemQuestionComment> findByProblemQuestionId(final ProblemQuestion problemQuestion);

}
