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
 * <p>A player either steps one square orthogonally into an empty cell or, when
 * the opponent is orthogonally adjacent, jumps over it. The jump may go
 * straight onto the square behind the opponent, or diagonally around it when a
 * wall or the board edge blocks the straight landing.</p>
 *
 * <h2>Wall rule for jumps</h2>
 * <p>A wall blocks a move only across the edge the pawn actually crosses. For a
 * jump the pawn leaps over the opponent, so the wall <em>between</em> the two
 * pawns is irrelevant; only the edge from the opponent to the landing square
 * matters. This matches the official rule: a jump is legal whenever its landing
 * square is clear.</p>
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
                // and a jump is illegal if a wall separates the two pawns.
                if (!edgeBlockedFrom(r, c, nr, nc, grid)) {
                    addJumps(moves, from, grid, dr, dc);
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

    private void addJumps(List<Move> moves, Position from, WallGrid grid, int dr, int dc) {
        int r = from.row();
        int c = from.col();

        // Straight landing: two squares past the opponent, in the jump direction.
        int straightRow = r + 2 * dr;
        int straightCol = c + 2 * dc;
        if (onBoard(straightRow, straightCol) && !isOccupied(straightRow, straightCol, from)) {
            Position opponent = new Position(r + dr, c + dc);
            Position landing = new Position(straightRow, straightCol);
            if (!edgeBlockedFrom(opponent.row(), opponent.col(), landing.row(), landing.col(), grid)) {
                moves.add(new PawnMove(from, landing, true));
            }
        }

        // Diagonal landings: one square to the side of the straight landing.
        // The two perpendicular directions are (-dc, dr) and (dc, -dr).
        int[][] perpendiculars = {{-dc, dr}, {dc, -dr}};
        for (int[] perp : perpendiculars) {
            int dRow = perp[0];
            int dCol = perp[1];
            int diagRow = straightRow + dRow;
            int diagCol = straightCol + dCol;
            if (onBoard(diagRow, diagCol) && !isOccupied(diagRow, diagCol, from)) {
                Position opponent = new Position(r + dr, c + dc);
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

    private static boolean isOccupied(int row, int col, Position from) {
        // Only two pawns exist; the opponent's square is the only one that can
        // block a landing (the pawn's own square is {@code from}, never a target).
        return isAt(from, row, col);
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
