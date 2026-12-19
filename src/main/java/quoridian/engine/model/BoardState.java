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
     * TODO (Dev A): true if a pawn has reached the opposite base line.
     */
    public boolean isTerminal() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * TODO (Dev A): the winning player, or {@code null} if the game is not over.
     */
    public Player winner() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
