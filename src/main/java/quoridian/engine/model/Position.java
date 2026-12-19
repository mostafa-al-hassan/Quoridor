package quoridian.engine.model;

/**
 * An immutable (row, col) coordinate on the 9x9 grid.
 *
 * <p>Grid coordinates: square (r, c) with r, c in [0, 8]. Pawns move between
 * squares; walls sit on the grid lines between squares (see {@link Wall}).</p>
 */
public record Position(int row, int col) {
}
