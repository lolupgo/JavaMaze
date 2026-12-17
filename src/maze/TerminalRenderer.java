package maze;

import java.io.PrintStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Renders mazes and search frames as a compact, color-coded terminal dashboard. */
public final class TerminalRenderer {
    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    private static final int CELL_WIDTH = 2;
    private static final int PROGRESS_WIDTH = 28;

    private static final String WALL_BG = bg(49, 59, 74);
    private static final String FLOOR_BG = bg(15, 23, 42);
    private static final String FRONTIER_BG = bg(8, 104, 125);
    private static final String EXPLORED_BG = bg(43, 58, 82);
    private static final String CURRENT_BG = bg(255, 190, 75);
    private static final String PATH_BG = bg(52, 168, 105);
    private static final String BFS_PATH_BG = bg(6, 182, 212);
    private static final String DFS_PATH_BG = bg(217, 70, 155);
    private static final String SHARED_PATH_BG = bg(234, 179, 8);
    private static final String START_BG = bg(22, 125, 75);
    private static final String GOAL_BG = bg(154, 52, 104);
    private static final String DARK_TEXT = fg(12, 22, 31);
    private static final String LIGHT_TEXT = fg(240, 246, 252);

    // Use the same true-colour palette in static and animated views.
    // In particular, walls stay visibly slate-grey even after the search fills
    // the traversable area with explored-cell colours.
    private static final String ANIM_WALL_BG = bg(71, 85, 105);       // slate
    private static final String ANIM_FLOOR_BG = bg(11, 18, 32);       // deep navy
    private static final String ANIM_FRONTIER_BG = bg(8, 145, 178);  // cyan
    private static final String ANIM_EXPLORED_BG = bg(37, 82, 156);  // blue
    private static final String ANIM_CURRENT_BG = bg(245, 158, 11);  // amber
    private static final String ANIM_PATH_BG = bg(22, 163, 74);       // green
    private static final String ANIM_START_BG = bg(22, 125, 75);
    private static final String ANIM_GOAL_BG = bg(154, 52, 104);
    private static final String ANIM_DARK_TEXT = fg(12, 22, 31);
    private static final String ANIM_LIGHT_TEXT = fg(248, 250, 252);

    // The board is aligned to the same two-character cell grid as display().
    // Animation tiles use the same two-character proportions as the static
    // maze; they contract to one character only when a very wide maze needs it.
    private static final int ANIMATION_GRID_TOP = 7;
    private static final int ANIMATION_BORDER_COL = 6;
    private static final int ANIMATION_GRID_LEFT = ANIMATION_BORDER_COL + 1;

    private TerminalRenderer() {
    }

    public static void display(Maze maze, List<Cell> path) {
        display(maze, path, System.out);
    }

    public static void display(Maze maze, List<Cell> path, PrintStream out) {
        boolean[][] discovered = new boolean[maze.getRows()][maze.getCols()];
        boolean[][] expanded = new boolean[maze.getRows()][maze.getCols()];
        draw(maze, discovered, expanded, null, path, out);
    }

    /** Displays BFS and DFS routes together on one maze for direct visual comparison. */
    public static void displayComparison(Maze maze, List<Cell> bfsPath, List<Cell> dfsPath,
                                         PrintStream out) {
        if (maze == null || bfsPath == null || dfsPath == null || out == null) {
            throw new IllegalArgumentException("Maze, paths and output cannot be null.");
        }

        boolean ansi = supportsAnsi();
        Set<Cell> bfsCells = new HashSet<>(bfsPath);
        Set<Cell> dfsCells = new HashSet<>(dfsPath);
        int width = maze.getCols() * CELL_WIDTH;

        out.println("\n--- BFS vs DFS: ROUTE OVERLAY ON THE SAME MAZE ---");
        printColumnRuler(maze, out);
        out.println("     +" + "-".repeat(width) + "+");
        for (int row = 0; row < maze.getRows(); row++) {
            out.printf("%3d  |", row);
            for (int col = 0; col < maze.getCols(); col++) {
                Cell cell = new Cell(row, col);
                char value = maze.getCell(row, col);
                out.print(comparisonToken(maze, value, cell, bfsCells, dfsCells, ansi));
            }
            out.println("|");
        }
        out.println("     +" + "-".repeat(width) + "+");
        printComparisonLegend(out, ansi);
        out.printf("     Start (%d, %d)   Destination (%d, %d)%n",
                maze.getStart().row(), maze.getStart().col(),
                maze.getGoal().row(), maze.getGoal().col());
        out.flush();
    }

