package maze;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Generates connected, square braided mazes using two classical carving strategies. */
public final class MazeGenerator {
    public static final int SMALL_SIZE = 11;
    public static final int MEDIUM_SIZE = 21;
    public static final int LARGE_SIZE = 31;

    private static final double DEAD_END_BRAID_CHANCE = 0.25;
    private static final int[][] DIRECTIONS = {{-1, 0}, {0, 1}, {1, 0}, {0, -1}};

    private MazeGenerator() {
    }

    /** Backward-compatible default: Recursive Backtracking. */
    public static Maze generate(int size, Random random) {
        return generate(size, MazeGenerationAlgorithm.RECURSIVE_BACKTRACKING, random);
    }

    public static Maze generate(int size, MazeGenerationAlgorithm algorithm, Random random) {
        return generateWithSteps(size, algorithm, random).maze();
    }

    /** Generates a maze and records each carved passage for animation. */
    public static MazeGenerationResult generateWithSteps(
            int size, MazeGenerationAlgorithm algorithm, Random random) {
        validateArguments(size, algorithm, random);

        char[][] grid = new char[size][size];
        for (char[] row : grid) {
            Arrays.fill(row, Maze.WALL);
        }

        int logicalSize = (size - 1) / 2;
        boolean[][] visited = new boolean[logicalSize][logicalSize];
        Cell[][] parent = new Cell[logicalSize][logicalSize];
        List<MazeGenerationStep> steps = new ArrayList<>();
        Cell logicalStart = new Cell(0, 0);
        openLogicalCell(grid, logicalStart);
        visited[0][0] = true;
        recordStep(steps, new Cell(1, 1), List.of(new Cell(1, 1)),
                "Opening the entrance cell", 1);

        if (algorithm == MazeGenerationAlgorithm.RECURSIVE_BACKTRACKING) {
            generateByRecursiveBacktracking(grid, visited, parent, logicalSize, random, steps);
        } else {
            generateByRandomizedPrim(grid, visited, parent, logicalSize, random, steps);
        }

        Cell logicalGoal = new Cell(logicalSize - 1, logicalSize - 1);
        addGuaranteedStartToGoalLoops(grid, parent, logicalStart, logicalGoal,
                logicalSize, size, random, steps);
        addBraidingPassages(grid, logicalSize, random, steps);

        Cell start = new Cell(1, 1);
        Cell goal = new Cell(size - 2, size - 2);
        grid[start.row()][start.col()] = Maze.START;
        grid[goal.row()][goal.col()] = Maze.GOAL;
        Maze maze = new Maze(grid, start, goal);
        return new MazeGenerationResult(maze, algorithm, steps);
    }

    private static void validateArguments(int size, MazeGenerationAlgorithm algorithm, Random random) {
        if (size != SMALL_SIZE && size != MEDIUM_SIZE && size != LARGE_SIZE) {
            throw new IllegalArgumentException("Choose Small (11), Medium (21), or Large (31).");
        }
        if (algorithm == null || random == null) {
            throw new IllegalArgumentException("Generation algorithm and random source cannot be null.");
        }
    }

    /** Iterative implementation of recursive backtracking using a LIFO stack. */
    private static void generateByRecursiveBacktracking(char[][] grid, boolean[][] visited,
                                                        Cell[][] parent, int logicalSize,
                                                        Random random, List<MazeGenerationStep> steps) {
        ArrayDeque<Cell> stack = new ArrayDeque<>();
        stack.push(new Cell(0, 0));
        while (!stack.isEmpty()) {
            Cell current = stack.peek();
            List<Cell> unvisited = getUnvisitedNeighbors(current, visited, logicalSize);
            if (unvisited.isEmpty()) {
                stack.pop();
                continue;
            }

            Cell next = unvisited.get(random.nextInt(unvisited.size()));
            List<Cell> opened = carveConnection(grid, current, next);
            visited[next.row()][next.col()] = true;
            parent[next.row()][next.col()] = current;
            stack.push(next);
            recordStep(steps, toPhysical(next), opened,
                    "Backtracking: carved a new corridor", countOpened(steps) + opened.size());
        }
    }

