package maze;

import java.io.PrintStream;
import java.util.List;
//Git working

//add - commit - push
/** Replays maze generation, BFS and DFS traces in the terminal. */
public final class MazeAnimator {
    private static final int ANSI_TERMINAL_FRAME_LIMIT = 700;

    private MazeAnimator() {
    }

    /** Automatic BFS/DFS exploration animation (existing menu behavior). */
    public static void animate(Maze maze, SearchResult result, String algorithm,
                               long delayMillis, PrintStream out) {
        validateArguments(maze, result, algorithm, delayMillis, out);
        if (!TerminalRenderer.supportsAnsi()) {
            printAnsiRequirement(algorithm, out);
            TerminalRenderer.drawCompletionHeader(algorithm.toUpperCase(), result, out);
            TerminalRenderer.display(maze, result.getPath(), out);
            return;
        }

        AnimationState state = new AnimationState(maze);
        List<SearchStep> steps = result.getSteps();
        int stride = Math.max(1, (int) Math.ceil(steps.size() / (double) ANSI_TERMINAL_FRAME_LIMIT));
        TerminalRenderer.beginInPlaceAnimation(out);
        try {
            TerminalRenderer.updateAnimationStatus(algorithm.toUpperCase() + " // INITIALIZING SEARCH",
                    "DISCOVERED 1   EXPANDED 0   FRONTIER 0", out);
            TerminalRenderer.drawAnimationBase(maze, out);
            for (int index = 0; index < steps.size(); index++) {
                applySearchStep(maze, steps.get(index), state, out);
                if (index % stride == 0 || index == steps.size() - 1) {
                    showSearchStatus(algorithm, index + 1, steps.size(), steps.get(index), state, out);
                    out.flush();
                    pause(delayMillis);
                }
            }
            finishSearch(maze, result, algorithm, state, out);
        } finally {
            TerminalRenderer.endInPlaceAnimation(maze, out);
        }
    }

    /**
     * Interactive stepping mode. Starts paused. Commands: N = next step,
     * R = resume autoplay, P = pause autoplay, Q = quit the visualization.
     */
    public static void animateInteractive(Maze maze, SearchResult result, String algorithm,
                                           long delayMillis, ConsoleInput input, PrintStream out) {
        validateArguments(maze, result, algorithm, delayMillis, out);
        if (input == null) {
            throw new IllegalArgumentException("Console input cannot be null.");
        }
        if (!TerminalRenderer.supportsAnsi()) {
            printAnsiRequirement(algorithm, out);
            TerminalRenderer.drawCompletionHeader(algorithm.toUpperCase(), result, out);
            TerminalRenderer.display(maze, result.getPath(), out);
            return;
        }

        List<SearchStep> steps = result.getSteps();
        AnimationState state = new AnimationState(maze);
        boolean paused = true;
        boolean stopped = false;
        int index = 0;

        TerminalRenderer.beginInPlaceAnimation(out);
        try {
            TerminalRenderer.updateAnimationStatus(algorithm.toUpperCase() + " // STEP MODE // PAUSED",
                    "N next | R resume autoplay | P pause | Q quit", out);
            TerminalRenderer.drawAnimationBase(maze, out);
            while (index < steps.size()) {
                if (paused) {
                    TerminalRenderer.prepareInteractivePrompt(maze, out);
                    String command = input.readLine("Paused [N]ext / [R]esume / [Q]uit: ").trim();
                    if (input.isEndOfInput()) {
                        stopped = true;
                        break;
                    }
                    switch (command.toUpperCase()) {
                        case "N", "NEXT", "" -> {
                            SearchStep step = steps.get(index);
                            applySearchStep(maze, step, state, out);
                            index++;
                            updateInteractiveStatus(algorithm, index, steps.size(), step, state, true, out);
                        }
                        case "R", "RESUME" -> {
                            paused = false;
                            TerminalRenderer.prepareInteractivePrompt(maze, out);
                            TerminalRenderer.updateAnimationStatus(
                                    algorithm.toUpperCase() + " // AUTOPLAY // RUNNING",
                                    "P pause | N advance one step and pause | Q quit", out);
                        }
                        case "Q", "QUIT" -> stopped = true;
                        case "P", "PAUSE" -> TerminalRenderer.updateAnimationStatus(
                                algorithm.toUpperCase() + " // STEP MODE // PAUSED",
                                "Already paused | N next | R resume autoplay | Q quit", out);
                        default -> TerminalRenderer.updateAnimationStatus(
                                algorithm.toUpperCase() + " // STEP MODE // PAUSED",
                                "Unknown command | Use N, R or Q", out);
                    }
                } else {
                    String command = input.pollLine(Math.max(10, delayMillis));
                    if (input.isEndOfInput()) {
                        stopped = true;
                        break;
                    }
                    if (command != null) {
                        switch (command.trim().toUpperCase()) {
                            case "P", "PAUSE" -> {
                                paused = true;
                                SearchStep lastStep = index > 0 ? steps.get(index - 1) : null;
                                updateInteractiveStatus(algorithm, index, steps.size(), lastStep,
                                        state, true, out);
                            }
                            case "N", "NEXT" -> {
                                SearchStep step = steps.get(index);
                                applySearchStep(maze, step, state, out);
                                index++;
                                paused = true;
                                updateInteractiveStatus(algorithm, index, steps.size(), step, state, true, out);
                            }
                            case "Q", "QUIT" -> stopped = true;
                            case "R", "RESUME", "" -> {
                                // Continue autoplay.
                            }
                            default -> TerminalRenderer.updateAnimationStatus(
                                    algorithm.toUpperCase() + " // AUTOPLAY // RUNNING",
                                    "Unknown command ignored | P pause | N step | Q quit", out);
                        }
                    } else {
                        SearchStep step = steps.get(index);
                        applySearchStep(maze, step, state, out);
                        index++;
                        updateInteractiveStatus(algorithm, index, steps.size(), step, state, false, out);
                    }
                }
                out.flush();
                if (stopped) {
                    break;
                }
            }

            if (stopped) {
                TerminalRenderer.updateAnimationStatus(
                        algorithm.toUpperCase() + " // STOPPED BY USER",
                        "Search computation was completed; visualization stopped early.", out);
            } else {
                finishSearch(maze, result, algorithm, state, out);
            }
            out.flush();
        } finally {
            TerminalRenderer.endInPlaceAnimation(maze, out);
        }
    }

