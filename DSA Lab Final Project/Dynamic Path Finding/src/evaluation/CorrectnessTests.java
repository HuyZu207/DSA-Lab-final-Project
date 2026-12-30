package evaluation;

import algorithms.AStar;
import algorithms.BFS;
import algorithms.Dijkstra;
import algorithms.DStarLite;
import algorithms.RepeatedAStar;
import model.Algorithm;
import model.GridMap;
import model.SearchResult;
import simulation.SimulationEngine;
import java.util.List;
import java.util.Random;

/** Run with Main --test. Checks are active without JVM assertion flags. */
public final class CorrectnessTests {
    private int staticComparisons;
    private int dynamicComparisons;

    public static void run() {
        CorrectnessTests tests = new CorrectnessTests();
        tests.staticCases();
        tests.dynamicCases();
        tests.agentCases();
        tests.randomizedChanges();
        System.out.printf("Passed: %d known-length searches, %d D* Lite / fresh A* comparisons, "
                        + "and movement checks for all %d algorithms.%n",
                tests.staticComparisons, tests.dynamicComparisons, Algorithm.values().length);
    }

    private void staticCases() {
        GridMap grid = new GridMap(4, 6);
        knownLength(grid, 0, 0, 0, "same start and goal");
        knownLength(grid, 0, 23, 8, "rectangular empty grid with multiple optimal paths");
        for (int row = 0; row < grid.rows(); row++) grid.setBlocked(grid.cell(row, 2), true);
        knownLength(grid, 0, 23, -1, "separated endpoints");
        grid.setBlocked(grid.cell(3, 2), false);
        knownLength(grid, 0, 5, 11, "detour through a single gap");
        grid.setBlocked(5, true);
        knownLength(grid, 0, 5, -1, "blocked goal");
        grid.setBlocked(0, true);
        knownLength(grid, 0, 0, -1, "blocked start equals goal");
        knownLength(new GridMap(1, 6), 0, 5, 5, "single row");
        knownLength(new GridMap(6, 1), 0, 5, 5, "single column");
        knownLength(new GridMap(1, 1), 0, 0, 0, "single cell");
    }

    private void knownLength(GridMap grid, int start, int goal, int length, String context) {
        List<SearchResult> results = List.of(new BFS().search(grid, start, goal),
                new Dijkstra().search(grid, start, goal), new AStar().search(grid, start, goal),
                new RepeatedAStar().search(grid, start, goal), new DStarLite(grid, goal).search(start));
        for (SearchResult result : results) {
            verify(grid, start, goal, length, result, context);
            staticComparisons++;
        }
    }

    private void dynamicCases() {
        GridMap grid = new GridMap(5, 7);
        int agent = 0;
        int goal = 6;
        DStarLite planner = new DStarLite(grid, goal);
        SearchResult result = planner.search(agent);
        compare(grid, agent, goal, result, "initial D* Lite plan");
        agent = result.path().get(1);

        int next = result.path().get(2);
        grid.setBlocked(next, true);
        compare(grid, agent, goal, planner.replan(agent, next), "blocked next step");
        for (int row = 1; row < grid.rows(); row++) {
            int cell = grid.cell(row, 2);
            grid.setBlocked(cell, true);
            compare(grid, agent, goal, planner.replan(agent, cell), "building a complete barrier");
        }
        grid.setBlocked(next, false);
        result = planner.replan(agent, next);
        compare(grid, agent, goal, result, "removed wall restores a path");
        check(result.pathLength() == 5, "removing wall must restore the shortcut");

        grid.setBlocked(goal, true);
        compare(grid, agent, goal, planner.replan(agent, goal), "closing goal");
        grid.setBlocked(goal, false);
        compare(grid, agent, goal, planner.replan(agent, goal), "reopening goal");
        grid.setBlocked(agent, true);
        compare(grid, agent, goal, planner.replan(agent, agent), "closing start");
        grid.setBlocked(agent, false);
        compare(grid, agent, goal, planner.replan(agent, agent), "reopening start");
        compare(grid, 0, goal, planner.search(0), "moving backwards without an edit");
        compare(grid, goal, goal, planner.search(goal), "moving the start to the goal");
    }

