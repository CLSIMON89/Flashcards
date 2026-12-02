package com.example.flashcards;

/** Why a file couldn't be read as deck text. The UI maps each reason to a message. */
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
