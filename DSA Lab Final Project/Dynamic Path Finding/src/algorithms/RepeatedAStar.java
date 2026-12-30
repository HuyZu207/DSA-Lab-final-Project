package algorithms;

import model.GridMap;
import model.SearchResult;

/** Each call starts a fresh A* search from the agent's current cell. */
public final class RepeatedAStar {
    private final AStar algorithm = new AStar();

    public SearchResult search(GridMap grid, int agent, int goal) {
        return algorithm.search(grid, agent, goal);
    }
}