    private static String comparisonToken(Maze maze, char value, Cell cell,
                                          Set<Cell> bfsCells, Set<Cell> dfsCells,
                                          boolean ansi) {
        if (cell.equals(maze.getStart())) {
            return ansi ? BOLD + LIGHT_TEXT + START_BG + " S" + RESET : " S";
        }
        if (cell.equals(maze.getGoal())) {
            return ansi ? BOLD + LIGHT_TEXT + GOAL_BG + " E" + RESET : " E";
        }

        boolean inBfs = bfsCells.contains(cell);
        boolean inDfs = dfsCells.contains(cell);
        if (inBfs && inDfs) {
            return ansi ? SHARED_PATH_BG + "  " + RESET : "BD";
        }
        if (inBfs) {
            return ansi ? BFS_PATH_BG + "  " + RESET : "BB";
        }
        if (inDfs) {
            return ansi ? DFS_PATH_BG + "  " + RESET : "DD";
        }
        if (value == Maze.WALL) {
            return ansi ? WALL_BG + "  " + RESET : "[]";
        }
        return ansi ? FLOOR_BG + "  " + RESET : "  ";
    }

    private static void printComparisonLegend(PrintStream out, boolean ansi) {
        if (ansi) {
            out.print("     ");
            chip(out, BFS_PATH_BG, "  "); out.print(" BFS path   ");
            chip(out, DFS_PATH_BG, "  "); out.print(" DFS path   ");
            chip(out, SHARED_PATH_BG, "  "); out.print(" shared path   ");
            chip(out, WALL_BG, "  "); out.println(" wall");
            out.println("     " + BOLD + LIGHT_TEXT + START_BG + " S " + RESET + " start     "
                    + BOLD + LIGHT_TEXT + GOAL_BG + " E " + RESET + " destination");
        } else {
            out.println("     BB BFS path   DD DFS path   BD shared path   [] wall   S start   E destination");
        }
    }

    /** Backward-compatible renderer entry point. */
    static void draw(Maze maze, boolean[][] discovered, Cell current,
                     List<Cell> path, PrintStream out) {
        boolean[][] expanded = new boolean[maze.getRows()][maze.getCols()];
        draw(maze, discovered, expanded, current, path, out);
    }

    /** Draws one frame. Discovered cells are pending; expanded cells were already processed. */
    static void draw(Maze maze, boolean[][] discovered, boolean[][] expanded,
                     Cell current, List<Cell> path, PrintStream out) {
        boolean ansi = supportsAnsi();
        Set<Cell> pathCells = new HashSet<>(path);
        int width = maze.getCols() * CELL_WIDTH;

        printColumnRuler(maze, out);
        out.println("     +" + "-".repeat(width) + "+");
        for (int row = 0; row < maze.getRows(); row++) {
            out.printf("%3d  |", row);
            for (int col = 0; col < maze.getCols(); col++) {
                Cell cell = new Cell(row, col);
                char value = maze.getCell(row, col);
                out.print(token(maze, value, cell, discovered, expanded,
                        current, pathCells, ansi));
            }
            out.println("|");
        }
        out.println("     +" + "-".repeat(width) + "+");
        printLegend(out, ansi);
        out.printf("     Start (%d, %d)   Destination (%d, %d)%n",
                maze.getStart().row(), maze.getStart().col(),
                maze.getGoal().row(), maze.getGoal().col());
    }

