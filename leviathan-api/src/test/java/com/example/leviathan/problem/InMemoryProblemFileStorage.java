package com.example.leviathan.problem;

import com.example.leviathan._common.service.ProblemFileStorage;
import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

class InMemoryProblemFileStorage implements ProblemFileStorage {

    private static final String DELIMITER = "/";

    private final Map<String, String> files = new ConcurrentHashMap<>();

    @Override
    public void save(final String directory, final String fileName, final String content) {
        files.put(directory + fileName, content);
    }

    @Override
    public String read(final String directory, final String fileName) {
        String content = files.get(directory + fileName);
        if (content == null) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_FILE_STORAGE_FAILED);
        }
        return content;
    }

    @Override
    public void deleteDirectory(final String directory) {
        files.keySet().removeIf(key -> key.startsWith(directory));
    }

    @Override
    public List<String> listDirectories(final String directory) {
        return files.keySet().stream()
                .filter(key -> key.startsWith(directory))
                .map(key -> key.substring(directory.length()))
                .filter(rest -> rest.contains(DELIMITER))
                .map(rest -> rest.substring(0, rest.indexOf(DELIMITER)))
                .distinct()
                .toList();
    }
}
