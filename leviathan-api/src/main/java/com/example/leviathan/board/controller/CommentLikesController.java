package com.example.leviathan.board.controller;

import com.example.leviathan.board.facade.ProblemQuestionCommentLikesFacade;
import com.example.leviathan.common.LeviathanResponse;
import com.example.leviathan.common.annotation.LoginId;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/comments_likes")
@RequiredArgsConstructor
public class CommentLikesController implements CommentLikesApi {

    private final ProblemQuestionCommentLikesFacade problemQuestionCommentLikesFacade;

    @Override
    @PostMapping("/{commentId}")
    public ResponseEntity<LeviathanResponse<Boolean>> toggleCommentLike(@PathVariable final Long commentId, @LoginId final String memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemQuestionCommentLikesFacade.toggleCommentLike(commentId, memberId)));
    }

    @Override
    @GetMapping("/count/{commentId}")
    public ResponseEntity<LeviathanResponse<Long>> getCommentLikeCount(@PathVariable final Long commentId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemQuestionCommentLikesFacade.getCommentLikeCount(commentId)));
    }

    @Override
    @GetMapping("/likeCheck/{commentId}")
    public ResponseEntity<LeviathanResponse<Boolean>> toggleLikeCheck(@PathVariable final Long commentId, @LoginId final String memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemQuestionCommentLikesFacade.toggleLikeCheck(commentId, memberId)));
    }
}
