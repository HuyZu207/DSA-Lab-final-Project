package algorithms;

import model.GridMap;
import model.SearchResult;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class BFS {
    public SearchResult search(GridMap grid, int start, int goal) {
        long began = System.nanoTime();
        if (grid.isBlocked(start) || grid.isBlocked(goal)) {
            return new SearchResult(List.of(), List.of(), System.nanoTime() - began);
        }

        int[] parent = new int[grid.size()];
        Arrays.fill(parent, -1);
        ArrayDeque<Integer> frontier = new ArrayDeque<>();
        List<Integer> expanded = new ArrayList<>();
        parent[start] = start;
        frontier.addLast(start);
        while (!frontier.isEmpty()) {
            int cell = frontier.removeFirst();
            expanded.add(cell);
            if (cell == goal) break;
            for (int next : grid.neighbors(cell)) {
                if (!grid.isBlocked(next) && parent[next] == -1) {
                    parent[next] = cell;
                    frontier.addLast(next);
                }
            }
        }
        List<Integer> path = PrioritySearch.pathFromParents(parent, start, goal);
        return new SearchResult(path, expanded, System.nanoTime() - began);
    }
}