    /** Animate carving steps captured during either generation algorithm. */
    public static void animateGeneration(MazeGenerationResult generation, long delayMillis,
                                         PrintStream out) {
        if (generation == null || out == null || delayMillis < 0) {
            throw new IllegalArgumentException("Generation result/output must be valid and delay non-negative.");
        }
        Maze finalMaze = generation.maze();
        Maze initialMaze = createAllWallDisplayMaze(finalMaze);
        if (!TerminalRenderer.supportsAnsi()) {
            out.println("Generation animation requires an ANSI-capable terminal.");
            TerminalRenderer.display(finalMaze, List.of(), out);
            return;
        }

        List<MazeGenerationStep> steps = generation.steps();
        int openedCount = 0;
        Cell previousActive = null;
        int stride = Math.max(1, (int) Math.ceil(steps.size() / (double) ANSI_TERMINAL_FRAME_LIMIT));

        TerminalRenderer.beginInPlaceAnimation(out);
        try {
            TerminalRenderer.updateGenerationStatus(
                    "GENERATING // " + generation.algorithm().getDisplayName().toUpperCase(),
                    "Carved cells 0 | Preparing the grid...", out);
            TerminalRenderer.drawAnimationBase(initialMaze, out);

            for (int index = 0; index < steps.size(); index++) {
                MazeGenerationStep step = steps.get(index);
                if (previousActive != null) {
                    TerminalRenderer.paintGenerationCell(initialMaze, previousActive, false, out);
                }
                for (Cell cell : step.openedCells()) {
                    TerminalRenderer.paintGenerationCell(initialMaze, cell, false, out);
                }
                openedCount = step.openedCellCount();
                previousActive = step.activeCell();
                if (previousActive != null) {
                    TerminalRenderer.paintGenerationCell(initialMaze, previousActive, true, out);
                }

                if (index % stride == 0 || index == steps.size() - 1) {
                    int percent = (int) Math.round((index + 1) * 100.0 / Math.max(1, steps.size()));
                    TerminalRenderer.updateGenerationStatus(
                            generation.algorithm().getDisplayName().toUpperCase()
                                    + " // CARVING " + percent + "%",
                            String.format("EVENT %d/%d | OPEN CELLS %d | %s",
                                    index + 1, steps.size(), openedCount, step.description()), out);
                    out.flush();
                    pause(delayMillis);
                }
            }
            if (previousActive != null) {
                TerminalRenderer.paintGenerationCell(initialMaze, previousActive, false, out);
            }
            TerminalRenderer.updateGenerationStatus(
                    generation.algorithm().getDisplayName().toUpperCase() + " // GENERATION COMPLETE",
                    String.format("FINAL MAZE %d x %d | CARVED CELLS %d | EVENTS %d",
                            finalMaze.getRows(), finalMaze.getCols(), openedCount, steps.size()), out);
            // Repaint only S/E markers after all corridors have been carved.
            TerminalRenderer.paintAnimationCell(finalMaze, finalMaze.getStart(), 'o', out);
            TerminalRenderer.paintAnimationCell(finalMaze, finalMaze.getGoal(), 'o', out);
            out.flush();
        } finally {
            TerminalRenderer.endInPlaceAnimation(finalMaze, out);
        }
    }

    private static Maze createAllWallDisplayMaze(Maze source) {
        char[][] cells = new char[source.getRows()][source.getCols()];
        for (char[] row : cells) {
            java.util.Arrays.fill(row, Maze.WALL);
        }
        cells[source.getStart().row()][source.getStart().col()] = Maze.START;
        cells[source.getGoal().row()][source.getGoal().col()] = Maze.GOAL;
        return new Maze(cells, source.getStart(), source.getGoal());
    }

