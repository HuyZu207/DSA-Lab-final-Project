package algorithms;

import model.GridMap;
import model.SearchResult;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/** Shared graph search for Dijkstra (h = 0) and A* (h = Manhattan). */
final class PrioritySearch {
    private record Entry(int cell, int distance, int priority) {}

    static SearchResult search(GridMap grid, int start, int goal, boolean useHeuristic) {
        long began = System.nanoTime();
        if (grid.isBlocked(start) || grid.isBlocked(goal)) {
            return new SearchResult(List.of(), List.of(), System.nanoTime() - began);
        }

        int[] distances = new int[grid.size()];
        int[] parent = new int[grid.size()];
        Arrays.fill(distances, Integer.MAX_VALUE);
        Arrays.fill(parent, -1);
        List<Integer> expanded = new ArrayList<>();
        // When f ties, prefer the cell farther from the start.
        PriorityQueue<Entry> frontier = new PriorityQueue<>(Comparator
                .comparingInt(Entry::priority)
                .thenComparingInt(entry -> -entry.distance())
                .thenComparingInt(Entry::cell));
        distances[start] = 0;
        parent[start] = start;
        frontier.add(new Entry(start, 0, useHeuristic ? grid.manhattan(start, goal) : 0));

        while (!frontier.isEmpty()) {
            Entry entry = frontier.remove();
            int cell = entry.cell();
            if (entry.distance() != distances[cell]) continue;
            expanded.add(cell);
            if (cell == goal) break;
            for (int next : grid.neighbors(cell)) {
                int distance = entry.distance() + 1;
                if (!grid.isBlocked(next) && distance < distances[next]) {
                    distances[next] = distance;
                    parent[next] = cell;
                    int heuristic = useHeuristic ? grid.manhattan(next, goal) : 0;
                    frontier.add(new Entry(next, distance, distance + heuristic));
                }
            }
        }
        List<Integer> path = pathFromParents(parent, start, goal);
        return new SearchResult(path, expanded, System.nanoTime() - began);
    }

    static List<Integer> pathFromParents(int[] parent, int start, int goal) {
        if (parent[goal] == -1) return List.of();
        List<Integer> path = new ArrayList<>();
        for (int cell = goal; cell != start; cell = parent[cell]) {
            path.add(cell);
        }
        path.add(start);
        Collections.reverse(path);
        return path;
    }
}

