package quoridian.engine.rules;

import java.util.ArrayList;
import java.util.List;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Move;
import quoridian.engine.model.Pawn;
import quoridian.engine.model.PawnMove;
import quoridian.engine.model.Position;
import quoridian.engine.model.Wall;
import quoridian.engine.model.WallPlacement;
import quoridian.engine.rules.interfaces.LegalMoveGen;

/**
 * Legal move generator for pawns.
 *
 * <p>Implements the Quoridor pawn rules from the project spec (Section 2):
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

        // Diagonal landings: one square to either side of the straight landing.
        // Perpendicular directions to (dr, dc) are (-dc, dr) and (dc, -dr).
        int[][] perpendiculars = {{-dc, dr}, {dc, -dr}};
        for (int[] perp : perpendiculars) {
            int dRow = perp[0];
            int dCol = perp[1];
            int diagRow = straightRow + dRow;
            int diagCol = straightCol + dCol;
            if (onBoard(diagRow, diagCol) && !isOccupied(diagRow, diagCol, state)) {
                // The pawn exits from the opponent's square toward the side cell.
                Position exitFrom = new Position(opponent.row() + dRow, opponent.col() + dCol);
                if (!edgeBlockedFrom(opponent.row(), opponent.col(), exitFrom.row(), exitFrom.col(), grid)) {
                    moves.add(new PawnMove(from, new Position(diagRow, diagCol), true));
                }
            }
        }
    }

    // Phase 4: wall generation + validity (uses the path rule).

    @Override
    public List<WallPlacement> wallPlacements(BoardState state) {
        throw new UnsupportedOperationException("Phase 4: wall placement generation");
    }

    @Override
    public boolean isWallValid(BoardState state, Wall wall) {
        throw new UnsupportedOperationException("Phase 4: wall validity + path rule");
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
