package maze;

/** Represents one position in the maze using zero-based row and column indexes. */
public record Cell(int row, int col) {
    public int manhattanDistance(Cell other) {
        return Math.abs(row - other.row) + Math.abs(col - other.col);
    }
}
