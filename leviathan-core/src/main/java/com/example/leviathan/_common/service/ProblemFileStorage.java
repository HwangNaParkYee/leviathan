package com.example.leviathan._common.service;

import java.util.List;

public interface ProblemFileStorage {

    void save(final String directory, final String fileName, final String content);

    String read(final String directory, final String fileName);

    void deleteDirectory(final String directory);

    List<String> listDirectories(final String directory);
}
