package maze;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Queue;

/** Contains Breadth-First Search (BFS) and Depth-First Search (DFS) implementations. */
public final class MazeSolver {
    // Up, right, down, left. Both algorithms use the same movement rules.
    private static final int[][] DIRECTIONS = {
            {-1, 0}, {0, 1}, {1, 0}, {0, -1}
    };
    private static final int[] DFS_PUSH_ORDER = {1, 2, 3, 0};

    private MazeSolver() {
    }

    /** BFS explores by distance and therefore returns a shortest path in an unweighted maze. */
    public static SearchResult bfs(Maze maze) {
        long startedAt = System.nanoTime();
        boolean[][] visited = new boolean[maze.getRows()][maze.getCols()];
        Cell[][] parent = new Cell[maze.getRows()][maze.getCols()];
        Queue<Cell> queue = new ArrayDeque<>();
        List<SearchStep> steps = new ArrayList<>();

        Cell start = maze.getStart();
        Cell goal = maze.getGoal();
        queue.add(start);
        visited[start.row()][start.col()] = true;
        int visitedCount = 1;
        boolean found = false;

        while (!queue.isEmpty()) {
            Cell current = queue.remove();
            List<Cell> newlyDiscovered = new ArrayList<>();

            if (current.equals(goal)) {
                steps.add(new SearchStep(current, newlyDiscovered, visitedCount, queue.size()));
                found = true;
                break;
            }

            for (int[] direction : DIRECTIONS) {
                Cell next = new Cell(current.row() + direction[0], current.col() + direction[1]);
                if (maze.isValidMove(current, next) && !visited[next.row()][next.col()]) {
                    visited[next.row()][next.col()] = true;
                    parent[next.row()][next.col()] = current;
                    visitedCount++;
                    newlyDiscovered.add(next);
                    queue.add(next);
                }
            }
            steps.add(new SearchStep(current, newlyDiscovered, visitedCount, queue.size()));
        }

        List<Cell> path = found ? reconstructPath(parent, start, goal) : List.of();
        return new SearchResult(path, visitedCount, System.nanoTime() - startedAt, steps);
    }

    /** DFS returns a valid route if one is found; it does not guarantee the shortest route. */
    public static SearchResult dfs(Maze maze) {
        long startedAt = System.nanoTime();
        boolean[][] visited = new boolean[maze.getRows()][maze.getCols()];
        Cell[][] parent = new Cell[maze.getRows()][maze.getCols()];
        Deque<Cell> stack = new ArrayDeque<>();
        List<SearchStep> steps = new ArrayList<>();

        Cell start = maze.getStart();
        Cell goal = maze.getGoal();
        stack.push(start);
        visited[start.row()][start.col()] = true;
        int visitedCount = 1;
        boolean found = false;

        while (!stack.isEmpty()) {
            Cell current = stack.pop();
            List<Cell> newlyDiscovered = new ArrayList<>();

            if (current.equals(goal)) {
                steps.add(new SearchStep(current, newlyDiscovered, visitedCount, stack.size()));
                found = true;
                break;
            }

            // Stack is LIFO: pushing RIGHT, DOWN, LEFT, UP makes DFS explore
            // UP, LEFT, DOWN, RIGHT. BFS uses UP, RIGHT, DOWN, LEFT; distinct
            // tie-breaking makes their route choices easier to compare.
            for (int i : DFS_PUSH_ORDER) {
                int[] direction = DIRECTIONS[i];
                Cell next = new Cell(current.row() + direction[0], current.col() + direction[1]);
                if (maze.isValidMove(current, next) && !visited[next.row()][next.col()]) {
                    visited[next.row()][next.col()] = true;
                    parent[next.row()][next.col()] = current;
                    visitedCount++;
                    newlyDiscovered.add(next);
                    stack.push(next);
                }
            }
            steps.add(new SearchStep(current, newlyDiscovered, visitedCount, stack.size()));
        }

        List<Cell> path = found ? reconstructPath(parent, start, goal) : List.of();
        return new SearchResult(path, visitedCount, System.nanoTime() - startedAt, steps);
    }

    private static List<Cell> reconstructPath(Cell[][] parent, Cell start, Cell goal) {
        List<Cell> reversed = new ArrayList<>();
        Cell current = goal;
        while (current != null) {
            reversed.add(current);
            if (current.equals(start)) {
                break;
            }
            current = parent[current.row()][current.col()];
        }

        if (reversed.isEmpty() || !reversed.get(reversed.size() - 1).equals(start)) {
            return List.of();
        }

        List<Cell> path = new ArrayList<>(reversed.size());
        for (int i = reversed.size() - 1; i >= 0; i--) {
            path.add(reversed.get(i));
        }
        return path;
    }
}
