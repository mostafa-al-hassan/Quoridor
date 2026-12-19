package quoridian.engine.rules.interfaces;

import quoridian.engine.model.*;

/**
 * Detects terminal states and winners. Pure.
 *
 * <p>Called after each move to test whether a win has been reached.</p>
 */
public interface WinCondition {

    boolean isTerminal(BoardState state);

    Player winner(BoardState state);
}
