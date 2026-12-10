package com.example.leviathan._common.service;

public interface ProblemFileStorage {

    void save(final String directory, final String fileName, final String content);

    String read(final String directory, final String fileName);

    void deleteDirectory(final String directory);
}
