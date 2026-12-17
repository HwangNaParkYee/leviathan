package com.example.leviathan.problem.controller;

import com.example.leviathan.common.LeviathanResponse;
import com.example.leviathan.common.annotation.LoginId;
import com.example.leviathan.problem.controller.request.RunProblemRequest;
import com.example.leviathan.problem.controller.request.SaveProblemRequest;
import com.example.leviathan.problem.controller.request.SubmitProblemRequest;
import com.example.leviathan.problem.controller.request.UpdateProblemRequest;
import com.example.leviathan.problem.facade.ProblemFacade;
import com.example.leviathan.problem.facade.response.FindByAllProblemResponse;
import com.example.leviathan.problem.facade.response.FindProblemResponse;
import com.example.leviathan.problem.facade.response.MyProblemResponse;
import com.example.leviathan.problem.facade.response.RunProblemResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class ProblemController implements ProblemApi {

    private final ProblemFacade problemFacade;

    @Override
    @PostMapping("/saveProblem")
    public ResponseEntity<LeviathanResponse<Void>> saveProblem(@RequestBody final SaveProblemRequest dto, @LoginId final Long memberId) {
        problemFacade.saveProblem(memberId, dto);
        return ResponseEntity.ok().body(LeviathanResponse.success());
    }

    @Override
    @GetMapping("/findProblem/{problemId}")
    public ResponseEntity<LeviathanResponse<FindProblemResponse>> findProblem(@PathVariable final Long problemId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemFacade.findProblem(problemId)));
    }

    @Override
    @GetMapping("/public/findByAllProblem")
    public ResponseEntity<LeviathanResponse<List<FindByAllProblemResponse>>> findByAllProblem() {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemFacade.findByAllProblem()));
    }

    @Override
    @PutMapping("/updateProblem")
    public ResponseEntity<LeviathanResponse<Void>> updateProblem(@RequestBody final UpdateProblemRequest dto, @LoginId final Long memberId) {
        problemFacade.updateProblem(memberId, dto);
        return ResponseEntity.ok().body(LeviathanResponse.success());
    }

    @Override
    @PostMapping("/startProblem/{problemId}")
    public ResponseEntity<LeviathanResponse<Void>> startProblem(@PathVariable final Long problemId, @LoginId final Long memberId) {
        problemFacade.startProblem(memberId, problemId);
        return ResponseEntity.ok().body(LeviathanResponse.success());
    }

    @Override
    @DeleteMapping("/stopProblem")
    public ResponseEntity<LeviathanResponse<Void>> stopProblem(@LoginId final Long memberId) {
        problemFacade.stopProblem(memberId);
        return ResponseEntity.ok().body(LeviathanResponse.success());
    }

    @Override
    @PostMapping("/runProblem")
    public ResponseEntity<LeviathanResponse<RunProblemResponse>> runProblem(@RequestBody final RunProblemRequest dto, @LoginId final Long memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemFacade.runProblem(memberId, dto)));
    }

    @Override
    @PostMapping("/submitProblem")
    public ResponseEntity<LeviathanResponse<String>> submitProblem(@RequestBody final SubmitProblemRequest dto, @LoginId final Long memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemFacade.submitProblem(memberId, dto)));
    }

    @Override
    @GetMapping("/findAllProblemIds")
    public ResponseEntity<LeviathanResponse<List<Long>>> getAllProblemIds() {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemFacade.getAllProblemIds()));
    }

    @Override
    @GetMapping("/findMyProblem")
    public ResponseEntity<LeviathanResponse<List<MyProblemResponse>>> getMyProblems(@LoginId final Long memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(problemFacade.getMyProblems(memberId)));
    }
}