    private void agentCases() {
        for (Algorithm algorithm : Algorithm.values()) {
            GridMap grid = new GridMap(1, 6);
            SimulationEngine simulation = new SimulationEngine(grid);
            simulation.setAlgorithm(algorithm);
            simulation.run();
            check(simulation.step() && simulation.agent() == 1, "agent should take the first step");
            check(!simulation.setObstacle(1, true), "agent cell must be protected");
            check(simulation.setObstacle(2, true), "placing wall ahead must succeed");
            check(!simulation.result().found() && !simulation.step() && simulation.agent() == 1,
                    "agent must wait when the route is blocked");
            check(!simulation.setObstacle(2, true), "same obstacle state must not count twice");
            check(simulation.setObstacle(2, false) && simulation.result().found(),
                    "agent must receive a path when the wall is removed");
            check(simulation.replans() == 2 && simulation.replanNanos() > 0,
                    "replanning metrics must track the two edits");
            int steps = 0;
            while (steps < grid.size() && simulation.step()) {
                check(!grid.isBlocked(simulation.agent()), "agent must stay on free cells");
                steps++;
            }
            check(steps == 4 && simulation.agent() == simulation.goal(), "agent should reach goal");
            simulation.setObstacle(3, true);
            simulation.reset();
            check(grid.isBlocked(3) && simulation.agent() == simulation.start()
                    && simulation.result() == null && simulation.replans() == 0, "reset must preserve map");
            simulation.clearMap();
            check(!grid.isBlocked(3), "clear map must remove obstacles");
        }
    }

    private void randomizedChanges() {
        for (int seed = 0; seed < 40; seed++) {
            Random random = new Random(seed);
            GridMap grid = new GridMap(8 + seed % 7, 9 + seed % 11);
            int goal = grid.size() - 1;
            int start = 0;
            for (int cell = 1; cell < goal; cell++) {
                grid.setBlocked(cell, random.nextDouble() < 0.24);
            }
            DStarLite planner = new DStarLite(grid, goal);
            SearchResult result = planner.search(start);
            compare(grid, start, goal, result, "random initial map, seed " + seed);
            for (int step = 0; step < 150; step++) {
                if (result.pathLength() > 0 && random.nextBoolean()) {
                    start = result.path().get(1);
                } else if (start == goal) {
                    do {
                        start = random.nextInt(grid.size());
                    } while (grid.isBlocked(start));
                }
                int changed;
                do {
                    changed = random.nextInt(grid.size());
                } while (changed == start || changed == goal);
                grid.setBlocked(changed, !grid.isBlocked(changed));
                result = planner.replan(start, changed);
                compare(grid, start, goal, result, "seed " + seed + ", edit " + step);
            }
        }
    }

    private void compare(GridMap grid, int start, int goal, SearchResult actual, String context) {
        int expected = new AStar().search(grid, start, goal).pathLength();
        verify(grid, start, goal, expected, actual, context);
        dynamicComparisons++;
    }

    private static void verify(GridMap grid, int start, int goal, int length,
                               SearchResult result, String context) {
        check(result.pathLength() == length,
                context + ": expected length " + length + ", got " + result.pathLength());
        if (!result.found()) return;
        List<Integer> path = result.path();
        check(path.get(0) == start && path.get(path.size() - 1) == goal, context + ": endpoints");
        for (int index = 0; index < path.size(); index++) {
            int cell = path.get(index);
            check(cell >= 0 && cell < grid.size() && !grid.isBlocked(cell), context + ": blocked or invalid cell");
            check(index == 0 || grid.manhattan(path.get(index - 1), cell) == 1,
                    context + ": invalid move");
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}

