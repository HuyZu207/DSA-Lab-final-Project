package algorithms;

import model.GridMap;
import model.SearchResult;

public final class AStar {
    public SearchResult search(GridMap grid, int start, int goal) {
        return PrioritySearch.search(grid, start, goal, true);
    }
}

