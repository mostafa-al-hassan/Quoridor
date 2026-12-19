package quoridian.engine.rules;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Player;
import quoridian.engine.rules.interfaces.WinCondition;

/**
 * Win-condition detection.
 *
 * <p>A game ends the instant a pawn reaches its opposite base line. This is the
 * concrete implementation of {@link WinCondition} that the engine, AI and GUI
 * all depend on; it delegates to {@link BoardState}, which owns the goal-row
 * check so the rule lives in exactly one place.</p>
 */
public class WinConditionChecker implements WinCondition {

    @Override
    public boolean isTerminal(BoardState state) {
        return state.isTerminal();
    }

    @Override
    public Player winner(BoardState state) {
        return state.winner();
    }
}
