package maze;

import java.util.List;
import java.util.Objects;

/** Stores a maze as a two-dimensional character array. */
public final class Maze {
    public static final char WALL = '#';
    public static final char OPEN = ' ';
    public static final char START = 'S';
    public static final char GOAL = 'E';

    private final char[][] cells;
    private final Cell start;
    private final Cell goal;

    public Maze(char[][] source, Cell start, Cell goal) {
        Objects.requireNonNull(source, "Maze grid cannot be null");
        this.start = Objects.requireNonNull(start, "Start position cannot be null");
        this.goal = Objects.requireNonNull(goal, "Destination cannot be null");

        if (source.length < 3 || source[0] == null || source[0].length < 3) {
            throw new IllegalArgumentException("Maze must be at least 3 rows by 3 columns.");
        }

        int width = source[0].length;
        cells = new char[source.length][width];
        for (int r = 0; r < source.length; r++) {
            if (source[r] == null || source[r].length != width) {
                throw new IllegalArgumentException("Maze rows must all have the same length.");
            }
            cells[r] = source[r].clone();
            for (int c = 0; c < width; c++) {
                char value = cells[r][c];
                if (value != WALL && value != OPEN && value != START && value != GOAL) {
                    throw new IllegalArgumentException("Unsupported maze character: '" + value + "'");
                }
                // Normalize old start/goal markers before applying the supplied positions.
                if (value == START || value == GOAL) {
                    cells[r][c] = OPEN;
                }
            }
        }

        if (!isInside(start) || !isInside(goal)) {
            throw new IllegalArgumentException("Start and destination must be inside the maze.");
        }
        if (start.equals(goal)) {
            throw new IllegalArgumentException("Start and destination must be different.");
        }
        if (cells[start.row()][start.col()] == WALL || cells[goal.row()][goal.col()] == WALL) {
            throw new IllegalArgumentException("Start and destination must be on open cells.");
        }
        cells[start.row()][start.col()] = START;
        cells[goal.row()][goal.col()] = GOAL;
    }

    public int getRows() {
        return cells.length;
    }

    public int getCols() {
        return cells[0].length;
    }

    public Cell getStart() {
        return start;
    }

    public Cell getGoal() {
        return goal;
    }

    public boolean isInside(Cell cell) {
        return cell != null
                && cell.row() >= 0 && cell.row() < getRows()
                && cell.col() >= 0 && cell.col() < getCols();
    }

    public boolean isWalkable(Cell cell) {
        return isInside(cell) && cells[cell.row()][cell.col()] != WALL;
    }

    /** A legal move must be to an adjacent (not diagonal) open cell. */
    public boolean isValidMove(Cell from, Cell to) {
        return isWalkable(from) && isWalkable(to) && from.manhattanDistance(to) == 1;
    }

    public char getCell(int row, int col) {
        return cells[row][col];
    }

    public char[][] copyCells() {
        char[][] copy = new char[cells.length][];
        for (int r = 0; r < cells.length; r++) {
            copy[r] = cells[r].clone();
        }
        return copy;
    }

    /** Returns a new maze with updated start and destination positions. */
    public Maze withPositions(Cell newStart, Cell newGoal) {
        return new Maze(cells, newStart, newGoal);
    }

    public void display() {
        displayWithPath(List.of());
    }

    /** Displays the maze and overlays a supplied path without changing the original grid. */
    public void displayWithPath(List<Cell> path) {
        TerminalRenderer.display(this, path);
    }
}
