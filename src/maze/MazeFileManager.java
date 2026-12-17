package maze;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Reads and writes maze configurations in a small, human-readable text format. */
public final class MazeFileManager {
    private static final String FILE_HEADER = "MAZE_PROJECT_V1";

    private MazeFileManager() {
    }

    public static void save(Maze maze, Path file) throws IOException {
        Path absolutePath = file.toAbsolutePath();
        Path parent = absolutePath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        try (BufferedWriter writer = Files.newBufferedWriter(absolutePath)) {
            writer.write(FILE_HEADER);
            writer.newLine();
            writer.write(maze.getRows() + " " + maze.getCols());
            writer.newLine();
            writer.write(maze.getStart().row() + " " + maze.getStart().col());
            writer.newLine();
            writer.write(maze.getGoal().row() + " " + maze.getGoal().col());
            writer.newLine();

            for (int r = 0; r < maze.getRows(); r++) {
                StringBuilder row = new StringBuilder(maze.getCols());
                for (int c = 0; c < maze.getCols(); c++) {
                    row.append(maze.getCell(r, c) == Maze.WALL ? Maze.WALL : '.');
                }
                writer.write(row.toString());
                writer.newLine();
            }
        }
    }

    public static Maze load(Path file) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(file)) {
            String header = reader.readLine();
            if (!FILE_HEADER.equals(header)) {
                throw new IOException("Unsupported or invalid maze file header.");
            }

            int[] dimensions = parsePair(reader.readLine(), "maze dimensions");
            int rows = dimensions[0];
            int cols = dimensions[1];
            if (rows < 3 || cols < 3 || rows > 101 || cols > 101) {
                throw new IOException("Maze dimensions in the file are outside the supported range.");
            }

            int[] startValues = parsePair(reader.readLine(), "start position");
            int[] goalValues = parsePair(reader.readLine(), "destination position");
            char[][] grid = new char[rows][cols];

            for (int r = 0; r < rows; r++) {
                String line = reader.readLine();
                if (line == null || line.length() != cols) {
                    throw new IOException("Maze row " + r + " is missing or has an invalid width.");
                }
                for (int c = 0; c < cols; c++) {
                    char value = line.charAt(c);
                    if (value == Maze.WALL) {
                        grid[r][c] = Maze.WALL;
                    } else if (value == '.') {
                        grid[r][c] = Maze.OPEN;
                    } else {
                        throw new IOException("Invalid character in maze data at row " + r + ", column " + c + ".");
                    }
                }
            }

            try {
                return new Maze(grid,
                        new Cell(startValues[0], startValues[1]),
                        new Cell(goalValues[0], goalValues[1]));
            } catch (IllegalArgumentException ex) {
                throw new IOException("Maze data is invalid: " + ex.getMessage(), ex);
            }
        }
    }

    private static int[] parsePair(String line, String fieldName) throws IOException {
        if (line == null) {
            throw new IOException("Missing " + fieldName + " in maze file.");
        }
        String[] parts = line.trim().split("\\s+");
        if (parts.length != 2) {
            throw new IOException("Invalid " + fieldName + " in maze file.");
        }
        try {
            return new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1])};
        } catch (NumberFormatException ex) {
            throw new IOException("Non-numeric value in " + fieldName + ".", ex);
        }
    }
}