    /** Prints the live animation title, progress and search counters. */
    static void drawAnimationHeader(String algorithm, int frame, int totalFrames,
                                    int visited, int expanded, int frontier,
                                    Cell current, PrintStream out) {
        boolean ansi = supportsAnsi();
        String name = algorithm.equalsIgnoreCase("BFS")
                ? "BREADTH-FIRST SEARCH" : "DEPTH-FIRST SEARCH";
        String method = algorithm.equalsIgnoreCase("BFS")
                ? "FIFO QUEUE  |  SHORTEST-PATH SEARCH"
                : "LIFO STACK  |  DEPTH-FIRST EXPLORATION";

        out.println();
        printPanelBorder(out, '-');
        out.printf("  |  %-68s|%n", name);
        out.printf("  |  %-68s|%n", method);
        printPanelBorder(out, '-');

        int safeTotal = Math.max(1, totalFrames);
        int percent = Math.min(100, (int) Math.round(frame * 100.0 / safeTotal));
        int filled = Math.min(PROGRESS_WIDTH, (int) Math.round(percent * PROGRESS_WIDTH / 100.0));
        String progress;
        if (ansi) {
            progress = "\u001B[48;2;52;168;105m" + " ".repeat(filled)
                    + RESET + "\u001B[48;2;47;58;75m" + " ".repeat(PROGRESS_WIDTH - filled) + RESET;
        } else {
            progress = "[" + "=".repeat(filled) + "-".repeat(PROGRESS_WIDTH - filled) + "]";
        }
        String progressLine = String.format("STEP %4d / %-4d  %s  %3d%%",
                frame, totalFrames, progress, percent);
        printPanelLine(out, progressLine);
        String metricsLine = String.format("Discovered: %-5d  Expanded: %-5d  Frontier: %-5d",
                visited, expanded, frontier);
        printPanelLine(out, metricsLine);
        printPanelBorder(out, '-');
        String currentText = current == null ? "--" : "(" + current.row() + ", " + current.col() + ")";
        String currentLine = String.format("CURRENT CELL %-10s | Watching the search unfold...", currentText);
        out.print("  |  " + currentLine);
        out.print(" ".repeat(Math.max(0, 68 - currentLine.length())));
        out.println("|");
        printPanelBorder(out, '-');
    }

    static void drawCompletionHeader(String algorithm, SearchResult result, PrintStream out) {
        boolean ansi = supportsAnsi();
        String status = result.isFound() ? "PATH FOUND" : "NO PATH EXISTS";
        String color = ansi ? (result.isFound() ? fg(88, 220, 145) : fg(255, 125, 125)) : "";
        out.println();
        printPanelBorder(out, '-');
        printPanelLine(out, algorithm.toUpperCase() + "  /  EXPLORATION COMPLETE");
        out.print("  |  " + color + status + (ansi ? RESET : ""));
        out.print(" ".repeat(68 - status.length()));
        out.println("|");
        printPanelBorder(out, '-');
        if (result.isFound()) {
            String routeLabel = algorithm.equalsIgnoreCase("BFS")
                    ? "Shortest route:" : "DFS route:";
            printPanelLine(out, String.format("%-15s %-4d moves  |  Route cells: %-4d",
                    routeLabel, result.getPathLength(), result.getPath().size()));
        } else {
            printPanelLine(out, "The search finished without reaching the destination.");
        }
        printPanelLine(out, String.format("Discovered: %-5d  |  Expanded: %-5d  |  Time: %s",
                result.getVisitedCells(), result.getSteps().size(), formatNanos(result.getElapsedNanos())));
        printPanelBorder(out, '-');
    }

    private static String token(Maze maze, char value, Cell cell,
                                boolean[][] discovered, boolean[][] expanded,
                                Cell current, Set<Cell> pathCells, boolean ansi) {
        boolean isCurrent = cell.equals(current);
        if (cell.equals(maze.getStart())) {
            return ansi
                    ? (isCurrent ? BOLD + DARK_TEXT + CURRENT_BG + " S" + RESET
                    : BOLD + LIGHT_TEXT + START_BG + " S" + RESET)
                    : " S";
        }
        if (cell.equals(maze.getGoal())) {
            return ansi
                    ? (isCurrent ? BOLD + DARK_TEXT + CURRENT_BG + " E" + RESET
                    : BOLD + LIGHT_TEXT + GOAL_BG + " E" + RESET)
                    : " E";
        }
        if (isCurrent) {
            return ansi ? BOLD + DARK_TEXT + CURRENT_BG + "@@" + RESET : "@@";
        }
        if (pathCells.contains(cell)) {
            return ansi ? PATH_BG + "  " + RESET : "==";
        }
        if (expanded[cell.row()][cell.col()]) {
            return ansi ? EXPLORED_BG + "  " + RESET : "::";
        }
        if (discovered[cell.row()][cell.col()]) {
            return ansi ? FRONTIER_BG + "  " + RESET : "..";
        }
        if (value == Maze.WALL) {
            return ansi ? WALL_BG + "  " + RESET : "[]";
        }
        return ansi ? FLOOR_BG + "  " + RESET : "  ";
    }

