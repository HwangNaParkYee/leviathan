package com.example.leviathan.problem.db.repository;

import com.example.leviathan.problem.db.entity.ProblemLikes;
import com.example.leviathan.problem.db.entity.Problem;
import com.example.leviathan.member.db.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProblemLikesRepository extends JpaRepository<ProblemLikes, Long> {

    Optional<ProblemLikes> findByProblemIdAndMemberId(final Problem problemId, final Member memberId);

    Long countByProblemId(final Problem problemId);
    
    List<ProblemLikes> findByMemberId(final Member memberId);
}
