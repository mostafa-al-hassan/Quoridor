package quoridian.engine.rules;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Move;
import quoridian.engine.model.Orientation;
import quoridian.engine.model.Pawn;
import quoridian.engine.model.PawnMove;
import quoridian.engine.model.Position;
import quoridian.engine.model.Wall;
import quoridian.engine.model.WallPlacement;
import quoridian.engine.rules.interfaces.LegalMoveGen;

/**
 * Legal move generator for pawns.
 *
 * <p>Implements the Quoridor pawn rules:
 * <ul>
 *   <li>A pawn moves one square orthogonally (never diagonally) into an empty
 *       cell, blocked by walls, the board edge, or the opponent pawn.</li>
 *   <li>If the pawns are orthogonally adjacent and no wall blocks the jump, the
 *       pawn may jump straight over the opponent onto the square behind.</li>
 *   <li>If a wall or the board edge blocks the straight jump, the pawn may jump
 *       diagonally to either side of the opponent.</li>
 * </ul>
 *
 * <p>A wall blocks a move only across the edge actually crossed. For a jump the
 * pawn leaps over the opponent, so the wall between the two pawns does not
 * matter for the landing — but it does prevent the jump from being initiated
 * at all (a wall between the pawns blocks the jump itself). Only the edge from
 * the opponent's square to the landing square matters for whether the landing
 * is legal.</p>
 */
public class LegalMoveGenImpl implements LegalMoveGen {

    /** Orthogonal directions as (dRow, dCol). */
    private static final int[][] DIRECTIONS = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

    @Override
    public List<Move> pawnMoves(BoardState state) {
        List<Move> moves = new ArrayList<>();
        Pawn me = pawnOf(state, state.currentPlayer());
        Position from = me.position();
        WallGrid grid = new WallGrid(state.walls());
        Pawn other = opponentOf(state, me);

        int r = from.row();
        int c = from.col();

        for (int[] dir : DIRECTIONS) {
            int dr = dir[0];
            int dc = dir[1];
            int nr = r + dr;
            int nc = c + dc;
            if (!onBoard(nr, nc)) {
                continue;
            }

            if (isAt(other.position(), nr, nc)) {
                // Opponent sits on the adjacent square: only a jump is possible,
                // and a wall between the pawns blocks the jump entirely.
                if (!edgeBlockedFrom(r, c, nr, nc, grid)) {
                    addJumps(moves, from, state, grid, dr, dc);
                }
            } else {
                // Empty square: a normal step, allowed only if no wall blocks the edge.
                if (!edgeBlockedFrom(r, c, nr, nc, grid)) {
                    moves.add(new PawnMove(from, new Position(nr, nc), false));
                }
            }
        }

        return moves;
    }

    /**
     * Adds all legal jumps from {@code from} in direction {@code (dr, dc)} over
     * the adjacent opponent pawn.
     *
     * <p>The straight jump lands at {@code from + 2*(dr, dc)}. If that is blocked
     * by a wall or the board edge, diagonal landings at the two perpendicular
     * side squares are offered instead.</p>
     */
    private void addJumps(List<Move> moves, Position from, BoardState state, WallGrid grid, int dr, int dc) {
        int r = from.row();
        int c = from.col();
        Position opponent = new Position(r + dr, c + dc);

        // Straight landing: two squares past the opponent, in the jump direction.
        int straightRow = r + 2 * dr;
        int straightCol = c + 2 * dc;
        if (onBoard(straightRow, straightCol) && !isOccupied(straightRow, straightCol, state)
                && !edgeBlockedFrom(opponent.row(), opponent.col(), straightRow, straightCol, grid)) {
            moves.add(new PawnMove(from, new Position(straightRow, straightCol), true));
        }

        // Diagonal landings: one square to either side of the opponent (same row/column
        // as the opponent, not beyond it). Perpendicular directions to (dr, dc) are
        // (-dc, dr) and (dc, -dr).
        int[][] perpendiculars = {{-dc, dr}, {dc, -dr}};
        for (int[] perp : perpendiculars) {
            int dRow = perp[0];
            int dCol = perp[1];
            int diagRow = opponent.row() + dRow;
            int diagCol = opponent.col() + dCol;
            if (onBoard(diagRow, diagCol) && !isOccupied(diagRow, diagCol, state)
                    && !edgeBlockedFrom(opponent.row(), opponent.col(), diagRow, diagCol, grid)) {
                moves.add(new PawnMove(from, new Position(diagRow, diagCol), true));
            }
        }
    }

