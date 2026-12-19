package quoridian.engine.rules.interfaces;

import quoridian.engine.model.*;

/**
 * The engine API that everyone else depends on.
 *
 * <p>{@code applyMove} validates and applies a move, returning a new immutable
 * {@link BoardState}. The engine holds no history; the caller decides whether
 * to keep states (e.g. the GUI for undo/redo).</p>
 */
public interface Game {

    BoardState applyMove(BoardState state, Move move);
}
