package maze;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

/** Lightweight tests; no third-party test library is required. */
public final class MazeProjectTests {
    private MazeProjectTests() {
    }

    public static void main(String[] args) throws IOException {
        testBfsFindsShortestRoute();
        testDfsReturnsValidRoute();
        testSearchTraceIsRecorded();
        testBfsPathUsesOnlyLegalMoves();
        testUnreachableDestination();
        testTerminalRendererUsesCellMarkers();
        testAnsiAnimationHeaderAlignment();
        testDfsCompletionDoesNotClaimShortestPath();
        testTerminalAnimationCompletes();
        testTerminalAnimationSupportsAllSquarePresets();
        testAnimationFallbackDoesNotFloodScrollback();
        testTerminalAnimationHandlesNoPath();
        testMovementValidation();
        testSaveAndLoad();
        testGeneratedMazeIsSolvable();
        testBothGenerationAlgorithms();
        testGenerationAlgorithmsProduceDifferentLayouts();
        testGenerationTraceAndAnimation();
        testInteractiveStepControls();
        testInteractiveResumeAutoplay();
        testSquareMazePresets();
        testGeneratedMazeIsFullyConnectedAndHasLoops();
        testGeneratedMazeHasMultipleStartToGoalRoutes();
        testComparisonOverlayShowsBothRoutes();
        testComparisonUsesDistinctAnsiPathColors();
        testPerformanceComparisonIsFormatted();
        testEveryColumnCoordinateIsDisplayed();
        testManyGeneratedMazesWithBothAlgorithms();
        System.out.println("All Maze Solver tests passed.");
    }

    private static Maze createTestMaze() {
        char[][] grid = {
                "#######".toCharArray(),
                "# #  E#".toCharArray(),
                "# # # #".toCharArray(),
                "#     #".toCharArray(),
                "#######".toCharArray()
        };
        return new Maze(grid, new Cell(1, 1), new Cell(1, 5));
    }

    private static void testBfsFindsShortestRoute() {
        SearchResult result = MazeSolver.bfs(createTestMaze());
        check(result.isFound(), "BFS should find the route.");
        check(result.getPathLength() == 8, "BFS should return the known shortest route of 8 moves.");
        check(result.getPath().get(0).equals(new Cell(1, 1)), "Path should begin at start.");
        check(result.getPath().get(result.getPath().size() - 1).equals(new Cell(1, 5)), "Path should end at goal.");
    }

    private static void testDfsReturnsValidRoute() {
        Maze maze = createTestMaze();
        SearchResult result = MazeSolver.dfs(maze);
        check(result.isFound(), "DFS should find the route.");
        check(result.getPath().get(0).equals(maze.getStart()), "DFS path should begin at start.");
        check(result.getPath().get(result.getPath().size() - 1).equals(maze.getGoal()), "DFS path should end at goal.");
        List<Cell> path = result.getPath();
        for (int i = 1; i < path.size(); i++) {
            check(maze.isValidMove(path.get(i - 1), path.get(i)), "Every DFS step must be a legal move.");
        }
    }

    private static void testSearchTraceIsRecorded() {
        Maze maze = createTestMaze();
        SearchResult bfs = MazeSolver.bfs(maze);
        SearchResult dfs = MazeSolver.dfs(maze);
        check(!bfs.getSteps().isEmpty(), "BFS should record animation steps.");
        check(!dfs.getSteps().isEmpty(), "DFS should record animation steps.");
        check(bfs.getSteps().get(bfs.getSteps().size() - 1).current().equals(maze.getGoal()),
                "BFS trace should finish at the destination.");
        check(dfs.getSteps().get(dfs.getSteps().size() - 1).current().equals(maze.getGoal()),
                "DFS trace should finish at the destination.");
        check(bfs.getSteps().get(bfs.getSteps().size() - 1).visitedCount() == bfs.getVisitedCells(),
                "Final BFS trace count should match its result metric.");
        for (SearchStep step : bfs.getSteps()) {
            check(step.frontierSize() >= 0, "BFS frontier size cannot be negative.");
        }
        for (SearchStep step : dfs.getSteps()) {
            check(step.frontierSize() >= 0, "DFS frontier size cannot be negative.");
        }
    }


