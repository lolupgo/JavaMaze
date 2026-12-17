package maze;

import java.io.PrintStream;
import java.util.Arrays;
import java.util.LongSummaryStatistics;
import java.util.stream.LongStream;

/** Runs BFS/DFS comparisons and presents both routes on one maze. */
public final class MazePerformance {
    private static final int WARM_UP_RUNS = 5;
    private static final int MEASURED_RUNS = 30;

    private MazePerformance() {
    }

    public static void compare(Maze maze, PrintStream out) {
        SearchResult bfsResult = MazeSolver.bfs(maze);
        SearchResult dfsResult = MazeSolver.dfs(maze);

        // Warm-up reduces (but does not eliminate) JVM startup/JIT effects.
        for (int i = 0; i < WARM_UP_RUNS; i++) {
            MazeSolver.bfs(maze);
            MazeSolver.dfs(maze);
        }

        long[] bfsTimes = LongStream.range(0, MEASURED_RUNS)
                .map(ignored -> MazeSolver.bfs(maze).getElapsedNanos())
                .toArray();
        long[] dfsTimes = LongStream.range(0, MEASURED_RUNS)
                .map(ignored -> MazeSolver.dfs(maze).getElapsedNanos())
                .toArray();

        LongSummaryStatistics bfsStats = Arrays.stream(bfsTimes).summaryStatistics();
        LongSummaryStatistics dfsStats = Arrays.stream(dfsTimes).summaryStatistics();

        out.println("\n================ BFS vs DFS COMPARISON ================");
        TerminalRenderer.displayComparison(maze, bfsResult.getPath(), dfsResult.getPath(), out);
        out.println();
        out.println("PERFORMANCE SUMMARY  (" + MEASURED_RUNS + " measured runs, "
                + WARM_UP_RUNS + " warm-ups)");
        out.println("+------------+------------+------------+---------------+---------------+---------------+");
        out.printf("| %-10s | %10s | %10s | %13s | %13s | %13s |%n",
                "Algorithm", "Path moves", "Visited", "Avg. time", "Min. time", "Max. time");
        out.println("+------------+------------+------------+---------------+---------------+---------------+");
        printRow("BFS", bfsResult, bfsStats, out);
        printRow("DFS", dfsResult, dfsStats, out);
        out.println("+------------+------------+------------+---------------+---------------+---------------+");

        if (bfsResult.isFound() && dfsResult.isFound()) {
            out.println("Route difference: " + (bfsResult.getPath().equals(dfsResult.getPath())
                    ? "Both searches selected the same route in this maze."
                    : "BFS and DFS selected different routes."));
        } else {
            out.println("Route difference: at least one algorithm could not reach the destination.");
        }
        out.println("BFS guarantees the shortest route. DFS finds a valid route, but not necessarily the shortest.");
        out.println("Timings are approximate and can vary with JVM warm-up and system load.");
        out.flush();
    }

    private static void printRow(String label, SearchResult result,
                                 LongSummaryStatistics stats, PrintStream out) {
        String pathLength = result.isFound() ? Integer.toString(result.getPathLength()) : "No path";
        out.printf("| %-10s | %10s | %10d | %10.3f ms | %10.3f ms | %10.3f ms |%n",
                label, pathLength, result.getVisitedCells(),
                stats.getAverage() / 1_000_000.0,
                stats.getMin() / 1_000_000.0,
                stats.getMax() / 1_000_000.0);
    }
}
