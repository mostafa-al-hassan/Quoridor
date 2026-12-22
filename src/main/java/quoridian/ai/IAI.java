package quoridian.ai;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Move;

/**
 * A computer player. Given a position, it returns the move it wants to play for
 * {@code state.currentPlayer()}.
 *
 * <p>Contract: the returned move is always legal in {@code state}. Implementations
 * are NOT thread-safe: use one instance per game / per thread (the GUI runs
 * {@link #chooseMove} inside a background JavaFX Task).</p>
 */
public interface IAI {

    /** Choose a legal move for the player to move in {@code state}. */
    Move chooseMove(BoardState state);

    /** Short display name, e.g. "Hard (alpha-beta + ID, 2000 ms)". */
    String name();

    /** Forget anything remembered from a previous game. Call when the game is reset. */
    default void newGame() {
    }

    /** Statistics of the most recent {@link #chooseMove} call (nodes, depth, time). */
    default SearchStats lastStats() {
        return SearchStats.NONE;
    }
}
