# Random Maze Generator and Solver (Java)

A menu-driven Java console project that generates square mazes in a `char[][]` 2D array and solves them with Breadth-First Search (BFS) and Depth-First Search (DFS).

## Features

- Generates square, winding mazes using either **Randomized Recursive Backtracking** or **Randomized Prim's Algorithm**, followed by a braiding pass that creates loops and alternative routes.
- Animates maze generation in place, showing the walls being carved into corridors as each algorithm runs.
- Includes Small (11 x 11), Medium (21 x 21), and Large (31 x 31) presets.
- Keeps the outside boundary closed and places `S` and `E` at opposite inner corners.
- Displays every column coordinate in a two-row tens/ones ruler, aligned to the maze cells; row coordinates appear on the left.
- Uses BFS to find a shortest path and DFS to find a valid path.
- Animates the actual BFS/DFS search trace in place in ANSI-capable terminals.
- Provides an interactive BFS/DFS stepping mode with next-step, pause, resume-autoplay, and quit controls.
- Compares BFS and DFS on one shared maze: BFS-only cells are cyan, DFS-only cells are magenta, and cells shared by both routes are gold.
- Reports route length, visited cells, and average, minimum, and maximum execution time.
- Saves mazes automatically in a `saved mazes` folder; filenames are generated automatically.
- Loads existing maze text files, including the earlier sample format.
- Includes dependency-free automated tests.

## Requirements

- JDK 21 (the course handout lists JDK 21 LTS as a recommended platform).
- No third-party libraries or database setup are required.

## Run the project

### Windows PowerShell / Command Prompt

```powershell
.\run.bat
```

Or compile and run manually:

```powershell
javac -d out src\maze\*.java
java -Dmaze.ansi=true -cp out maze.Main
```

### macOS / Linux

```bash
chmod +x run.sh
./run.sh
```
##any comment
## Run tests

Windows: run `test.bat`.

macOS / Linux: run `./test.sh`.

The tests cover BFS shortest-path correctness, DFS route validity, unreachable destinations, automatic and interactive search animation, generation event traces and rendering, both maze-generation algorithms, distinct generator layouts, file save/load, square presets, full maze connectivity, loop creation, alternate start-to-goal routes, comparison output, and randomized generation across 240 seeded cases.

Expected result:

```text
All Maze Solver tests passed.
```

## Menu

| Option | Action |
|---|---|
| 1 | Generate a new random maze (select Small, Medium, or Large). |
| 2 | Display the current maze. |
| 3 | Solve using BFS and display its shortest path. |
| 4 | Solve using DFS and display its valid path. |
| 5 | Compare BFS and DFS paths on one maze and show a formatted performance table. |
| 6 | Save the maze automatically in `saved mazes/`. |
| 7 | Load a maze from a text file. |
| 8 | Change the start and destination positions. |
| 9 | Watch BFS exploration animation. |
| 10 | Watch DFS exploration animation. |
| 11 | Generate a maze with a live carving animation. |
| 12 | Step through BFS manually or resume autoplay. |
| 13 | Step through DFS manually or resume autoplay. |
| 0 | Exit. |

Coordinates are zero-based: the top-left cell is `(0, 0)`. The generated start is `(1, 1)` and the generated destination is `(size - 2, size - 2)`. Movement validation remains part of the search logic; it is not a separate menu option.

## Maze generation algorithms

The application offers two generation strategies. Both work on a logical grid embedded in the square `char[][]` display grid, both keep the outer border closed, and both run a braiding pass after creating a connected spanning tree.

### 1. Randomized Recursive Backtracking

1. Fill the square grid with walls.
2. Treat every second row and column as a logical maze cell.
3. Start at the top-left logical cell and push it onto a stack.
4. Randomly choose an unvisited neighbouring logical cell, open the wall between them, and push the new cell.
5. When the current cell has no unvisited neighbours, pop the stack and backtrack.
6. Continue until every logical cell has been visited.

This tends to create long, winding corridors.

### 2. Randomized Prim's Algorithm

1. Fill the square grid with walls and open the starting logical cell.
2. Add the walls connecting that cell to its unvisited neighbours to a frontier list.
3. Randomly select a frontier edge. If its destination cell is still unvisited, open the wall and the cell, mark it visited, and add its new frontier edges.
4. Discard frontier edges that lead to an already visited cell.
5. Continue until the frontier list is empty.

This tends to create more branching corridors and a different visual texture from Recursive Backtracking.

### Shared braiding stage

Both algorithms first create a connected spanning tree, which is a perfect maze with a unique route between any pair of logical cells. The project then opens several extra connections between branches attached at different points of the start-to-destination tree route. This guarantees alternative start-to-goal routes. A further controlled dead-end braiding pass opens selected neighbouring walls, retaining some dead ends while introducing more loops.

The generator therefore avoids isolated open cells, maintains connectivity, and does not use a wall-probability setting.

### Generation animation

