package com.example.leviathan.board.db.repository;

import com.example.leviathan.board.db.entity.ProblemQuestion;
import com.example.leviathan.problem.db.entity.Problem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProblemQuestionRepository extends JpaRepository<ProblemQuestion, Long> {
    List<ProblemQuestion> findByProblemId(final Problem proble);
}