    private static void testBfsPathUsesOnlyLegalMoves() {
        Maze maze = createTestMaze();
        SearchResult result = MazeSolver.bfs(maze);
        List<Cell> path = result.getPath();
        for (int i = 1; i < path.size(); i++) {
            check(maze.isValidMove(path.get(i - 1), path.get(i)),
                    "Every BFS step must be a legal move.");
        }
    }

    private static void testUnreachableDestination() {
        char[][] grid = {
                "#######".toCharArray(),
                "# #   #".toCharArray(),
                "#######".toCharArray(),
                "#     #".toCharArray(),
                "#######".toCharArray()
        };
        Maze maze = new Maze(grid, new Cell(1, 1), new Cell(1, 5));
        SearchResult bfs = MazeSolver.bfs(maze);
        SearchResult dfs = MazeSolver.dfs(maze);
        check(!bfs.isFound(), "BFS should report no route when the goal is isolated.");
        check(!dfs.isFound(), "DFS should report no route when the goal is isolated.");
        check(bfs.getPath().isEmpty() && dfs.getPath().isEmpty(),
                "Unsuccessful searches must not return partial paths.");
    }

    private static void testTerminalRendererUsesCellMarkers() {
        Maze maze = createTestMaze();
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        java.io.PrintStream output = new java.io.PrintStream(bytes);
        String previous = System.getProperty("maze.ansi");
        try {
            System.setProperty("maze.ansi", "false");
            boolean[][] discovered = new boolean[maze.getRows()][maze.getCols()];
            TerminalRenderer.draw(maze, discovered, null, MazeSolver.bfs(maze).getPath(), output);
            String rendered = bytes.toString();
            check(rendered.contains("[]"), "Renderer should use a visible wall cell marker.");
            check(!rendered.contains("#"), "Renderer should not print hash wall markers.");
            check(rendered.contains("=="), "Renderer should highlight the final route.");
            check(!rendered.contains("*"), "Renderer should not use star path markers.");
        } finally {
            if (previous == null) {
                System.clearProperty("maze.ansi");
            } else {
                System.setProperty("maze.ansi", previous);
            }
            output.close();
        }
    }


    private static void testAnsiAnimationHeaderAlignment() {
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        java.io.PrintStream output = new java.io.PrintStream(bytes);
        String previous = System.getProperty("maze.ansi");
        try {
            System.setProperty("maze.ansi", "true");
            TerminalRenderer.drawAnimationHeader("BFS", 1, 10, 2, 1, 1,
                    new Cell(100, 100), output);
            String rendered = bytes.toString().replaceAll("\\u001B\\[[0-9;]*m", "");
            for (String line : rendered.split("\\R")) {
                if (line.startsWith("  |")) {
                    check(line.length() == 74, "ANSI animation panel rows should remain aligned.");
                }
            }
        } finally {
            if (previous == null) {
                System.clearProperty("maze.ansi");
            } else {
                System.setProperty("maze.ansi", previous);
            }
            output.close();
        }
    }


    private static void testDfsCompletionDoesNotClaimShortestPath() {
        Maze maze = createTestMaze();
        SearchResult result = MazeSolver.dfs(maze);
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        java.io.PrintStream output = new java.io.PrintStream(bytes);
        String previous = System.getProperty("maze.ansi");
        try {
            System.setProperty("maze.ansi", "false");
            TerminalRenderer.drawCompletionHeader("DFS", result, output);
            check(bytes.toString().contains("DFS route:"),
                    "DFS completion must not claim that its route is shortest.");
        } finally {
            if (previous == null) {
                System.clearProperty("maze.ansi");
            } else {
                System.setProperty("maze.ansi", previous);
            }
            output.close();
        }
    }

