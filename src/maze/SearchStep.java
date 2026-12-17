package maze;

import java.util.List;

/** One recorded search event used to replay the real BFS/DFS exploration. */
public record SearchStep(
        Cell current,
        List<Cell> newlyDiscovered,
        int visitedCount,
        int frontierSize) {

    public SearchStep {
        newlyDiscovered = List.copyOf(newlyDiscovered);
        if (visitedCount < 0 || frontierSize < 0) {
            throw new IllegalArgumentException("Search counters cannot be negative.");
        }
    }

    /** Convenience constructor retained for simple callers and tests. */
    public SearchStep(Cell current, List<Cell> newlyDiscovered, int visitedCount) {
        this(current, newlyDiscovered, visitedCount, 0);
    }
}
