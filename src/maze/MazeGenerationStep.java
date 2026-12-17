package maze;

import java.util.List;

/** One generation event describing the physical grid cells carved in that event. */
public record MazeGenerationStep(
        Cell activeCell,
        List<Cell> openedCells,
        String description,
        int openedCellCount) {

    public MazeGenerationStep {
        openedCells = List.copyOf(openedCells);
        if (description == null) {
            description = "Carving passage";
        }
    }
}
