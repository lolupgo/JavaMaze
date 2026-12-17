package maze;

/** Maze-generation strategies available in the application. */
public enum MazeGenerationAlgorithm {
    RECURSIVE_BACKTRACKING("Recursive Backtracking"),
    RANDOMIZED_PRIM("Randomized Prim's Algorithm");

    private final String displayName;

    MazeGenerationAlgorithm(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
