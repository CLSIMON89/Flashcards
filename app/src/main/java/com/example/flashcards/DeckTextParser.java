package com.example.flashcards;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Turns plain text into a Deck. Format: each card is two lines (front, then back),
 * and cards are separated by one or more blank lines. Plain Java so it can be
 * unit-tested without a device.
 */
public final class DeckTextParser {
    public static final String FALLBACK_TITLE = "Imported Deck";

    private DeckTextParser() {}

    public static final class Result {
        private final Deck deck;
        private final List<String> errors;

        private Result(Deck deck, List<String> errors) {
            this.deck = deck;
            this.errors = Collections.unmodifiableList(errors);
        }

        public boolean isOk() {
            return deck != null;
        }

        // null unless isOk()
        public Deck getDeck() {
            return deck;
        }

        // empty when isOk(), never null
        public List<String> getErrors() {
            return errors;
        }
    }

    public static Result parse(String title, String text) {
        if (text.startsWith("﻿")) {
            text = text.substring(1);
        }
        String[] lines = text.split("\r?\n", -1);

        ArrayList<Flashcard> cards = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        List<String> block = new ArrayList<>();
        int blockStartLine = 0;
        int cardNumber = 0;

        // one extra pass with a blank line closes the final block
        for (int i = 0; i <= lines.length; i++) {
            String line = i < lines.length ? lines[i].trim() : "";
            if (!line.isEmpty()) {
                if (block.isEmpty()) {
                    blockStartLine = i + 1;
                }
                block.add(line);
                continue;
            }
            if (block.isEmpty()) {
                continue;
            }
            cardNumber++;
            if (block.size() == 2) {
                cards.add(new Flashcard(block.get(0), block.get(1)));
            } else if (block.size() == 1) {
                errors.add(String.format("Card %1$d (line %2$d): missing back side",
                        cardNumber, blockStartLine));
            } else {
                errors.add(String.format(
                        "Card %1$d (line %2$d): %3$d lines, expected 2 (missing blank line between cards?)",
                        cardNumber, blockStartLine, block.size()));
            }
            block.clear();
        }

        if (cardNumber == 0) {
            errors.add("No cards found in this file.");
        }
        if (!errors.isEmpty()) {
            return new Result(null, errors);
        }
        return new Result(new Deck(title, cards), new ArrayList<String>());
    }

    public static String titleFromFileName(String displayName) {
        if (displayName == null) {
            return FALLBACK_TITLE;
        }
        String name = displayName.trim();
        if (name.toLowerCase(Locale.ROOT).endsWith(".txt")) {
            name = name.substring(0, name.length() - 4).trim();
        }
        return name.isEmpty() ? FALLBACK_TITLE : name;
    }
}
