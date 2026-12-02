package com.example.flashcards;

//display error on import failure with why
public final class DeckImportException extends Exception {
    public enum Reason { TOO_LARGE, NOT_TEXT }

    private final Reason reason;

    public DeckImportException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