    /** Randomized Prim: grow a connected tree by selecting random frontier edges. */
    private static void generateByRandomizedPrim(char[][] grid, boolean[][] visited,
                                                 Cell[][] parent, int logicalSize,
                                                 Random random, List<MazeGenerationStep> steps) {
        List<Edge> frontier = new ArrayList<>();
        addFrontierEdges(new Cell(0, 0), visited, logicalSize, frontier);

        while (!frontier.isEmpty()) {
            int selectedIndex = random.nextInt(frontier.size());
            Edge edge = frontier.remove(selectedIndex);
            Cell next = edge.to();
            if (visited[next.row()][next.col()]) {
                continue;
            }

            List<Cell> opened = carveConnection(grid, edge.from(), next);
            visited[next.row()][next.col()] = true;
            parent[next.row()][next.col()] = edge.from();
            recordStep(steps, toPhysical(next), opened,
                    "Prim: connected a random frontier cell", countOpened(steps) + opened.size());
            addFrontierEdges(next, visited, logicalSize, frontier);
        }
    }

    private static void addFrontierEdges(Cell from, boolean[][] visited, int size, List<Edge> frontier) {
        for (int[] direction : DIRECTIONS) {
            int row = from.row() + direction[0];
            int col = from.col() + direction[1];
            if (row >= 0 && row < size && col >= 0 && col < size && !visited[row][col]) {
                frontier.add(new Edge(from, new Cell(row, col)));
            }
        }
    }

    private static List<Cell> getUnvisitedNeighbors(Cell cell, boolean[][] visited, int size) {
        List<Cell> neighbors = new ArrayList<>(4);
        for (int[] direction : DIRECTIONS) {
            int row = cell.row() + direction[0];
            int col = cell.col() + direction[1];
            if (row >= 0 && row < size && col >= 0 && col < size && !visited[row][col]) {
                neighbors.add(new Cell(row, col));
            }
        }
        return neighbors;
    }

    private static void openLogicalCell(char[][] grid, Cell logicalCell) {
        Cell physical = toPhysical(logicalCell);
        grid[physical.row()][physical.col()] = Maze.OPEN;
    }

    /** Opens the intermediate wall and the destination logical cell. */
    private static List<Cell> carveConnection(char[][] grid, Cell from, Cell to) {
        Cell fromPhysical = toPhysical(from);
        Cell toPhysical = toPhysical(to);
        Cell wall = new Cell((fromPhysical.row() + toPhysical.row()) / 2,
                (fromPhysical.col() + toPhysical.col()) / 2);
        grid[wall.row()][wall.col()] = Maze.OPEN;
        grid[toPhysical.row()][toPhysical.col()] = Maze.OPEN;
        return List.of(wall, toPhysical);
    }

    private static Cell toPhysical(Cell logical) {
        return new Cell(logical.row() * 2 + 1, logical.col() * 2 + 1);
    }

    /** Adds cycles that connect different points on the original start-to-goal tree path. */
    private static void addGuaranteedStartToGoalLoops(char[][] grid, Cell[][] parent,
                                                       Cell start, Cell goal, int logicalSize,
                                                       int gridSize, Random random,
                                                       List<MazeGenerationStep> steps) {
        List<Cell> mainPath = new ArrayList<>();
        Cell current = goal;
        while (current != null) {
            mainPath.add(current);
            if (current.equals(start)) {
                break;
            }
            current = parent[current.row()][current.col()];
        }
        if (mainPath.isEmpty() || !mainPath.get(mainPath.size() - 1).equals(start)) {
            throw new IllegalStateException("Could not reconstruct the generator's spanning-tree route.");
        }

        int[][] pathIndex = new int[logicalSize][logicalSize];
        for (int[] row : pathIndex) {
            Arrays.fill(row, -1);
        }
        for (int index = 0; index < mainPath.size(); index++) {
            Cell cell = mainPath.get(index);
            pathIndex[cell.row()][cell.col()] = index;
        }

        List<Passage> candidates = new ArrayList<>();
        for (int row = 0; row < logicalSize; row++) {
            for (int col = 0; col < logicalSize; col++) {
                Cell logical = new Cell(row, col);
                if (col + 1 < logicalSize) {
                    addLoopCandidate(grid, parent, pathIndex, logicalSize,
                            logical, new Cell(row, col + 1), candidates);
                }
                if (row + 1 < logicalSize) {
                    addLoopCandidate(grid, parent, pathIndex, logicalSize,
                            logical, new Cell(row + 1, col), candidates);
                }
            }
        }
        if (candidates.isEmpty()) {
            throw new IllegalStateException("Could not create an alternate start-to-goal route.");
        }

        Collections.shuffle(candidates, random);
        int count = Math.min(candidates.size(), Math.max(2, gridSize / 4));
        for (int index = 0; index < count; index++) {
            Cell wall = candidates.get(index).wall();
            grid[wall.row()][wall.col()] = Maze.OPEN;
            recordStep(steps, wall, List.of(wall),
                    "Braiding: opened an alternate route", countOpened(steps) + 1);
        }
    }