Option 11 records every carving event and replays it in the terminal. The board starts as a wall-filled grid. As the selected algorithm runs, newly opened logical cells and connecting walls are repainted as open corridor tiles. The status lines show the selected algorithm, event progress, and carving action. The final maze becomes the current maze in the application.

## How the 2D arrays work

The maze is stored in `char[][] cells`. The first index is the row and the second is the column, so `cells[2][3]` means row 2, column 3.

The search creates two matching arrays:

- `boolean[][] visited` remembers which cells have already been discovered.
- `Cell[][] parent` remembers which cell first discovered another cell. Following parent references backward from the destination reconstructs the path.

The original maze grid is not overwritten while searching.

## BFS vs DFS

- **BFS** uses a FIFO queue. It explores by increasing distance from the start, so the first route found is shortest in this unweighted maze.
- **DFS** uses a LIFO stack. It follows one branch deeply before exploring alternatives. It returns a valid route when one exists, but does not guarantee the shortest route.
- The algorithms use the same legal-movement rules but different neighbor tie-breaking orders, making their exploration patterns and selected routes easier to compare.
- Visited cells are unique cells discovered by the search, including the start. Path length counts moves/edges, not the number of cells in the route.

## BFS vs DFS comparison display

Option 5 runs both searches on the current maze and draws the maze only once. BFS-only route cells are cyan, DFS-only route cells are magenta, and shared route cells are gold. Start and destination remain marked as `S` and `E`. A formatted table below the maze reports path moves, visited cells, and average, minimum, and maximum time. Timing uses 5 warm-up runs followed by 30 measured runs for each algorithm; timings are approximate and affected by JVM warm-up and system load.

## Terminal animation and interactive stepping

Options 9 and 10 animate the real BFS and DFS exploration traces automatically. The maze is drawn once, then changed cells are repainted in place using ANSI cursor positioning. Frontier cells are cyan, explored cells are blue, the active cell is amber, and the final route is green. The cursor is hidden during playback and restored afterward. The three speeds are Fast (0 ms), Smooth (18 ms), and Cinematic (55 ms).

Options 12 and 13 start the corresponding solver in **step mode**, initially paused. Type a command and press Enter:

| Command | Action |
|---|---|
| `N` or Enter | Advance exactly one search event, then remain paused. |
| `R` | Resume automatic playback. |
| `P` | Pause automatic playback. |
| `Q` | Stop the visualization early. |

While autoplay is running, the program checks for commands between frames, so `P`, `N`, and `Q` can interrupt playback. The search result is computed before replay; stepping controls the visualization of the recorded search events, not the underlying algorithm execution.

On Windows, run `run.bat` from Windows Terminal or the VS Code integrated Terminal, not the Debug Console or Output panel. The launcher enables ANSI support. If the terminal is too narrow for a selected preset, enlarge the terminal window or select a smaller maze.

## Save and load

Option 6 creates the `saved mazes` directory automatically when needed and writes a uniquely named file such as `maze-20261125-104500-123.txt`. It does not ask the user for a path or filename. Option 7 retains the existing load-path prompt so previously saved and externally supplied maze text files can still be loaded. The bundled `data/sample-maze.txt` is available as the default sample.

Each text file stores a version header, dimensions, start coordinates, destination coordinates, and one row per maze line. `#` represents a wall and `.` represents an open cell; start and destination are stored separately as coordinates.

## Project structure

```text
MazeSolverProject/
├── src/maze/
│   ├── Cell.java
│   ├── Main.java
│   ├── Maze.java
│   ├── MazeFileManager.java
│   ├── MazeGenerator.java
│   ├── MazeGenerationAlgorithm.java
│   ├── MazeGenerationStep.java
│   ├── MazeGenerationResult.java
│   ├── MazePerformance.java
│   ├── MazeSolver.java
│   ├── MazeAnimator.java
│   ├── TerminalRenderer.java
│   ├── ConsoleInput.java
│   ├── SearchStep.java
│   └── SearchResult.java
├── test/maze/MazeProjectTests.java
├── data/sample-maze.txt
├── saved mazes/README.txt
├── run.bat
├── run.sh
├── test.bat
├── test.sh
└── README.md
```

## Course-handout concept mapping

- **OOP and class design:** separate classes handle cells, maze data, generation, search, rendering, persistence, performance, and the console menu.
- **Multidimensional arrays:** maze cells, visited state, and parent links use 2D arrays.
- **Collections Framework:** BFS uses `Queue`; DFS and maze generation use `Deque`/`ArrayDeque` and lists.
- **File handling and exceptions:** maze persistence uses `BufferedReader`, `BufferedWriter`, `Path`, `Files`, and try-with-resources.
- **Lambda expressions and Stream API:** repeated timing measurements use `LongStream` and `LongSummaryStatistics`.
- **Testing and documentation:** a dependency-free test runner checks algorithm correctness, generated-maze connectivity and loops, path overlays, and file persistence.

The handout recommends JDBC and concurrency where appropriate. This project uses text-file persistence because maze configurations are small and do not require a relational database. The two search algorithms are run sequentially for a straightforward comparison, so concurrency is not necessary here.
