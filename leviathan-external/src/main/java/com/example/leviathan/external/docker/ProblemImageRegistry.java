package com.example.leviathan.external.docker;

public interface ProblemImageRegistry {

    void push(final String imageName);

    void pull(final String imageName);

    void promote(final String draftImageName, final String imageName);

    void delete(final String imageName);
}