    private static void testTerminalAnimationCompletes() {
        Maze maze = createTestMaze();
        SearchResult result = MazeSolver.bfs(maze);
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        java.io.PrintStream output = new java.io.PrintStream(bytes);
        String previous = System.getProperty("maze.ansi");
        try {
            System.setProperty("maze.ansi", "true");
            MazeAnimator.animate(maze, result, "BFS", 0, output);
            String animation = bytes.toString();
            check(animation.contains("EXPLORATION COMPLETE"),
                    "Animation should finish on the solution frame.");
            check(animation.contains("SHORTEST ROUTE"),
                    "BFS completion should identify its route as shortest.");
            check(animation.contains("STEP 1/"),
                    "Animation should show its current step.");
            check(animation.contains("DISC"),
                    "Animation should show discovered-cell metrics.");
            check(animation.contains("\u001B[?25l") && animation.contains("\u001B[?25h"),
                    "Animation should hide and restore the terminal cursor.");
            check(countOccurrences(animation, "\u001B[2J") == 1,
                    "Animation should clear the screen once at startup.");
            check(animation.contains("\u001B[7;7H"),
                    "The first maze cell should align inside the framed grid.");
            check(animation.contains("\u001B[6;6H+"),
                    "The animation should draw a visible top border below the two-line coordinate ruler.");
            check(animation.contains("\u001B[7;6H|"),
                    "The animation should draw the left wall border beside each row.");
            check(animation.contains("\u001B[7;21H|"),
                    "The animation should draw the right wall border after all cells.");
            check(!animation.contains("\u001B[7;1H\u001B[2K"),
                    "Drawing the row label must not clear the already painted maze cells.");
            check(animation.contains("\u001B[48;2;71;85;105m"),
                    "Walls should use a clearly visible slate-grey true-colour fill.");
            check(countOccurrences(animation, "\u001B[") > 50,
                    "Animation should use cursor positioning to repaint cells in place.");
            check(!animation.contains("======================================================================"),
                    "ANSI animation should not print scrolling snapshot separators.");
        } finally {
            if (previous == null) {
                System.clearProperty("maze.ansi");
            } else {
                System.setProperty("maze.ansi", previous);
            }
            output.close();
        }
    }

    private static void testTerminalAnimationSupportsAllSquarePresets() {
        String previous = System.getProperty("maze.ansi");
        String previousColumns = System.getProperty("maze.terminal.columns");
        try {
            System.setProperty("maze.ansi", "true");
            System.setProperty("maze.terminal.columns", "120");
            for (int size : new int[]{MazeGenerator.SMALL_SIZE,
                    MazeGenerator.MEDIUM_SIZE, MazeGenerator.LARGE_SIZE}) {
                Maze maze = MazeGenerator.generate(size, new Random(size * 3L));
                SearchResult result = MazeSolver.bfs(maze);
                java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
                java.io.PrintStream output = new java.io.PrintStream(bytes);
                MazeAnimator.animate(maze, result, "BFS", 0, output);
                String rendered = bytes.toString();
                check(rendered.contains("EXPLORATION COMPLETE"),
                        "Every square preset should complete its in-place animation.");
                check(rendered.contains("\u001B[?25h"),
                        "Every square preset should restore the terminal cursor.");
                check(rendered.contains("x"), "Animated frame should include row/column content.");
                output.close();
            }
        } finally {
            if (previous == null) {
                System.clearProperty("maze.ansi");
            } else {
                System.setProperty("maze.ansi", previous);
            }
            if (previousColumns == null) {
                System.clearProperty("maze.terminal.columns");
            } else {
                System.setProperty("maze.terminal.columns", previousColumns);
            }
        }
    }

    private static void testAnimationFallbackDoesNotFloodScrollback() {
        Maze maze = createTestMaze();
        SearchResult result = MazeSolver.bfs(maze);
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        java.io.PrintStream output = new java.io.PrintStream(bytes);
        String previous = System.getProperty("maze.ansi");
        try {
            System.setProperty("maze.ansi", "false");
            MazeAnimator.animate(maze, result, "BFS", 0, output);
            String rendered = bytes.toString();
            check(rendered.contains("ANSI-capable terminal"),
                    "Non-ANSI terminals should receive a clear explanation.");
            check(rendered.contains("EXPLORATION COMPLETE"),
                    "Non-ANSI fallback should show the final result.");
            check(!rendered.contains("STEP 001"),
                    "Non-ANSI fallback must not print fake scrolling animation frames.");
        } finally {
            if (previous == null) {
                System.clearProperty("maze.ansi");
            } else {
                System.setProperty("maze.ansi", previous);
            }
            output.close();
        }
    }

