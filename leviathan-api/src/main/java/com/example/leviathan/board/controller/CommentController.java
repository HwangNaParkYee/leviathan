package com.example.leviathan.board.controller;

import com.example.leviathan.board.controller.request.SaveCommentRequest;
import com.example.leviathan.board.controller.request.UpdateCommentRequest;
import com.example.leviathan.board.facade.ProblemQuestionCommentFacade;
import com.example.leviathan.board.facade.response.FindByArticleIdCommentResponse;
import com.example.leviathan.board.facade.response.SaveCommentResponse;
import com.example.leviathan.board.facade.response.UpdateCommentResponse;
import com.example.leviathan.common.LeviathanResponse;
import com.example.leviathan.common.annotation.LoginId;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CommentController implements CommentApi {

    private final ProblemQuestionCommentFacade problemQuestionCommentFacade;

    @Override
    @PostMapping("/save")
    public ResponseEntity<LeviathanResponse<SaveCommentResponse>> saveComment(@RequestBody final SaveCommentRequest dto, @LoginId final String memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemQuestionCommentFacade.saveComment(dto, memberId)));
    }

    @Override
    @PutMapping("/update/{commentId}")
    public ResponseEntity<LeviathanResponse<UpdateCommentResponse>> updateComment(@PathVariable final Long commentId, @RequestBody final UpdateCommentRequest dto, @LoginId final String memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemQuestionCommentFacade.updateComment(commentId, dto, memberId)));
    }

    @Override
    @DeleteMapping("/delete/{commentId}")
    public ResponseEntity<LeviathanResponse<Void>> deleteComment(@PathVariable final Long commentId, @LoginId final String memberId) {
        problemQuestionCommentFacade.deleteComment(commentId, memberId);
        return ResponseEntity.ok().body(LeviathanResponse.success());
    }

    @Override
    @GetMapping("/article/{articleId}")
    public ResponseEntity<LeviathanResponse<List<FindByArticleIdCommentResponse>>> getCommentsByArticleId(@PathVariable final Long articleId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemQuestionCommentFacade.getCommentsByArticleId(articleId)));
    }
}