    private static void printColumnRuler(Maze maze, PrintStream out) {
        // Two aligned rows (tens over ones) keep every coordinate readable
        // while preserving the fixed two-character width of each maze cell.
        out.print("      ");
        for (int col = 0; col < maze.getCols(); col++) {
            out.print(col >= 10 ? (col / 10) % 10 + " " : "  ");
        }
        out.println();
        out.print("      ");
        for (int col = 0; col < maze.getCols(); col++) {
            out.print((col % 10) + " ");
        }
        out.println();
    }

    private static void printLegend(PrintStream out, boolean ansi) {
        if (ansi) {
            out.print("     ");
            chip(out, WALL_BG, "  "); out.print(" wall   ");
            chip(out, FRONTIER_BG, "  "); out.print(" frontier   ");
            chip(out, EXPLORED_BG, "  "); out.print(" explored   ");
            chip(out, CURRENT_BG, "@@"); out.print(" current   ");
            chip(out, PATH_BG, "  "); out.print(" route\n");
            out.println("     " + BOLD + LIGHT_TEXT + START_BG + " S " + RESET + " start     "
                    + BOLD + LIGHT_TEXT + GOAL_BG + " E " + RESET + " destination");
        } else {
            out.println("     [] wall   .. frontier   :: explored   @@ current   == route   S start   E destination");
        }
    }

    private static void chip(PrintStream out, String background, String label) {
        out.print(background + label + RESET);
    }