    private static void applySearchStep(Maze maze, SearchStep step, AnimationState state, PrintStream out) {
        if (state.previousCurrent != null) {
            state.expanded[state.previousCurrent.row()][state.previousCurrent.col()] = true;
            TerminalRenderer.paintAnimationCell(maze, state.previousCurrent, 'x', out);
        }
        for (Cell cell : step.newlyDiscovered()) {
            state.discovered[cell.row()][cell.col()] = true;
            TerminalRenderer.paintAnimationCell(maze, cell, 'f', out);
        }
        TerminalRenderer.paintAnimationCell(maze, step.current(), '@', out);
        state.previousCurrent = step.current();
    }

    private static void showSearchStatus(String algorithm, int stepIndex, int total,
                                         SearchStep step, AnimationState state, PrintStream out) {
        TerminalRenderer.updateAnimationStatus(
                algorithm.toUpperCase() + " // STEP " + stepIndex + "/" + total,
                String.format("DISC %d | EXP %d | FRONTIER %d | CURRENT (%d,%d)",
                        step.visitedCount(), countTrue(state.expanded), step.frontierSize(),
                        step.current().row(), step.current().col()), out);
    }

    private static void updateInteractiveStatus(String algorithm, int stepIndex, int total,
                                                SearchStep step, AnimationState state,
                                                boolean paused, PrintStream out) {
        String phase = paused ? "PAUSED" : "RUNNING";
        String header = String.format("%s // STEP %d/%d // %s",
                algorithm.toUpperCase(), stepIndex, total, phase);
        String metrics;
        if (step == null) {
            metrics = "DISC 1 | EXP 0 | FRONTIER 0";
        } else {
            metrics = String.format("DISC %d | EXP %d | FRONT %d | CURRENT (%d,%d)",
                    step.visitedCount(), countTrue(state.expanded), step.frontierSize(),
                    step.current().row(), step.current().col());
        }
        metrics += paused ? " | N next / R resume / Q quit" : " | P pause / N step / Q quit";
        TerminalRenderer.updateAnimationStatus(header, metrics, out);
    }

    private static void finishSearch(Maze maze, SearchResult result, String algorithm,
                                     AnimationState state, PrintStream out) {
        if (state.previousCurrent != null) {
            state.expanded[state.previousCurrent.row()][state.previousCurrent.col()] = true;
            TerminalRenderer.paintAnimationCell(maze, state.previousCurrent, 'x', out);
        }
        String completion = result.isFound() ? "PATH FOUND" : "NO PATH EXISTS";
        String routeType = algorithm.equalsIgnoreCase("BFS") ? "SHORTEST ROUTE" : "DFS ROUTE";
        String metrics = result.isFound()
                ? String.format("%s %d MOVES | DISC %d | EXP %d | TIME %s",
                routeType, result.getPathLength(), result.getVisitedCells(),
                result.getSteps().size(), formatNanos(result.getElapsedNanos()))
                : String.format("DISC %d | EXP %d | TIME %s", result.getVisitedCells(),
                result.getSteps().size(), formatNanos(result.getElapsedNanos()));
        TerminalRenderer.updateAnimationStatus(
                algorithm.toUpperCase() + " // EXPLORATION COMPLETE // " + completion, metrics, out);
        if (result.isFound()) {
            for (Cell cell : result.getPath()) {
                TerminalRenderer.paintAnimationCell(maze, cell, 'p', out);
            }
        }
    }

    private static void validateArguments(Maze maze, SearchResult result, String algorithm,
                                          long delayMillis, PrintStream out) {
        if (delayMillis < 0) {
            throw new IllegalArgumentException("Animation delay cannot be negative.");
        }
        if (maze == null || result == null || algorithm == null || out == null) {
            throw new IllegalArgumentException("Maze, result, algorithm and output cannot be null.");
        }
    }

    private static void printAnsiRequirement(String algorithm, PrintStream out) {
        out.println("In-place animation requires an ANSI-capable terminal.");
        out.println("Run run.bat in Windows Terminal / VS Code integrated Terminal, or use -Dmaze.ansi=true.");
    }

    private static String formatNanos(long nanos) {
        return nanos < 1_000_000
                ? String.format("%,d ns", nanos)
                : String.format("%.2f ms", nanos / 1_000_000.0);
    }

    private static int countTrue(boolean[][] values) {
        int count = 0;
        for (boolean[] row : values) {
            for (boolean value : row) {
                if (value) count++;
            }
        }
        return count;
    }

    private static void pause(long delayMillis) {
        if (delayMillis <= 0) return;
        try {
            Thread.sleep(delayMillis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Maze animation was interrupted.", ex);
        }
    }

    private static final class AnimationState {
        private final boolean[][] discovered;
        private final boolean[][] expanded;
        private Cell previousCurrent;

        private AnimationState(Maze maze) {
            discovered = new boolean[maze.getRows()][maze.getCols()];
            expanded = new boolean[maze.getRows()][maze.getCols()];
            discovered[maze.getStart().row()][maze.getStart().col()] = true;
        }
    }
}
