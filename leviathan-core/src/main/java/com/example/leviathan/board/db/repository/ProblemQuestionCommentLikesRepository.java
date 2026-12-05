package com.example.leviathan.board.db.repository;

import com.example.leviathan.board.db.entity.ProblemQuestionComment;
import com.example.leviathan.board.db.entity.ProblemQuestionCommentLikes;
import com.example.leviathan.member.db.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProblemQuestionCommentLikesRepository extends JpaRepository<ProblemQuestionCommentLikes, Long> {
    Optional<ProblemQuestionCommentLikes> findByCommentAndMember(final ProblemQuestionComment problemQuestionComment, final Member member);

    long countByComment(final ProblemQuestionComment problemQuestionComment);

}