    private static void testTerminalAnimationHandlesNoPath() {
        char[][] grid = {
                "#######".toCharArray(),
                "# #   #".toCharArray(),
                "#######".toCharArray(),
                "#     #".toCharArray(),
                "#######".toCharArray()
        };
        Maze maze = new Maze(grid, new Cell(1, 1), new Cell(1, 5));
        SearchResult result = MazeSolver.bfs(maze);
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        java.io.PrintStream output = new java.io.PrintStream(bytes);
        String previous = System.getProperty("maze.ansi");
        try {
            System.setProperty("maze.ansi", "false");
            MazeAnimator.animate(maze, result, "BFS", 0, output);
            check(bytes.toString().contains("NO PATH EXISTS"),
                    "Animation should clearly report an unreachable destination.");
        } finally {
            if (previous == null) {
                System.clearProperty("maze.ansi");
            } else {
                System.setProperty("maze.ansi", previous);
            }
            output.close();
        }
    }

    private static void testMovementValidation() {
        Maze maze = createTestMaze();
        check(maze.isValidMove(new Cell(1, 1), new Cell(2, 1)), "Adjacent open cells should be a valid move.");
        check(!maze.isValidMove(new Cell(1, 1), new Cell(1, 2)), "Moving into a wall should be invalid.");
        check(!maze.isValidMove(new Cell(1, 1), new Cell(3, 1)), "A non-adjacent move should be invalid.");
        check(!maze.isValidMove(new Cell(-1, 0), new Cell(0, 0)), "Out-of-bounds movement should be invalid.");
    }

