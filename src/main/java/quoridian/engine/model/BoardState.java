package quoridian.engine.model;

import java.util.List;
import java.util.Set;

/**
 * Immutable representation of a game position.
 *
 * <p>Everything is derived from these fields; the object is never mutated in
 * place. Search creates many states via {@link #clone()}, so cloning must be
 * cheap and safe.</p>
 */
public final class BoardState {

    private final List<Pawn> pawns;
    private final Set<Wall> walls;
    private final int[] wallsLeft;
    private final int currentPlayer;

    public BoardState(List<Pawn> pawns, Set<Wall> walls, int[] wallsLeft, int currentPlayer) {
        this.pawns = List.copyOf(pawns);
        this.walls = Set.copyOf(walls);
        this.wallsLeft = wallsLeft.clone();
        this.currentPlayer = currentPlayer;
    }

    public List<Pawn> pawns() {
        return pawns;
    }

    public Set<Wall> walls() {
        return walls;
    }

    public int[] wallsLeft() {
        return wallsLeft.clone();
    }

    public int currentPlayer() {
        return currentPlayer;
    }

    /**
     * A new independent state. Used by search, which creates and evaluates many
     * states; each clone is fully independent.
     *jj/
    public BoardState clone() {
        return new BoardState(pawns, walls, wallsLeft, currentPlayer);
    }

    /**
     * True if any pawn has reached its opposite base (goal) line.
     *
     * <p>A pawn wins the moment it stands on its {@link Pawn#goalRow() goal row};
     * each pawn carries its own, so this is checked per pawn.</p>
     */
    public boolean isTerminal() {
        for (Pawn p : pawns) {
            if (p.position().row() == p.goalRow()) {
                return true;
            }
        }
        return false;
    }

    /**
     * The player whose pawn has reached the goal line, or {@code null} if the
     * game is still in progress. At most one pawn can be on its goal row in a
     * legal game, since players alternate turns.</p>
     */
    public Player winner() {
        for (Pawn p : pawns) {
            if (p.position().row() == p.goalRow()) {
                return p.player();
            }
        }
        return null;
    }
}