    /** True when the current terminal is likely to understand ANSI cursor/color sequences. */
    public static boolean supportsAnsi() {
        String override = System.getProperty("maze.ansi");
        if (override != null) {
            return Boolean.parseBoolean(override);
        }
        if (System.getenv("NO_COLOR") != null) {
            return false;
        }
        String term = System.getenv("TERM");
        if (term != null && term.equalsIgnoreCase("dumb")) {
            return false;
        }
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            return System.getenv("WT_SESSION") != null
                    || System.getenv("TERM_PROGRAM") != null
                    || System.getenv("ANSICON") != null
                    || System.getenv("ConEmuANSI") != null
                    || (term != null && !term.isBlank());
        }
        return true;
    }


    /** Clear once and hide the cursor before an in-place animation begins. */
    static void beginInPlaceAnimation(PrintStream out) {
        out.print("\u001B[2J\u001B[H\u001B[?25l");
        out.flush();
    }

    /** Return the cursor below the board so the normal menu prints beneath it. */
    static void endInPlaceAnimation(Maze maze, PrintStream out) {
        int cursorRow = ANIMATION_GRID_TOP + maze.getRows() + 3;
        out.printf("\u001B[%d;1H\u001B[2K%s\u001B[?25h", cursorRow, RESET);
        out.flush();
    }

    /** Draw the framed board once; subsequent frames only repaint changed cells. */
    static void drawAnimationBase(Maze maze, PrintStream out) {
        int cellWidth = animationCellWidth(maze);
        int boardWidth = maze.getCols() * cellWidth;
        int rightBorderCol = ANIMATION_GRID_LEFT + boardWidth;
        int topBorderRow = ANIMATION_GRID_TOP - 1;
        int bottomBorderRow = ANIMATION_GRID_TOP + maze.getRows();

        updateAnimationLegend(out);
        drawAnimationColumnRuler(maze, cellWidth, out);
        writeAt(out, topBorderRow, ANIMATION_BORDER_COL,
                "+" + "-".repeat(boardWidth) + "+");

        for (int row = 0; row < maze.getRows(); row++) {
            int screenRow = ANIMATION_GRID_TOP + row;
            // Do not use printAt() here: it clears the entire row and would
            // erase cells that were drawn earlier on the same line.
            writeAt(out, screenRow, 1, String.format("%3d", row));
            writeAt(out, screenRow, ANIMATION_BORDER_COL, "|");
            for (int col = 0; col < maze.getCols(); col++) {
                paintAnimationCell(maze, new Cell(row, col), 'b', out);
            }
            writeAt(out, screenRow, rightBorderCol, "|");
        }

        writeAt(out, bottomBorderRow, ANIMATION_BORDER_COL,
                "+" + "-".repeat(boardWidth) + "+");
        writeAt(out, bottomBorderRow + 1, 1,
                String.format("Start (%d, %d)   Destination (%d, %d)   |   %d x %d maze",
                        maze.getStart().row(), maze.getStart().col(),
                        maze.getGoal().row(), maze.getGoal().col(),
                        maze.getRows(), maze.getCols()));
        out.flush();
    }

    /** Keep a compact colour legend above the board, outside the animated cells. */
    private static void updateAnimationLegend(PrintStream out) {
        String legend = ANIM_WALL_BG + "  " + RESET + " wall   "
                + ANIM_FLOOR_BG + "  " + RESET + " open   "
                + ANIM_FRONTIER_BG + "  " + RESET + " frontier   "
                + ANIM_EXPLORED_BG + "  " + RESET + " explored   "
                + ANIM_CURRENT_BG + "@@" + RESET + " active   "
                + ANIM_PATH_BG + "  " + RESET + " route   "
                + BOLD + ANIM_LIGHT_TEXT + ANIM_START_BG + "S " + RESET + " start   "
                + BOLD + ANIM_LIGHT_TEXT + ANIM_GOAL_BG + "E " + RESET + " exit";
        printAt(out, 3, 1, legend);
    }

    /** Print column labels at the actual left edge of their corresponding cells. */
    private static void drawAnimationColumnRuler(Maze maze, int cellWidth, PrintStream out) {
        StringBuilder tens = new StringBuilder(maze.getCols() * cellWidth);
        StringBuilder ones = new StringBuilder(maze.getCols() * cellWidth);
        for (int col = 0; col < maze.getCols(); col++) {
            String tensDigit = col >= 10 ? Integer.toString((col / 10) % 10) : "";
            tens.append(tensDigit).append(" ".repeat(cellWidth - tensDigit.length()));
            String onesDigit = Integer.toString(col % 10);
            ones.append(onesDigit).append(" ".repeat(cellWidth - onesDigit.length()));
        }
        printAt(out, 4, ANIMATION_BORDER_COL, tens.toString());
        printAt(out, 5, ANIMATION_BORDER_COL, ones.toString());
    }

    /** Update the two live status rows without redrawing the maze. */
    static void updateAnimationStatus(String header, String metrics, PrintStream out) {
        printAt(out, 1, 1, header);
        printAt(out, 2, 1, metrics);
    }

    /** Position the interactive command prompt below the fixed maze area. */
    static void prepareInteractivePrompt(Maze maze, PrintStream out) {
        int promptRow = ANIMATION_GRID_TOP + maze.getRows() + 3;
        out.printf("\u001B[%d;1H\u001B[2K", promptRow);
        out.flush();
    }

    /** Mark a newly carved generation cell as open or currently being carved. */
    static void paintGenerationCell(Maze maze, Cell cell, boolean active, PrintStream out) {
        paintAnimationCell(maze, cell, active ? '@' : 'o', out);
    }

    /** Show generation progress and the current carving action in the status area. */
    static void updateGenerationStatus(String header, String metrics, PrintStream out) {
        updateAnimationStatus(header, metrics, out);
    }

    /** Repaint one complete, fixed-width maze cell at its terminal coordinate. */
    static void paintAnimationCell(Maze maze, Cell cell, char state, PrintStream out) {
        if (cell == null || cell.row() < 0 || cell.row() >= maze.getRows()
                || cell.col() < 0 || cell.col() >= maze.getCols()) {
            return;
        }

        int cellWidth = animationCellWidth(maze);
        String label;
        String background;
        String foreground = "";
        if (cell.equals(maze.getStart())) {
            label = "S" + " ".repeat(cellWidth - 1);
            background = ANIM_START_BG;
            foreground = BOLD + ANIM_LIGHT_TEXT;
        } else if (cell.equals(maze.getGoal())) {
            label = "E" + " ".repeat(cellWidth - 1);
            background = ANIM_GOAL_BG;
            foreground = BOLD + ANIM_LIGHT_TEXT;
        } else {
            switch (state) {
                case 'f' -> background = ANIM_FRONTIER_BG;
                case 'x' -> background = ANIM_EXPLORED_BG;
                case '@' -> {
                    background = ANIM_CURRENT_BG;
                    foreground = BOLD + ANIM_DARK_TEXT;
                }
                case 'p' -> background = ANIM_PATH_BG;
                case 'o' -> background = ANIM_FLOOR_BG;
                default -> background = maze.getCell(cell.row(), cell.col()) == Maze.WALL
                        ? ANIM_WALL_BG : ANIM_FLOOR_BG;
            }
            label = state == '@' ? "@".repeat(cellWidth) : " ".repeat(cellWidth);
        }

        int screenRow = ANIMATION_GRID_TOP + cell.row();
        int screenCol = ANIMATION_GRID_LEFT + cell.col() * cellWidth;
        writeAt(out, screenRow, screenCol, foreground + background + label + RESET);
    }

    /** Move and write without erasing any other content on the same terminal row. */
    private static void writeAt(PrintStream out, int row, int col, String text) {
        out.printf("\u001B[%d;%dH%s", row, col, text);
    }

    /** Move to a row, erase that row, and write a complete replacement line. */
    private static void printAt(PrintStream out, int row, int col, String text) {
        out.printf("\u001B[%d;%dH\u001B[2K%s", row, col, text);
    }

    private static int animationCellWidth(Maze maze) {
        int terminalColumns = detectTerminalColumns();
        int availableForCells = Math.max(maze.getCols(), terminalColumns - ANIMATION_GRID_LEFT - 2);
        return Math.max(1, Math.min(2, availableForCells / maze.getCols()));
    }

    /**
     * Java has no standard terminal-size API. Allow an explicit override, then
     * use the common COLUMNS variable and a conservative Windows Terminal default.
     */
    private static int detectTerminalColumns() {
        String configured = System.getProperty("maze.terminal.columns");
        if (configured == null || configured.isBlank()) {
            configured = System.getenv("COLUMNS");
        }
        if (configured != null) {
            try {
                return Math.max(60, Integer.parseInt(configured.trim()));
            } catch (NumberFormatException ignored) {
                // Fall through to the safe default.
            }
        }
        return 100;
    }

    static void clearScreen(PrintStream out, boolean ansi) {
        if (ansi) {
            out.print("\u001B[H\u001B[2J");
        } else {
            out.println("\n\n======================================================================");
        }
        out.flush();
    }

    static void clearScreen(PrintStream out) {
        clearScreen(out, supportsAnsi());
    }

    private static void printPanelLine(PrintStream out, String content) {
        int visibleLength = content.replaceAll("\u001B\\[[0-9;]*m", "").length();
        out.print("  |  " + content);
        out.print(" ".repeat(Math.max(0, 68 - visibleLength)));
        out.println("|");
    }

    private static void printPanelBorder(PrintStream out, char fill) {
        out.println("  +" + String.valueOf(fill).repeat(70) + "+");
    }

    private static String formatNanos(long nanos) {
        if (nanos < 1_000_000) {
            return String.format("%,d ns", nanos);
        }
        return String.format("%.2f ms", nanos / 1_000_000.0);
    }

    private static String bg(int red, int green, int blue) {
        return "\u001B[48;2;" + red + ";" + green + ";" + blue + "m";
    }

    private static String fg(int red, int green, int blue) {
        return "\u001B[38;2;" + red + ";" + green + ";" + blue + "m";
    }
}