    private static void testSaveAndLoad() throws IOException {
        Maze original = createTestMaze();
        Path temporaryFile = Files.createTempFile("maze-solver-test-", ".txt");
        try {
            MazeFileManager.save(original, temporaryFile);
            Maze loaded = MazeFileManager.load(temporaryFile);
            check(loaded.getRows() == original.getRows(), "Loaded row count should match.");
            check(loaded.getCols() == original.getCols(), "Loaded column count should match.");
            check(loaded.getStart().equals(original.getStart()), "Loaded start should match.");
            check(loaded.getGoal().equals(original.getGoal()), "Loaded destination should match.");
            for (int r = 0; r < original.getRows(); r++) {
                for (int c = 0; c < original.getCols(); c++) {
                    check((loaded.getCell(r, c) == Maze.WALL) == (original.getCell(r, c) == Maze.WALL),
                            "Loaded wall layout should match.");
                }
            }
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    private static void testGeneratedMazeIsSolvable() {
        Maze generated = MazeGenerator.generate(MazeGenerator.MEDIUM_SIZE, new Random(42));
        check(generated.getRows() == generated.getCols(), "Generated maze must be square.");
        check(MazeSolver.bfs(generated).isFound(), "Generated maze must have a BFS route.");
        check(MazeSolver.dfs(generated).isFound(), "Generated maze must have a DFS route.");
    }

    private static void testBothGenerationAlgorithms() {
        for (MazeGenerationAlgorithm algorithm : MazeGenerationAlgorithm.values()) {
            for (int size : new int[]{MazeGenerator.SMALL_SIZE,
                    MazeGenerator.MEDIUM_SIZE, MazeGenerator.LARGE_SIZE}) {
                Maze maze = MazeGenerator.generate(size, algorithm, new Random(size * 71L));
                check(maze.getRows() == maze.getCols() && maze.getRows() == size,
                        "Both generators must preserve each square preset.");
                check(countReachableWalkableCells(maze) == countWalkableCells(maze),
                        "Both generators must produce fully connected corridors.");
                check(MazeSolver.bfs(maze).isFound() && MazeSolver.dfs(maze).isFound(),
                        "Both algorithms must produce mazes that BFS and DFS can solve.");
                check(hasAlternativeStartToGoalRoute(maze),
                        "Both generators must retain multiple start-to-goal routes.");
            }
        }
    }

    private static void testGenerationAlgorithmsProduceDifferentLayouts() {
        Maze backtracking = MazeGenerator.generate(MazeGenerator.MEDIUM_SIZE,
                MazeGenerationAlgorithm.RECURSIVE_BACKTRACKING, new Random(2026));
        Maze prim = MazeGenerator.generate(MazeGenerator.MEDIUM_SIZE,
                MazeGenerationAlgorithm.RANDOMIZED_PRIM, new Random(2026));
        boolean different = false;
        for (int row = 0; row < backtracking.getRows(); row++) {
            for (int col = 0; col < backtracking.getCols(); col++) {
                if (backtracking.getCell(row, col) != prim.getCell(row, col)) {
                    different = true;
                    break;
                }
            }
        }
        check(different, "The two generation strategies should produce distinct layouts for the same seed.");
    }

    private static void testGenerationTraceAndAnimation() {
        for (MazeGenerationAlgorithm algorithm : MazeGenerationAlgorithm.values()) {
            for (int size : new int[]{MazeGenerator.SMALL_SIZE,
                    MazeGenerator.MEDIUM_SIZE, MazeGenerator.LARGE_SIZE}) {
                MazeGenerationResult trace = MazeGenerator.generateWithSteps(size, algorithm,
                        new Random(42L + size + algorithm.ordinal()));
                check(!trace.steps().isEmpty(), "Generation should record carving events.");
                int previousOpenedCount = 0;
                for (MazeGenerationStep step : trace.steps()) {
                    check(step.activeCell() != null, "Every generation event should identify an active cell.");
                    check(!step.openedCells().isEmpty(), "Every generation event should open at least one cell.");
                    check(step.openedCellCount() > previousOpenedCount,
                            "Generation's cumulative opened-cell count should increase each event.");
                    previousOpenedCount = step.openedCellCount();
                    for (Cell cell : step.openedCells()) {
                        check(trace.maze().isInside(cell), "Generation event cells must remain inside the grid.");
                        check(trace.maze().isWalkable(cell), "Every recorded carved cell must be open in the final maze.");
                    }
                }
            }
        }
        MazeGenerationResult result = MazeGenerator.generateWithSteps(
                MazeGenerator.SMALL_SIZE, MazeGenerationAlgorithm.RANDOMIZED_PRIM, new Random(42));

        String previous = System.getProperty("maze.ansi");
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        java.io.PrintStream output = new java.io.PrintStream(bytes);
        try {
            System.setProperty("maze.ansi", "true");
            MazeAnimator.animateGeneration(result, 0, output);
            String rendered = bytes.toString();
            check(rendered.contains("GENERATION COMPLETE"), "Generation animation should finish cleanly.");
            check(rendered.contains("RANDOMIZED PRIM'S ALGORITHM"),
                    "Generation animation should identify its algorithm.");
            check(rendered.contains("\u001B[?25h"), "Generation animation must restore the terminal cursor.");
        } finally {
            if (previous == null) System.clearProperty("maze.ansi");
            else System.setProperty("maze.ansi", previous);
            output.close();
        }
    }

    private static void testInteractiveStepControls() {
        Maze maze = createTestMaze();
        SearchResult result = MazeSolver.bfs(maze);
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        java.io.PrintStream output = new java.io.PrintStream(bytes);
        String previous = System.getProperty("maze.ansi");
        try {
            System.setProperty("maze.ansi", "true");
            ConsoleInput scriptedInput = new ConsoleInput(
                    new java.io.StringReader("N\nN\nR\nP\nN\nQ\n"), output);
            MazeAnimator.animateInteractive(maze, result, "BFS", 0, scriptedInput, output);
            String rendered = bytes.toString();
            check(rendered.contains("STEP MODE // PAUSED"), "Step mode should start paused.");
            check(rendered.contains("// PAUSED"), "P should pause resumed autoplay.");
            check(rendered.contains("STOPPED BY USER"), "Q should stop the visualization.");
            check(rendered.contains("\u001B[?25h"), "Interactive animation must restore the cursor.");

            bytes.reset();
            ConsoleInput dfsInput = new ConsoleInput(new java.io.StringReader("N\nQ\n"), output);
            MazeAnimator.animateInteractive(maze, MazeSolver.dfs(maze), "DFS", 0, dfsInput, output);
            check(bytes.toString().contains("DFS // STEP 1/"),
                    "DFS step mode should advance one event when N is entered.");
        } finally {
            if (previous == null) System.clearProperty("maze.ansi");
            else System.setProperty("maze.ansi", previous);
            output.close();
        }
    }

    private static void testInteractiveResumeAutoplay() throws IOException {
        Maze maze = createTestMaze();
        SearchResult result = MazeSolver.bfs(maze);
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        java.io.PrintStream output = new java.io.PrintStream(bytes);
        java.io.PipedWriter writer = new java.io.PipedWriter();
        java.io.PipedReader reader = new java.io.PipedReader(writer);
        String previous = System.getProperty("maze.ansi");
        try {
            System.setProperty("maze.ansi", "true");
            ConsoleInput scriptedInput = new ConsoleInput(reader, output);
            writer.write("R\n");
            writer.flush();
            MazeAnimator.animateInteractive(maze, result, "BFS", 0, scriptedInput, output);
            String rendered = bytes.toString();
            check(rendered.contains("EXPLORATION COMPLETE"),
                    "R should resume automatic playback until the search trace finishes.");
            check(rendered.contains("STEP 2/"),
                    "Resumed playback should advance beyond the first step automatically.");
        } finally {
            writer.close();
            if (previous == null) System.clearProperty("maze.ansi");
            else System.setProperty("maze.ansi", previous);
            output.close();
        }
    }

    private static int countWalkableCells(Maze maze) {
        int count = 0;
        for (int row = 0; row < maze.getRows(); row++) {
            for (int col = 0; col < maze.getCols(); col++) {
                if (maze.isWalkable(new Cell(row, col))) count++;
            }
        }
        return count;
    }

    private static void testSquareMazePresets() {
        int[] sizes = {MazeGenerator.SMALL_SIZE, MazeGenerator.MEDIUM_SIZE, MazeGenerator.LARGE_SIZE};
        for (int size : sizes) {
            Maze maze = MazeGenerator.generate(size, new Random(size));
            check(maze.getRows() == size && maze.getCols() == size,
                    "Each preset must generate the requested square dimensions.");
            check(maze.getRows() == maze.getCols(), "Every generated maze must be square.");
        }
    }

    private static void testGeneratedMazeIsFullyConnectedAndHasLoops() {
        for (int size : new int[]{MazeGenerator.SMALL_SIZE, MazeGenerator.MEDIUM_SIZE, MazeGenerator.LARGE_SIZE}) {
            Maze maze = MazeGenerator.generate(size, new Random(size * 17L));
            int walkable = 0;
            int edges = 0;
            for (int row = 0; row < maze.getRows(); row++) {
                for (int col = 0; col < maze.getCols(); col++) {
                    Cell cell = new Cell(row, col);
                    if (maze.isWalkable(cell)) {
                        walkable++;
                        if (maze.isWalkable(new Cell(row, col + 1))) edges++;
                        if (maze.isWalkable(new Cell(row + 1, col))) edges++;
                    }
                }
            }
            int reachable = countReachableWalkableCells(maze);
            check(reachable == walkable, "Every carved corridor must be reachable; no isolated pockets.");
            check(edges - walkable + 1 > 0,
                    "Braided generation must add at least one loop for alternative routes.");
            check(MazeSolver.bfs(maze).isFound(), "BFS must find the destination in every preset.");
        }
    }

    private static int countReachableWalkableCells(Maze maze) {
        boolean[][] visited = new boolean[maze.getRows()][maze.getCols()];
        java.util.ArrayDeque<Cell> queue = new java.util.ArrayDeque<>();
        queue.add(maze.getStart());
        visited[maze.getStart().row()][maze.getStart().col()] = true;
        int count = 0;
        int[][] directions = {{-1, 0}, {0, 1}, {1, 0}, {0, -1}};
        while (!queue.isEmpty()) {
            Cell current = queue.remove();
            count++;
            for (int[] direction : directions) {
                Cell next = new Cell(current.row() + direction[0], current.col() + direction[1]);
                if (maze.isValidMove(current, next) && !visited[next.row()][next.col()]) {
                    visited[next.row()][next.col()] = true;
                    queue.add(next);
                }
            }
        }
        return count;
    }

    private static void testGeneratedMazeHasMultipleStartToGoalRoutes() {
        for (int size : new int[]{MazeGenerator.SMALL_SIZE, MazeGenerator.MEDIUM_SIZE, MazeGenerator.LARGE_SIZE}) {
            Maze maze = MazeGenerator.generate(size, new Random(size * 31L));
            check(hasAlternativeStartToGoalRoute(maze),
                    "The generator must provide at least two distinct routes from start to destination.");
        }
    }

    private static boolean hasAlternativeStartToGoalRoute(Maze maze) {
        SearchResult shortest = MazeSolver.bfs(maze);
        if (!shortest.isFound()) {
            return false;
        }
        for (int index = 1; index < shortest.getPath().size() - 1; index++) {
            Cell blockedCell = shortest.getPath().get(index);
            char[][] modified = maze.copyCells();
            modified[blockedCell.row()][blockedCell.col()] = Maze.WALL;
            Maze alternateMaze = new Maze(modified, maze.getStart(), maze.getGoal());
            if (MazeSolver.bfs(alternateMaze).isFound()) {
                return true;
            }
        }
        return false;
    }

    private static void testComparisonOverlayShowsBothRoutes() {
        Maze maze = MazeGenerator.generate(MazeGenerator.MEDIUM_SIZE, new Random(42));
        SearchResult bfs = MazeSolver.bfs(maze);
        SearchResult dfs = MazeSolver.dfs(maze);
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        java.io.PrintStream output = new java.io.PrintStream(bytes);
        String previous = System.getProperty("maze.ansi");
        try {
            System.setProperty("maze.ansi", "false");
            TerminalRenderer.displayComparison(maze, bfs.getPath(), dfs.getPath(), output);
            String rendered = bytes.toString();
            check(rendered.contains("BB BFS path"), "Comparison legend must identify BFS-only cells.");
            check(rendered.contains("DD DFS path"), "Comparison legend must identify DFS-only cells.");
            check(rendered.contains("BD shared path"), "Comparison legend must identify shared cells.");
            check(rendered.contains("BB") && rendered.contains("DD"),
                    "A seeded medium maze should show distinct BFS-only and DFS-only cells.");
            check(rendered.contains("[]"), "Comparison must retain wall cells.");
        } finally {
            if (previous == null) {
                System.clearProperty("maze.ansi");
            } else {
                System.setProperty("maze.ansi", previous);
            }
            output.close();
        }
    }

    private static void testComparisonUsesDistinctAnsiPathColors() {
        Maze maze = MazeGenerator.generate(MazeGenerator.MEDIUM_SIZE, new Random(42));
        SearchResult bfs = MazeSolver.bfs(maze);
        SearchResult dfs = MazeSolver.dfs(maze);
        check(!bfs.getPath().equals(dfs.getPath()), "Seeded comparison maze should produce different routes.");
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        java.io.PrintStream output = new java.io.PrintStream(bytes);
        String previous = System.getProperty("maze.ansi");
        try {
            System.setProperty("maze.ansi", "true");
            TerminalRenderer.displayComparison(maze, bfs.getPath(), dfs.getPath(), output);
            String rendered = bytes.toString();
            check(rendered.contains("\u001B[48;2;6;182;212m"), "BFS-only route should use cyan.");
            check(rendered.contains("\u001B[48;2;217;70;155m"), "DFS-only route should use magenta.");
            check(rendered.contains("\u001B[48;2;234;179;8m"), "Shared route should use gold.");
        } finally {
            if (previous == null) {
                System.clearProperty("maze.ansi");
            } else {
                System.setProperty("maze.ansi", previous);
            }
            output.close();
        }
    }

    private static void testPerformanceComparisonIsFormatted() {
        Maze maze = MazeGenerator.generate(MazeGenerator.MEDIUM_SIZE, new Random(42));
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        java.io.PrintStream output = new java.io.PrintStream(bytes);
        String previous = System.getProperty("maze.ansi");
        try {
            System.setProperty("maze.ansi", "false");
            MazePerformance.compare(maze, output);
            String report = bytes.toString();
            check(report.contains("BFS vs DFS COMPARISON"), "Report should identify the comparison.");
            check(report.contains("PERFORMANCE SUMMARY"), "Report should include a metrics table.");
            check(report.contains("Path moves") && report.contains("Avg. time")
                            && report.contains("Min. time") && report.contains("Max. time"),
                    "Metrics table should align path length and timing columns.");
            check(report.contains("BFS and DFS selected different routes")
                            || report.contains("Both searches selected the same route"),
                    "Report should state whether the selected routes differ.");
        } finally {
            if (previous == null) {
                System.clearProperty("maze.ansi");
            } else {
                System.setProperty("maze.ansi", previous);
            }
            output.close();
        }
    }

    private static void testEveryColumnCoordinateIsDisplayed() {
        Maze maze = MazeGenerator.generate(MazeGenerator.LARGE_SIZE, new Random(7));
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        java.io.PrintStream output = new java.io.PrintStream(bytes);
        String previous = System.getProperty("maze.ansi");
        java.io.PrintStream previousOut = System.out;
        try {
            System.setProperty("maze.ansi", "false");
            System.setOut(output);
            maze.display();
            String rendered = bytes.toString();
            String[] lines = rendered.split("\\R");
            check(lines.length > 2, "Maze rendering should include a two-row column ruler.");
            check(lines[0].contains("3 "), "The tens row must show the tens digit for column 30.");
            check(lines[1].contains("0 "), "The ones row must show the ones digit for column 30.");
            check(lines[1].contains("9 "), "The ones row must display every column's units digit.");
        } finally {
            System.setOut(previousOut);
            if (previous == null) {
                System.clearProperty("maze.ansi");
            } else {
                System.setProperty("maze.ansi", previous);
            }
            output.close();
        }
    }

    private static void testManyGeneratedMazesWithBothAlgorithms() {
        Random random = new Random(20261215);
        int[] sizes = {MazeGenerator.SMALL_SIZE, MazeGenerator.MEDIUM_SIZE, MazeGenerator.LARGE_SIZE};
        for (MazeGenerationAlgorithm generationAlgorithm : MazeGenerationAlgorithm.values()) {
            for (int sample = 0; sample < 120; sample++) {
                int size = sizes[sample % sizes.length];
                Maze maze = MazeGenerator.generate(size, generationAlgorithm, random);
                check(maze.getRows() == maze.getCols(), "Randomly generated mazes must remain square.");

                SearchResult bfs = MazeSolver.bfs(maze);
                SearchResult dfs = MazeSolver.dfs(maze);
                check(bfs.isFound(), "BFS should solve every generated maze.");
                check(dfs.isFound(), "DFS should solve every generated maze.");
                check(bfs.getPathLength() <= dfs.getPathLength(),
                        "BFS path cannot be longer than a valid DFS path.");
                assertLegalPath(maze, bfs.getPath());
                assertLegalPath(maze, dfs.getPath());
                check(hasAlternativeStartToGoalRoute(maze),
                        "Every generator must produce more than one possible start-to-goal route.");
            }
        }
    }

    private static int countOccurrences(String text, String needle) {
        int count = 0;
        int from = 0;
        while ((from = text.indexOf(needle, from)) >= 0) {
            count++;
            from += needle.length();
        }
        return count;
    }

    private static void assertLegalPath(Maze maze, List<Cell> path) {
        for (int i = 1; i < path.size(); i++) {
            check(maze.isValidMove(path.get(i - 1), path.get(i)),
                    "A generated solution path must only contain legal moves.");
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
