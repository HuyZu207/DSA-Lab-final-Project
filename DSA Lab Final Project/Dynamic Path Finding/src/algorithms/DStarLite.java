package algorithms;

import model.GridMap;
import model.SearchResult;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/** D* Lite for a fixed goal and a moving start, using the basic UpdateVertex rule. */
public final class DStarLite {
    private static final int INFINITY = Integer.MAX_VALUE;

    private record Key(long first, int second) implements Comparable<Key> {
        @Override public int compareTo(Key other) {
            int order = Long.compare(first, other.first);
            return order != 0 ? order : Integer.compare(second, other.second);
        }
    }

    private record Entry(int cell, Key key) {}

    private final GridMap grid;
    private final int goal;
    private final PriorityQueue<Entry> queue = new PriorityQueue<>(Comparator
            .comparing(Entry::key).thenComparingInt(Entry::cell));
    private int start;
    private long keyModifier;
    private int[] g;
    private int[] rhs;
    private Entry[] active;

    public DStarLite(GridMap grid, int goal) {
        this.grid = grid;
        this.goal = goal;
    }

    /** Computes the initial path or plans again without a map change. */
    public SearchResult search(int newStart) {
        return search(newStart, -1);
    }

    /** Repairs the path after the caller changes one cell in the grid. */
    public SearchResult replan(int newStart, int changedCell) {
        return search(newStart, changedCell);
    }

    private SearchResult search(int newStart, int changedCell) {
        long began = System.nanoTime();
        if (g == null) {
            start = newStart;
            g = new int[grid.size()];
            rhs = new int[grid.size()];
            active = new Entry[grid.size()];
            Arrays.fill(g, INFINITY);
            Arrays.fill(rhs, INFINITY);
            rhs[goal] = 0;
            enqueue(goal, key(goal));
        } else {
            // Preserve queued keys as lower bounds when the agent moves.
            keyModifier += grid.manhattan(start, newStart);
            start = newStart;
            if (changedCell >= 0) {
                // Both directions of every incident edge change cost.
                updateVertex(changedCell);
                for (int neighbor : grid.neighbors(changedCell)) updateVertex(neighbor);
            }
        }

        List<Integer> expanded = new ArrayList<>();
        repairShortestPath(expanded);
        List<Integer> path = extractPath();
        return new SearchResult(path, expanded, System.nanoTime() - began);
    }

    private Key key(int cell) {
        int best = Math.min(g[cell], rhs[cell]);
        if (best == INFINITY) return new Key(Long.MAX_VALUE, INFINITY);
        return new Key(best + keyModifier + grid.manhattan(start, cell), best);
    }

    private int costVia(int from, int next) {
        if (grid.isBlocked(from) || grid.isBlocked(next) || g[next] == INFINITY) {
            return INFINITY;
        }
        return g[next] + 1;
    }

    private void updateVertex(int cell) {
        if (cell != goal) {
            int best = INFINITY;
            for (int next : grid.neighbors(cell)) best = Math.min(best, costVia(cell, next));
            rhs[cell] = best;
        }
        // Java's heap has no indexed removal. Invalidate the previous entry by identity.
        active[cell] = null;
        if (g[cell] != rhs[cell]) enqueue(cell, key(cell));
    }

    private void enqueue(int cell, Key key) {
        Entry entry = new Entry(cell, key);
        active[cell] = entry;
        queue.add(entry);
        if (queue.size() > 2L * grid.size()) {
            queue.clear();
            for (Entry live : active) {
                if (live != null) queue.add(live);
            }
        }
    }

    private Entry firstActive() {
        while (!queue.isEmpty()) {
            Entry entry = queue.peek();
            if (active[entry.cell()] == entry) return entry;
            queue.remove();
        }
        return null;
    }

    private void repairShortestPath(List<Integer> expanded) {
        Entry first = firstActive();
        while (first != null && (first.key().compareTo(key(start)) < 0
                || rhs[start] != g[start])) {
            queue.remove();
            int cell = first.cell();
            active[cell] = null;
            Key current = key(cell);
            if (first.key().compareTo(current) < 0) {
                enqueue(cell, current);
            } else {
                expanded.add(cell);
                if (g[cell] > rhs[cell]) {
                    g[cell] = rhs[cell];
                } else {
                    g[cell] = INFINITY;
                    updateVertex(cell);
                }
                for (int predecessor : grid.neighbors(cell)) updateVertex(predecessor);
            }
            first = firstActive();
        }
    }

    private List<Integer> extractPath() {
        if (g[start] == INFINITY || grid.isBlocked(start) || grid.isBlocked(goal)) {
            return List.of();
        }

        List<Integer> path = new ArrayList<>();
        int cell = start;
        path.add(cell);
        while (cell != goal) {
            int bestCost = INFINITY;
            int bestNext = -1;
            for (int next : grid.neighbors(cell)) {
                int candidate = costVia(cell, next);
                if (candidate < bestCost) {
                    bestCost = candidate;
                    bestNext = next;
                }
            }
            if (bestNext < 0 || g[bestNext] >= g[cell]) {
                throw new IllegalStateException("D* Lite path must decrease g at each step");
            }
            cell = bestNext;
            path.add(cell);
        }
        return path;
    }
}

