package maze;

import java.util.List;

/** Final maze plus the ordered carving events used by the generation animation. */
public record MazeGenerationResult(
        Maze maze,
        MazeGenerationAlgorithm algorithm,
        List<MazeGenerationStep> steps) {

    public MazeGenerationResult {
        steps = List.copyOf(steps);
    }
}