    private static void addLoopCandidate(char[][] grid, Cell[][] parent, int[][] pathIndex,
                                         int logicalSize, Cell from, Cell to,
                                         List<Passage> candidates) {
        if (Math.abs(from.row() - to.row()) + Math.abs(from.col() - to.col()) != 1) {
            return;
        }
        int fromAttachment = findMainPathAttachment(from, parent, pathIndex);
        int toAttachment = findMainPathAttachment(to, parent, pathIndex);
        if (fromAttachment < 0 || toAttachment < 0 || fromAttachment == toAttachment) {
            return;
        }
        Cell fromPhysical = toPhysical(from);
        Cell toPhysical = toPhysical(to);
        Cell wall = new Cell((fromPhysical.row() + toPhysical.row()) / 2,
                (fromPhysical.col() + toPhysical.col()) / 2);
        if (grid[wall.row()][wall.col()] == Maze.WALL) {
            candidates.add(new Passage(wall));
        }
    }

    private static int findMainPathAttachment(Cell cell, Cell[][] parent, int[][] pathIndex) {
        Cell current = cell;
        while (current != null) {
            int index = pathIndex[current.row()][current.col()];
            if (index >= 0) {
                return index;
            }
            current = parent[current.row()][current.col()];
        }
        return -1;
    }

    /** Braids selected dead ends while preserving many remaining dead ends. */
    private static void addBraidingPassages(char[][] grid, int logicalSize,
                                            Random random, List<MazeGenerationStep> steps) {
        for (int row = 0; row < logicalSize; row++) {
            for (int col = 0; col < logicalSize; col++) {
                Cell logical = new Cell(row, col);
                Cell physical = toPhysical(logical);
                List<Cell> closedWalls = new ArrayList<>(4);
                int openNeighbors = 0;
                for (int[] direction : DIRECTIONS) {
                    int nextRow = row + direction[0];
                    int nextCol = col + direction[1];
                    if (nextRow < 0 || nextRow >= logicalSize || nextCol < 0 || nextCol >= logicalSize) {
                        continue;
                    }
                    int wallRow = physical.row() + direction[0];
                    int wallCol = physical.col() + direction[1];
                    if (grid[wallRow][wallCol] == Maze.WALL) {
                        closedWalls.add(new Cell(wallRow, wallCol));
                    } else {
                        openNeighbors++;
                    }
                }
                if (openNeighbors == 1 && !closedWalls.isEmpty()
                        && random.nextDouble() < DEAD_END_BRAID_CHANCE) {
                    Cell wall = closedWalls.get(random.nextInt(closedWalls.size()));
                    grid[wall.row()][wall.col()] = Maze.OPEN;
                    recordStep(steps, wall, List.of(wall),
                            "Braiding: reduced a dead end", countOpened(steps) + 1);
                }
            }
        }
    }

    private static void recordStep(List<MazeGenerationStep> steps, Cell current,
                                   List<Cell> opened, String description, int openedCount) {
        steps.add(new MazeGenerationStep(current, opened, description, openedCount));
    }

    private static int countOpened(List<MazeGenerationStep> steps) {
        return steps.stream().mapToInt(step -> step.openedCells().size()).sum();
    }

    private record Edge(Cell from, Cell to) {
    }

    private record Passage(Cell wall) {
    }
}
