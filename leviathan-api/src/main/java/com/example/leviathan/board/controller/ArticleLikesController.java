package com.example.leviathan.board.controller;

import com.example.leviathan.board.facade.ProblemQuestionLikesFacade;
import com.example.leviathan.common.LeviathanResponse;
import com.example.leviathan.common.annotation.LoginId;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class ArticleLikesController implements ArticleLikesApi {

    private final ProblemQuestionLikesFacade problemQuestionLikesFacade;

    @Override
    @PostMapping("/article/likeUp/{articleId}")
    public ResponseEntity<LeviathanResponse<Void>> likeUp(@PathVariable final Long articleId, @LoginId final String memberId) {
        problemQuestionLikesFacade.toggleLike(memberId, articleId);
        return ResponseEntity.ok().body(LeviathanResponse.success());
    }

    @Override
    @GetMapping("article/likeCheck/{articleId}")
    public ResponseEntity<LeviathanResponse<Boolean>> findByArticleIdMemberArticleLike(@PathVariable final Long articleId, @LoginId final String memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemQuestionLikesFacade.isLiked(memberId, articleId)));
    }
}
