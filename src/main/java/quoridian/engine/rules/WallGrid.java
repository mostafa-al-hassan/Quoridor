package quoridian.engine.rules;

import java.util.Set;

import quoridian.engine.model.Orientation;
import quoridian.engine.model.Wall;

/**
 * Immutable view of wall coverage on the grid lines, read by both the
 * path-finder and the move-generator so the wall/edge rules live in one place.
 *
 * <p>A wall sits on a grid line between two cells and blocks a pawn from
 * crossing it. This class answers the two questions every mover needs:
 * whether the vertical edge below {@code (r,c)} is blocked, and whether the
 * horizontal edge right of {@code (r,c)} is blocked.</p>
 */
public final class WallGrid {

    /** Grid side length. Walls anchor in [0, SIZE-2] so a wall fits inside the board. */
    public static final int SIZE = 9;

    private final boolean[][] horiz; // horiz[r][c]: horizontal wall anchored at (r,c)
    private final boolean[][] vert;  // vert[r][c]: vertical wall anchored at (r,c)

    /** Builds the coverage view from the walls currently on the board. */
    public WallGrid(Set<Wall> walls) {
        this.horiz = new boolean[SIZE][SIZE];
        this.vert = new boolean[SIZE][SIZE];
        for (Wall w : walls) {
            if (w.orientation() == Orientation.H) {
                horiz[w.r()][w.c()] = true;
            } else {
                vert[w.r()][w.c()] = true;
            }
        }
    }

    /**
     * Is the vertical edge between {@code (r,c)} and {@code (r+1,c)} blocked?
     * A horizontal wall anchored at {@code (r,c)} or {@code (r,c-1)} spans it.
     * Edges off the board are never blocked.
     */
    public boolean blocksVerticalEdge(int r, int c) {
        if (r < 0 || r > SIZE - 2 || c < 0 || c > SIZE - 1) {
            return false;
        }
        if (horiz[r][c]) {
            return true;
        }
        return c - 1 >= 0 && horiz[r][c - 1];
    }

    /**
     * Is the horizontal edge between {@code (r,c)} and {@code (r,c+1)} blocked?
     * A vertical wall anchored at {@code (r,c)} or {@code (r-1,c)} spans it.
     * Edges off the board are never blocked.
     */
    public boolean blocksHorizontalEdge(int r, int c) {
        if (r < 0 || r > SIZE - 1 || c < 0 || c > SIZE - 2) {
            return false;
        }
        if (vert[r][c]) {
            return true;
        }
        return r - 1 >= 0 && vert[r - 1][c];
    }
}
