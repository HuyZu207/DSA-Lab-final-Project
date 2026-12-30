package simulation;

import algorithms.AStar;
import algorithms.BFS;
import algorithms.Dijkstra;
import algorithms.DStarLite;
import algorithms.RepeatedAStar;
import model.Algorithm;
import model.GridMap;
import model.SearchResult;
import java.util.List;
import java.util.Random;

/** Owns the agent, the current plan, and the edits fed to its planner. */
public final class SimulationEngine {
    private final GridMap grid;
    private Algorithm algorithm = Algorithm.A_STAR;
    private int start;
    private int goal;
    private int agent;
    private int pathIndex;
    private SearchResult result;
    private DStarLite incrementalPlanner;
    private int replans;
    private long replanNanos;

    public SimulationEngine(GridMap grid) {
        this.grid = grid;
        goal = grid.size() - 1;
        reset();
    }

    public int start() { return start; }
    public int goal() { return goal; }
    public int agent() { return agent; }
    public Algorithm algorithm() { return algorithm; }
    public SearchResult result() { return result; }
    public int replans() { return replans; }
    public long replanNanos() { return replanNanos; }

    public void setAlgorithm(Algorithm value) {
        algorithm = value;
        reset();
    }

    public void setStart(int cell) {
        grid.setBlocked(cell, false);
        start = cell;
        reset();
    }

    public void setGoal(int cell) {
        grid.setBlocked(cell, false);
        goal = cell;
        reset();
    }

    public void reset() {
        agent = start;
        pathIndex = 0;
        result = null;
        incrementalPlanner = null;
        replans = 0;
        replanNanos = 0;
    }

    public void clearMap() {
        grid.clear();
        reset();
    }

    public void randomize(Random random, double density) {
        for (int cell = 0; cell < grid.size(); cell++) {
            grid.setBlocked(cell, cell != start && cell != goal && random.nextDouble() < density);
        }
        reset();
    }

    public boolean setObstacle(int cell, boolean blocked) {
        if (cell == start || cell == goal || cell == agent || grid.isBlocked(cell) == blocked) {
            return false;
        }
        grid.setBlocked(cell, blocked);
        if (result != null) {
            result = plan(cell);
            pathIndex = 0;
            replans++;
            replanNanos += result.elapsedNanos();
        }
        return true;
    }

    public SearchResult run() {
        reset();
        result = plan(-1);
        return result;
    }

    private SearchResult plan(int changedCell) {
        return switch (algorithm) {
            case BFS -> new BFS().search(grid, agent, goal);
            case DIJKSTRA -> new Dijkstra().search(grid, agent, goal);
            case A_STAR -> new AStar().search(grid, agent, goal);
            case REPEATED_A_STAR -> new RepeatedAStar().search(grid, agent, goal);
            case D_STAR_LITE -> {
                if (incrementalPlanner == null) incrementalPlanner = new DStarLite(grid, goal);
                yield changedCell < 0 ? incrementalPlanner.search(agent)
                        : incrementalPlanner.replan(agent, changedCell);
            }
        };
    }

    public boolean canStep() {
        return result != null && pathIndex + 1 < result.path().size();
    }

    public boolean step() {
        if (!canStep()) return false;
        int next = result.path().get(pathIndex + 1);
        if (grid.isBlocked(next)) return false;
        agent = next;
        pathIndex++;
        return true;
    }

    public List<Integer> remainingPath() {
        return result == null ? List.of() : result.path().subList(pathIndex, result.path().size());
    }
}

