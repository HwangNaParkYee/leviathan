package com.example.leviathan.problem.db.repository;

import com.example.leviathan.problem.db.entity.Problem;
import com.example.leviathan.problem.db.entity.ProblemVerification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProblemVerificationRepository extends JpaRepository<ProblemVerification, Long> {

    Optional<ProblemVerification> findByProblem(final Problem problem);
}
