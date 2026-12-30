package model;

import java.util.List;

/** Paths include both endpoints. Expansion events may repeat a cell in D* Lite. */
public record SearchResult(List<Integer> path, List<Integer> expanded, long elapsedNanos) {
    public SearchResult {
        path = List.copyOf(path);
        expanded = List.copyOf(expanded);
    }

    public boolean found() { return !path.isEmpty(); }
    public int pathLength() { return found() ? path.size() - 1 : -1; }
    public double elapsedMillis() { return elapsedNanos / 1_000_000.0; }
}