    @Override
    public List<WallPlacement> wallPlacements(BoardState state) {
        List<WallPlacement> placements = new ArrayList<>();
        int player = state.currentPlayer();
        if (state.wallsLeft()[player] <= 0) {
            return placements; // no walls left to place
        }

        // Try every possible wall anchor: H(r,c) and V(r,c) for r,c in [0, 7].
        for (int r = 0; r < WallGrid.SIZE - 1; r++) {
            for (int c = 0; c < WallGrid.SIZE - 1; c++) {
                Wall h = new Wall(Orientation.H, r, c);
                Wall v = new Wall(Orientation.V, r, c);
                if (isWallValid(state, h)) {
                    placements.add(new WallPlacement(h, player));
                }
                if (isWallValid(state, v)) {
                    placements.add(new WallPlacement(v, player));
                }
            }
        }

        return placements;
    }

    /**
     * True if {@code wall} can be placed on {@code state} without breaking the
     * Quoridor wall rules (Section 2 of the project spec):
     * <ul>
     *   <li>No overlap: the wall must not share any groove segment with an
     *       existing wall of the same orientation.</li>
     *   <li>No cross: the wall must not pass through the centre point of an
     *       existing wall of the opposite orientation.</li>
     *   <li>Path rule: after placing it, both players must still have a path to
     *       their goal row (checked with BFS).</li>
     * </ul>
     */
    @Override
    public boolean isWallValid(BoardState state, Wall wall) {
        // No overlap with existing walls of the same orientation.
        for (Wall existing : state.walls()) {
            if (existing.orientation() == wall.orientation() && overlaps(existing, wall)) {
                return false;
            }
            if (existing.orientation() != wall.orientation() && crosses(existing, wall)) {
                return false;
            }
        }

        // Path rule: placing this wall must not strand either player.
        Set<Wall> updated = new HashSet<>(state.walls());
        updated.add(wall);
        BoardState hypothetical = new BoardState(state.pawns(), updated, state.wallsLeft(), state.currentPlayer());
        BfsPathFinder finder = new BfsPathFinder();
        return finder.shortestPath(hypothetical, 0) != -1
                && finder.shortestPath(hypothetical, 1) != -1;
    }

    // --- wall overlap / crossing rules -------------------------------------

    /**
     * Two walls of the same orientation overlap if they share any groove
     * segment. H(r,c) covers edges below (r,c) and (r,c+1); V(r,c) covers
     * edges right of (r,c) and (r+1,c).
     */
    private static boolean overlaps(Wall a, Wall b) {
        if (a.orientation() == Orientation.H) {
            return a.r() == b.r() && Math.abs(a.c() - b.c()) <= 1;
        }
        return a.c() == b.c() && Math.abs(a.r() - b.r()) <= 1;
    }

    /**
     * Two walls of opposite orientations cross if they share a centre point.
     * H(r,c) crosses V(r,c) and V(r-1,c); equivalently V(r,c) crosses H(r,c),
     * H(r+1,c), H(r,c-1), H(r+1,c-1).
     */
    private static boolean crosses(Wall h, Wall v) {
        // Ensure h is horizontal, v is vertical.
        if (h.orientation() == Orientation.V) {
            Wall tmp = h;
            h = v;
            v = tmp;
        }
        // H(r,c) crosses V(r,c) and V(r-1,c): same column, same or one-above row.
        return v.c() == h.c() && (v.r() == h.r() || v.r() == h.r() - 1);
    }

    // --- helpers -----------------------------------------------------------

    private static Pawn pawnOf(BoardState state, int player) {
        for (Pawn p : state.pawns()) {
            if (p.player().ordinal() == player) {
                return p;
            }
        }
        throw new IllegalArgumentException("No pawn for player " + player);
    }

    private static Pawn opponentOf(BoardState state, Pawn me) {
        for (Pawn p : state.pawns()) {
            if (p != me) {
                return p;
            }
        }
        throw new IllegalArgumentException("No opponent pawn present");
    }

    private static boolean onBoard(int row, int col) {
        return row >= 0 && row < WallGrid.SIZE && col >= 0 && col < WallGrid.SIZE;
    }

    private static boolean isAt(Position pos, int row, int col) {
        return pos.row() == row && pos.col() == col;
    }

    /**
     * True if any pawn currently stands on {@code (row, col)}. Checks both
     * pawns on the board so landing-square occupancy is correct even if the
     * game later supports more players.
     */
    private static boolean isOccupied(int row, int col, BoardState state) {
        for (Pawn p : state.pawns()) {
            if (isAt(p.position(), row, col)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Is the shared edge between two orthogonally adjacent cells blocked by a
     * wall? The edge between {@code (r1,c1)} and {@code (r2,c2)} is horizontal
     * when the rows match and vertical otherwise.
     */
    private static boolean edgeBlockedFrom(int r1, int c1, int r2, int c2, WallGrid grid) {
        if (r1 == r2) {
            return grid.blocksHorizontalEdge(r1, Math.min(c1, c2));
        }
        return grid.blocksVerticalEdge(Math.min(r1, r2), c1);
    }
}
