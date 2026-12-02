package com.example.flashcards;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

/**
 * Reads an import file into a String: rejects files over MAX_BYTES (without
 * buffering past the limit) and anything that isn't valid UTF-8 text.
 * The caller owns and closes the stream.
 */
public final class DeckTextReader {
    public static final int MAX_BYTES = 1_048_576;

    private DeckTextReader() {}

    public static String read(InputStream in) throws IOException, DeckImportException {
        return read(in, MAX_BYTES);
    }

    static String read(InputStream in, int maxBytes) throws IOException, DeckImportException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int total = 0;
        int n;
        while ((n = in.read(buf)) != -1) {
            total += n;
            if (total > maxBytes) {
                throw new DeckImportException(DeckImportException.Reason.TOO_LARGE);
            }
            out.write(buf, 0, n);
        }

        CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        String text;
        try {
            text = decoder.decode(ByteBuffer.wrap(out.toByteArray())).toString();
        } catch (CharacterCodingException e) {
            throw new DeckImportException(DeckImportException.Reason.NOT_TEXT);
        }
        // UTF-8 decodes NUL fine, but a NUL means a binary file
        if (text.indexOf('\u0000') >= 0) {
            throw new DeckImportException(DeckImportException.Reason.NOT_TEXT);
        }
        return text;
    }
}
