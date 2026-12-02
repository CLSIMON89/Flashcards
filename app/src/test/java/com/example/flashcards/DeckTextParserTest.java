package com.example.flashcards;

import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.*;

public class DeckTextParserTest {

    private String fixture(String name) throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/" + name)) {
            assertNotNull("missing fixture " + name, in);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    @Test
    public void loremDeckAParses25Cards() throws IOException {
        DeckTextParser.Result r = DeckTextParser.parse("Deck A", fixture("lorem_deck_a.txt"));
        assertTrue(r.isOk());
        assertEquals("Deck A", r.getDeck().getTitle());
        assertEquals(25, r.getDeck().getDeckSize());
        Flashcard first = r.getDeck().getFlashcards().get(0);
        assertEquals("Lorem ipsum dolor sit amet consectetur.", first.getFrontText());
        assertEquals("Adipiscing elit sed do eiusmod tempor.", first.getBackText());
    }

    @Test
    public void loremDeckBParses12Cards() throws IOException {
        DeckTextParser.Result r = DeckTextParser.parse("Deck B", fixture("lorem_deck_b.txt"));
        assertTrue(r.isOk());
        assertEquals(12, r.getDeck().getDeckSize());
        assertEquals("Pellentesque et reprehenderit do sint sint.",
                r.getDeck().getFlashcards().get(0).getFrontText());
    }

    @Test
    public void oneLineBlockIsMissingBack() {
        DeckTextParser.Result r = DeckTextParser.parse("t", "Q1\nA1\n\nQ2\n");
        assertFalse(r.isOk());
        assertNull(r.getDeck());
        assertEquals(Collections.singletonList("Card 2 (line 4): missing back side"), r.getErrors());
    }

    @Test
    public void threeLineBlockReportsCount() {
        DeckTextParser.Result r = DeckTextParser.parse("t", "Q1\nA1\nQ2\nA2\n");
        assertEquals(Collections.singletonList(
                "Card 1 (line 1): 4 lines, expected 2 (missing blank line between cards?)"), r.getErrors());
    }

    @Test
    public void allProblemsAreReported() {
        DeckTextParser.Result r = DeckTextParser.parse("t", "Q1\n\nQ2\nA2\n\nQ3\nA3\nX\n");
        assertEquals(Arrays.asList(
                "Card 1 (line 1): missing back side",
                "Card 3 (line 6): 3 lines, expected 2 (missing blank line between cards?)"), r.getErrors());
    }

    @Test
    public void emptyOrBlankTextHasNoCards() {
        for (String text : new String[]{"", "\n  \n\t\n"}) {
            DeckTextParser.Result r = DeckTextParser.parse("t", text);
            assertFalse(r.isOk());
            assertEquals(Collections.singletonList("No cards found in this file."), r.getErrors());
        }
    }

    @Test
    public void extraBlankLinesIgnored() {
        DeckTextParser.Result r = DeckTextParser.parse("t", "\n\nQ1\nA1\n\n\n\nQ2\nA2\n\n");
        assertTrue(r.isOk());
        assertEquals(2, r.getDeck().getDeckSize());
    }

    @Test
    public void linesAreTrimmed() {
        DeckTextParser.Result r = DeckTextParser.parse("t", "  Q1 \n\tA1\t\n");
        Flashcard card = r.getDeck().getFlashcards().get(0);
        assertEquals("Q1", card.getFrontText());
        assertEquals("A1", card.getBackText());
    }

    @Test
    public void whitespaceOnlyLineSeparatesBlocks() {
        DeckTextParser.Result r = DeckTextParser.parse("t", "Q1\nA1\n   \nQ2\nA2");
        assertTrue(r.isOk());
        assertEquals(2, r.getDeck().getDeckSize());
    }

    @Test
    public void crlfAndBomParseLikeLf() {
        DeckTextParser.Result r = DeckTextParser.parse("t", "﻿Q1\r\nA1\r\n\r\nQ2\r\nA2\r\n");
        assertTrue(r.isOk());
        assertEquals(2, r.getDeck().getDeckSize());
        assertEquals("Q1", r.getDeck().getFlashcards().get(0).getFrontText());
    }

    @Test
    public void titleFromFileName_stripsTxtCaseInsensitive() {
        assertEquals("Spanish", DeckTextParser.titleFromFileName("Spanish.TXT"));
        assertEquals("notes.text", DeckTextParser.titleFromFileName("notes.text.txt"));
        assertEquals("Deck A", DeckTextParser.titleFromFileName("Deck A.txt"));
    }

    @Test
    public void titleFromFileName_fallsBack() {
        assertEquals("Imported Deck", DeckTextParser.titleFromFileName(null));
        assertEquals("Imported Deck", DeckTextParser.titleFromFileName(""));
        assertEquals("Imported Deck", DeckTextParser.titleFromFileName(".txt"));
    }
}
