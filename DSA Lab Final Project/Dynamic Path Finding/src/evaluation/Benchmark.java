package evaluation;

import algorithms.AStar;
import algorithms.BFS;
import algorithms.Dijkstra;
import algorithms.DStarLite;
import algorithms.RepeatedAStar;
import model.Algorithm;
import model.GridMap;
import model.SearchResult;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

public final class Benchmark {
    private static final int[] SIZES = {30, 50, 100, 200};
    private static final long BASE_SEED = 20261225L;
    private static final int TRIALS = 3;
    private static final int CHANGES = 8;
    private static final String HEADER = "size,scenario,seed,trial,algorithm,phase,step,"
            + "agent_row,agent_col,changed_row,changed_col,blocked_after,execution_ms,"
            + "expanded_nodes,path_length,replanning_count,total_replanning_ms";

    private record Change(int agent, int cell, boolean blocked) {}

    private static final class Csv {
        private final BufferedWriter writer;
        private int count;

        private Csv(BufferedWriter writer) {
            this.writer = writer;
        }

        private void row(GridMap grid, String scenario, long seed, int trial, Algorithm algorithm,
                         int start, Change change, SearchResult result, int replans, long totalNanos)
                throws IOException {
            if (writer == null) return;
            boolean initial = change == null;
            writer.write(String.format(Locale.ROOT,
                    "%d,%s,%d,%d,%s,%s,%d,%d,%d,%s,%s,%s,%.6f,%d,%d,%d,%.6f%n",
                    grid.rows(), scenario, seed, trial, algorithm, initial ? "initial" : "replan",
                    replans, grid.row(start), grid.column(start),
                    initial ? "" : grid.row(change.cell()), initial ? "" : grid.column(change.cell()),
                    initial ? "" : change.blocked(), result.elapsedMillis(), result.expanded().size(),
                    result.pathLength(), replans, totalNanos / 1_000_000.0));
            count++;
        }
    }

    public static void run(Path output) throws IOException {
        runTrial(new Csv(null), 0); // Full warm-up before recording.
        Files.createDirectories(output.toAbsolutePath().getParent());
        int rows;
        try (BufferedWriter writer = Files.newBufferedWriter(output)) {
            writer.write(HEADER);
            writer.newLine();
            Csv csv = new Csv(writer);
            for (int trial = 1; trial <= TRIALS; trial++) runTrial(csv, trial);
            rows = csv.count;
        }
        System.out.printf("Wrote %d benchmark rows to %s%n", rows, output.toAbsolutePath());
    }

    private static void runTrial(Csv csv, int trial) throws IOException {
        for (int size : SIZES) {
            long seed = BASE_SEED + size;
            for (String scenario : List.of("empty", "random_obstacles", "maze", "no_path")) {
                GridMap grid = staticGrid(size, scenario, seed);
                int goal = grid.size() - 1;
                // Rotate execution order across trials to reduce order bias.
                Algorithm[] algorithms = {Algorithm.BFS, Algorithm.DIJKSTRA, Algorithm.A_STAR};
                for (int offset = 0; offset < algorithms.length; offset++) {
                    Algorithm algorithm = algorithms[(trial + offset) % algorithms.length];
                    SearchResult result = switch (algorithm) {
                        case BFS -> new BFS().search(grid, 0, goal);
                        case DIJKSTRA -> new Dijkstra().search(grid, 0, goal);
                        case A_STAR -> new AStar().search(grid, 0, goal);
                        default -> throw new IllegalStateException("Unexpected static algorithm");
                    };
                    csv.row(grid, scenario, seed, trial, algorithm, 0, null, result, 0, 0);
                }
            }
            dynamicScenario(csv, size, seed, trial, true);
            dynamicScenario(csv, size, seed, trial, false);
        }
    }

    private static GridMap staticGrid(int size, String scenario, long seed) {
        GridMap grid = new GridMap(size, size);
        switch (scenario) {
            case "random_obstacles" -> {
                Random random = new Random(seed);
                for (int cell = 1; cell < grid.size() - 1; cell++) {
                    grid.setBlocked(cell, random.nextDouble() < 0.25);
                }
            }
            case "maze" -> {
                int gap = size - 1;
                for (int column = 3; column < size - 1; column += 4) {
                    for (int row = 0; row < size; row++) {
                        grid.setBlocked(grid.cell(row, column), row != gap);
                    }
                    gap = size - 1 - gap;
                }
            }
            case "no_path" -> {
                for (int row = 0; row < size; row++) {
                    grid.setBlocked(grid.cell(row, size / 2), true);
                }
            }
            case "empty" -> { }
            default -> throw new IllegalArgumentException("Unknown scenario: " + scenario);
        }
        return grid;
    }

    private static void dynamicScenario(Csv csv, int size, long seed, int trial, boolean addition)
            throws IOException {
        String scenario = addition ? "dynamic_addition" : "dynamic_removal";
        GridMap initial = new GridMap(size, size);
        int middle = size / 2;
        for (int row = 0; row < size - 1; row++) {
            initial.setBlocked(initial.cell(row, middle), row != 0 || !addition);
        }
        // The first edit closes or opens the direct route across the top row.
        List<Change> changes = new ArrayList<>();
        changes.add(new Change(initial.cell(0, 1), initial.cell(0, middle), addition));
        Random random = new Random(seed);
        Set<Integer> used = new HashSet<>();
        for (int step = 2; step <= CHANGES; step++) {
            int cell;
            do {
                int row = 1 + random.nextInt(size - 2);
                int column = random.nextInt(size);
                cell = initial.cell(row, column);
            } while (initial.column(cell) == middle || !used.add(cell));
            initial.setBlocked(cell, !addition);
            // Both planners receive the same sequence of adjacent agent positions.
            changes.add(new Change(initial.cell(0, step), cell, addition));
        }

        Algorithm first = trial % 2 == 0 ? Algorithm.REPEATED_A_STAR : Algorithm.D_STAR_LITE;
        Algorithm second = first == Algorithm.D_STAR_LITE ? Algorithm.REPEATED_A_STAR : Algorithm.D_STAR_LITE;
        runChanges(csv, initial.copy(), changes, scenario, seed, trial, first);
        runChanges(csv, initial.copy(), changes, scenario, seed, trial, second);
    }

    private static void runChanges(Csv csv, GridMap grid, List<Change> changes, String scenario,
                                   long seed, int trial, Algorithm algorithm) throws IOException {
        int goal = grid.cell(0, grid.columns() - 1);
        DStarLite incremental = algorithm == Algorithm.D_STAR_LITE ? new DStarLite(grid, goal) : null;
        RepeatedAStar repeated = new RepeatedAStar();
        SearchResult initial = incremental == null ? repeated.search(grid, 0, goal) : incremental.search(0);
        csv.row(grid, scenario, seed, trial, algorithm, 0, null, initial, 0, 0);

        long totalNanos = 0;
        int step = 0;
        for (Change change : changes) {
            grid.setBlocked(change.cell(), change.blocked());
            SearchResult result = incremental == null ? repeated.search(grid, change.agent(), goal)
                    : incremental.replan(change.agent(), change.cell());
            totalNanos += result.elapsedNanos();
            csv.row(grid, scenario, seed, trial, algorithm, change.agent(), change, result, ++step, totalNanos);
        }
    }
}

