package com.primeprofast.app;

import java.util.ArrayList;

/** Boundaries only; no duplicate copy of a potentially large result. */
final class ResultTextPages {
    static ArrayList<Integer> boundaries(String text) {
        ArrayList<Integer> positions = new ArrayList<>();
        positions.add(0);
        for (int start = 0; start < text.length();) {
            int end = start + Math.min(24000, text.length() - start);
            if (end < text.length() && Character.isHighSurrogate(text.charAt(end - 1))) end--;
            positions.add(end);
            start = end;
        }
        if (positions.size() == 1) positions.add(0);
        return positions;
    }
}
