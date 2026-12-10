package com.example.leviathan.problem.controller;

import com.example.leviathan.common.LeviathanResponse;
import com.example.leviathan.common.annotation.LoginId;
import com.example.leviathan.problem.controller.request.UserPromptRequest;
import com.example.leviathan.problem.facade.PromptFacade;
import com.example.leviathan.problem.facade.response.ProblemGenerationConfirmResponse;
import com.example.leviathan.problem.facade.response.ProblemGenerationStatusResponse;
import com.example.leviathan.problem.facade.response.ProblemGenerationTaskResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class PromptController implements PromptApi {

    private final PromptFacade promptFacade;

    @Override
    @PostMapping("/savePromptProblem")
    public ResponseEntity<LeviathanResponse<ProblemGenerationTaskResponse>> savePromptProblem(@RequestBody final UserPromptRequest dto, @LoginId final Long memberId) {
        return ResponseEntity.accepted().body(LeviathanResponse.success(promptFacade.requestProblemGeneration(dto, memberId)));
    }

    @Override
    @GetMapping("/problem-generations/{taskId}")
    public ResponseEntity<LeviathanResponse<ProblemGenerationStatusResponse>> getProblemGeneration(@PathVariable final String taskId, @LoginId final Long memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(promptFacade.getProblemGeneration(taskId, memberId)));
    }

    @Override
    @PostMapping("/problem-generations/{taskId}/confirm")
    public ResponseEntity<LeviathanResponse<ProblemGenerationConfirmResponse>> confirmProblemGeneration(@PathVariable final String taskId, @LoginId final Long memberId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(LeviathanResponse.success(promptFacade.confirmProblemGeneration(taskId, memberId)));
    }

    @Override
    @DeleteMapping("/problem-generations/{taskId}")
    public ResponseEntity<LeviathanResponse<Void>> discardProblemGeneration(@PathVariable final String taskId, @LoginId final Long memberId) {
        promptFacade.discardProblemGeneration(taskId, memberId);
        return ResponseEntity.ok().body(LeviathanResponse.success(null));
    }
}
