package com.example.leviathan.problem.db.repository;

import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.problem.db.entity.Problem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProblemRepository extends JpaRepository<Problem, Long> {
    List<Problem> findAllByMember(final Member member);

    List<Problem> findAll();

	@Query("select p from Problem p where p.deletedAt is null")
	List<Problem> findAllProblemNotDeleted();
}
