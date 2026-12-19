package quoridian.engine.rules.interfaces;

import java.util.List;

import quoridian.engine.model.*;

/**
 * Generates legal moves for a given state. Pure: it never mutates the state.
 *
 * <p>This is the move-generation contract shared by the engine, the AI, and the
 * GUI. Implement it once and reuse it everywhere.</p>
 */
public interface LegalMoveGen {

    /** All legal orthogonal moves + jumps for the current player's pawn. */
    List<Move> pawnMoves(BoardState state);

    /** All legal wall placements for the current player, respecting the rules. */
    List<WallPlacement> wallPlacements(BoardState state);

    /** True if the given wall can be placed without breaking the rules. */
    boolean isWallValid(BoardState state, Wall wall);
}
