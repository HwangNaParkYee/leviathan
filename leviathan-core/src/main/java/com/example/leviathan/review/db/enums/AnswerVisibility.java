package com.example.leviathan.review.db.enums;

public enum AnswerVisibility {
    PUBLIC,
    PUBLIC_IF_CORRECT,
    PRIVATE;

    public boolean allows(final boolean correct) {
        return this == PUBLIC || (this == PUBLIC_IF_CORRECT && correct);
    }
}
