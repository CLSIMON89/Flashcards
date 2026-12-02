package com.example.flashcards;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.Assert.*;

public class DeckTextReaderTest {

    private static ByteArrayInputStream bytes(byte[] b) {
        return new ByteArrayInputStream(b);
    }

    private static byte[] repeat(char c, int n) {
        byte[] b = new byte[n];
        Arrays.fill(b, (byte) c);
        return b;
    }

    private static DeckImportException.Reason failureReason(byte[] b, int max) throws IOException {
        try {
            DeckTextReader.read(bytes(b), max);
        } catch (DeckImportException e) {
            return e.getReason();
        }
        fail("expected DeckImportException");
        return null;
    }

    @Test
    public void readsUtf8() throws Exception {
        String text = "Café\nNaïve\n";
        assertEquals(text, DeckTextReader.read(bytes(text.getBytes(StandardCharsets.UTF_8))));
    }

    @Test
    public void acceptsExactlyMaxBytes() throws Exception {
        assertEquals(10, DeckTextReader.read(bytes(repeat('a', 10)), 10).length());
    }

    @Test
    public void rejectsOneByteOverMax() throws Exception {
        assertEquals(DeckImportException.Reason.TOO_LARGE, failureReason(repeat('a', 11), 10));
    }

    @Test
    public void rejectsInvalidUtf8() throws Exception {
        assertEquals(DeckImportException.Reason.NOT_TEXT,
                failureReason(new byte[]{(byte) 0xC3, (byte) 0x28}, DeckTextReader.MAX_BYTES));
    }

    @Test
    public void rejectsBinaryWithNulBytes() throws Exception {
        assertEquals(DeckImportException.Reason.NOT_TEXT,
                failureReason("Q\u0000A".getBytes(StandardCharsets.UTF_8), DeckTextReader.MAX_BYTES));
    }

    // Play/Edit pass the whole Deck through an Intent; a 500 KB file overflowed the
    // binder buffer on API 28, 250 KB did not. 256 KB keeps a 2x margin.
    @Test
    public void maxBytesIs256KiB() {
        assertEquals(262_144, DeckTextReader.MAX_BYTES);
    }
}
