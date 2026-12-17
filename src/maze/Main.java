package maze;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;

/** Console menu for generating, displaying, solving, saving and loading mazes. */
public final class Main {
    private static final int DEFAULT_SIZE = MazeGenerator.MEDIUM_SIZE;
    private static final Path SAVED_MAZES_DIRECTORY = Path.of("saved mazes");
    private static final String DEFAULT_LOAD_FILE = "data/sample-maze.txt";
    private static final DateTimeFormatter SAVE_TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");

    private final ConsoleInput consoleInput = new ConsoleInput();
    private Maze maze = MazeGenerator.generate(DEFAULT_SIZE, new Random());

    public static void main(String[] args) {
        new Main().run();
    }

    private void run() {
        System.out.println("============================================");
        System.out.println("          RANDOM MAZE SOLVER (JAVA)");
        System.out.println("============================================");
        System.out.println("A random square maze has been generated. Select an option below.");

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Enter choice: ", -1);
            if (consoleInput.isEndOfInput()) {
                running = false;
                continue;
            }
            try {
                switch (choice) {
                    case 1 -> generateMaze();
                    case 2 -> maze.display();
                    case 3 -> solveWithBfs();
                    case 4 -> solveWithDfs();
                    case 5 -> MazePerformance.compare(maze, System.out);
                    case 6 -> saveMaze();
                    case 7 -> loadMaze();
                    case 8 -> changePositions();
                    case 9 -> animateWithBfs();
                    case 10 -> animateWithDfs();
                    case 11 -> generateMazeWithAnimation();
                    case 12 -> stepByStepBfs();
                    case 13 -> stepByStepDfs();
                    case 0 -> running = false;
                    default -> System.out.println("Invalid choice. Select a number from 0 to 13.");
                }
            } catch (IllegalArgumentException ex) {
                System.out.println("Input error: " + ex.getMessage());
            } catch (IOException ex) {
                System.out.println("File error: " + ex.getMessage());
            }
        }
        System.out.println("Maze Solver closed. Goodbye!");
    }

    private void printMenu() {
        System.out.println("\n--------------- MAIN MENU ----------------");
        System.out.println("1. Generate a new random maze");
        System.out.println("2. Display maze");
        System.out.println("3. Find shortest path using BFS");
        System.out.println("4. Find a valid path using DFS");
        System.out.println("5. Compare BFS and DFS performance");
        System.out.println("6. Save maze in the 'saved mazes' folder");
        System.out.println("7. Load maze from a text file");
        System.out.println("8. Change start and destination positions");
        System.out.println("9. Watch BFS exploration animation");
        System.out.println("10. Watch DFS exploration animation");
        System.out.println("11. Watch maze generation animation");
        System.out.println("12. Step-by-step BFS (pause/resume/next)");
        System.out.println("13. Step-by-step DFS (pause/resume/next)");
        System.out.println("0. Exit");
        System.out.println("-------------------------------------------");
    }

    private void generateMaze() {
        int size = readMazeSize();
        MazeGenerationAlgorithm algorithm = readGenerationAlgorithm();
        maze = MazeGenerator.generate(size, algorithm, new Random());
        System.out.printf("New %d x %d maze generated using %s.%n",
                size, size, algorithm.getDisplayName());
        maze.display();
    }

    private void generateMazeWithAnimation() {
        int size = readMazeSize();
        MazeGenerationAlgorithm algorithm = readGenerationAlgorithm();
        long delay = readAnimationDelay();
        MazeGenerationResult generation = MazeGenerator.generateWithSteps(size, algorithm, new Random());
        maze = generation.maze();
        MazeAnimator.animateGeneration(generation, delay, System.out);
    }

    private int readMazeSize() {
        System.out.println("Choose a square maze size:");
        System.out.println("1. Small  (11 x 11)");
        System.out.println("2. Medium (21 x 21)");
        System.out.println("3. Large  (31 x 31)");
        int sizeChoice = readInt("Select size (default 2): ", 2);
        return switch (sizeChoice) {
            case 1 -> MazeGenerator.SMALL_SIZE;
            case 3 -> MazeGenerator.LARGE_SIZE;
            default -> MazeGenerator.MEDIUM_SIZE;
        };
    }

    private MazeGenerationAlgorithm readGenerationAlgorithm() {
        System.out.println("Choose maze-generation algorithm:");
        System.out.println("1. Recursive Backtracking (long winding corridors)");
        System.out.println("2. Randomized Prim's Algorithm (more branching structure)");
        int choice = readInt("Select algorithm (default 1): ", 1);
        return choice == 2
                ? MazeGenerationAlgorithm.RANDOMIZED_PRIM
                : MazeGenerationAlgorithm.RECURSIVE_BACKTRACKING;
    }

    private void solveWithBfs() {
        SearchResult result = MazeSolver.bfs(maze);
        printSearchResult("BFS", result);
        if (result.isFound()) {
            System.out.println("\nShortest solution path:");
            maze.displayWithPath(result.getPath());
        } else {
            System.out.println("No path exists from start to destination.");
        }
    }

    private void solveWithDfs() {
        SearchResult result = MazeSolver.dfs(maze);
        printSearchResult("DFS", result);
        if (result.isFound()) {
            System.out.println("\nDFS solution path (not guaranteed to be shortest):");
            maze.displayWithPath(result.getPath());
        } else {
            System.out.println("No path exists from start to destination.");
        }
    }

    private void animateWithBfs() {
        long delay = readAnimationDelay();
        SearchResult result = MazeSolver.bfs(maze);
        MazeAnimator.animate(maze, result, "BFS", delay, System.out);
    }

    private void animateWithDfs() {
        long delay = readAnimationDelay();
        SearchResult result = MazeSolver.dfs(maze);
        MazeAnimator.animate(maze, result, "DFS", delay, System.out);
    }

    private void stepByStepBfs() {
        SearchResult result = MazeSolver.bfs(maze);
        MazeAnimator.animateInteractive(maze, result, "BFS", readAnimationDelay(), consoleInput, System.out);
    }

    private void stepByStepDfs() {
        SearchResult result = MazeSolver.dfs(maze);
        MazeAnimator.animateInteractive(maze, result, "DFS", readAnimationDelay(), consoleInput, System.out);
    }

    private long readAnimationDelay() {
        System.out.println("Animation speed:");
        System.out.println("1. Fast      (0 ms delay; redraw as quickly as possible)");
        System.out.println("2. Smooth    (18 ms per frame)");
        System.out.println("3. Cinematic (55 ms per frame)");
        int speed = readInt("Choose speed (default 2): ", 2);
        return switch (speed) {
            case 1 -> 0;
            case 3 -> 55;
            default -> 18;
        };
    }

    private void printSearchResult(String algorithm, SearchResult result) {
        System.out.println("\n--- " + algorithm + " result ---");
        System.out.println("Path found: " + result.isFound());
        System.out.println("Path length: " + result.getPathLength() + " moves");
        System.out.println("Visited cells: " + result.getVisitedCells());
        System.out.println("Execution time: " + result.getElapsedNanos() + " ns");
    }

    private void saveMaze() throws IOException {
        Files.createDirectories(SAVED_MAZES_DIRECTORY);
        String timestamp = LocalDateTime.now().format(SAVE_TIMESTAMP);
        Path path = SAVED_MAZES_DIRECTORY.resolve("maze-" + timestamp + ".txt");
        int suffix = 1;
        while (Files.exists(path)) {
            path = SAVED_MAZES_DIRECTORY.resolve("maze-" + timestamp + "-" + suffix++ + ".txt");
        }
        MazeFileManager.save(maze, path);
        System.out.println("Maze saved successfully: " + path.toAbsolutePath());
    }

    private void loadMaze() throws IOException {
        String enteredPath = readLine("Load path (Enter for " + DEFAULT_LOAD_FILE + "): ");
        Path path = Path.of(enteredPath.isBlank() ? DEFAULT_LOAD_FILE : enteredPath.trim());
        maze = MazeFileManager.load(path);
        System.out.println("Maze loaded successfully.");
        maze.display();
    }

    private void changePositions() {
        System.out.println("Positions use zero-based row and column indexes.");
        Cell newStart = readCell("New start");
        Cell newGoal = readCell("New destination");
        maze = maze.withPositions(newStart, newGoal);
        System.out.println("Start and destination updated.");
        maze.display();
    }

    private Cell readCell(String label) {
        int row = readInt(label + " row: ", Integer.MIN_VALUE);
        int col = readInt(label + " column: ", Integer.MIN_VALUE);
        if (row == Integer.MIN_VALUE || col == Integer.MIN_VALUE) {
            throw new IllegalArgumentException("Please enter valid integer coordinates.");
        }
        return new Cell(row, col);
    }

    private int readInt(String prompt, int defaultValue) {
        String value = readLine(prompt).trim();
        if (value.isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            System.out.println("Please enter a whole number.");
            return defaultValue;
        }
    }

    private String readLine(String prompt) {
        return consoleInput.readLine(prompt);
    }
}
