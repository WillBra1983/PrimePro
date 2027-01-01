package com.primeprofast.app;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;

/** Random access to a complete interval TXT. Chunks are internal scroll rows, not pages. */
final class IntervalReportChunks {
    static final int BYTES = 4096;
    private static final int NEWLINE_LOOKAHEAD = 256;

    private IntervalReportChunks() {}

    static long boundary(RandomAccessFile file, long offset) throws IOException {
        long size = file.length();
        if (offset <= 0) return 0;
        if (offset >= size) return size;
        long start = offset - 1;
        file.seek(start);
        // Prefer a physical line break when close; otherwise use the first
        // whitespace, preserving complete primes and UTF-8 characters.
        long firstSpace = -1;
        byte[] buffer = new byte[NEWLINE_LOOKAHEAD];
        int n = file.read(buffer);
        long pos = start;
        for (int i = 0; i < n; i++) {
            int b = buffer[i] & 0xff;
            pos++;
            if (b == '\n') return pos;
            if (firstSpace < 0 && (b == ' ' || b == '\r' || b == '\t')) firstSpace = pos;
        }
        if (firstSpace >= 0) return firstSpace;
        while ((n = file.read(buffer)) > 0) {
            for (int i = 0; i < n; i++) {
                int b = buffer[i] & 0xff;
                pos++;
                if (b == ' ' || b == '\r' || b == '\t' || b == '\n') return pos;
            }
        }
        return size;
    }

    static int count(RandomAccessFile file) throws IOException {
        long size = file.length();
        long rows = Math.max(1, size / BYTES + (size % BYTES == 0 ? 0 : 1));
        if (rows > 1 && boundary(file, (rows - 1) * BYTES) == size) rows--;
        return Math.toIntExact(rows);
    }

    static String read(RandomAccessFile file, int position) throws IOException {
        long start = boundary(file, (long)position * BYTES);
        long end = boundary(file, ((long)position + 1) * BYTES);
        if (end < start) throw new IOException("Invalid interval row");
        byte[] bytes = new byte[Math.toIntExact(end - start)];
        file.seek(start);
        file.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
