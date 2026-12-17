package maze;

import java.util.List;

/** Immutable result, metrics, and trace from one maze-search run. */
public final class SearchResult {
    private final List<Cell> path;
    private final int visitedCells;
    private final long elapsedNanos;
    private final List<SearchStep> steps;

    public SearchResult(List<Cell> path, int visitedCells, long elapsedNanos, List<SearchStep> steps) {
        this.path = List.copyOf(path);
        this.visitedCells = visitedCells;
        this.elapsedNanos = elapsedNanos;
        this.steps = List.copyOf(steps);
    }

    public boolean isFound() {
        return !path.isEmpty();
    }

    public List<Cell> getPath() {
        return path;
    }

    public int getVisitedCells() {
        return visitedCells;
    }

    public long getElapsedNanos() {
        return elapsedNanos;
    }

    /** Ordered expansion events used by the terminal animation. */
    public List<SearchStep> getSteps() {
        return steps;
    }

    /** Path length is measured in moves/edges, so the starting cell is not counted. */
    public int getPathLength() {
        return isFound() ? path.size() - 1 : -1;
    }
}
