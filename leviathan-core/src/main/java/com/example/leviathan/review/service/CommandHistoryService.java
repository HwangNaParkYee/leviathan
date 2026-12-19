package com.example.leviathan.review.service;

import com.example.leviathan._common.service.ProblemExecutionService;
import com.example.leviathan._common.service.ProblemFileStorage;
import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.review.db.entity.Review;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CommandHistoryService {

    private static final String DIRECTORY_FORMAT = "submissions/%s/";
    private static final String FILE_NAME = "history.txt";

    private final ProblemExecutionService problemExecutionService;
    private final ProblemFileStorage problemFileStorage;

    public String store(final Member member) {
        try {
            String history = problemExecutionService.findCommandHistory(member.getId());
            if (history == null) {
                return null;
            }

            String directory = DIRECTORY_FORMAT.formatted(UUID.randomUUID());
            problemFileStorage.save(directory, FILE_NAME, history);
            return directory;
        } catch (RuntimeException e) {
            log.warn("명령어 기록을 저장하지 못했습니다. memberId={}", member.getId(), e);
            return null;
        }
    }

    public String read(final Review review) {
        if (!review.hasCommandHistory()) {
            return review.getAnswer();
        }

        try {
            return problemFileStorage.read(review.getCommandHistoryPath(), FILE_NAME);
        } catch (RuntimeException e) {
            log.warn("명령어 기록을 읽지 못했습니다. reviewId={}", review.getId(), e);
            return null;
        }
    }
}
