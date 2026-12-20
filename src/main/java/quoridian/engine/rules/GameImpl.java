package quoridian.engine.rules;

import java.util.List;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Move;
import quoridian.engine.model.PawnMove;
import quoridian.engine.model.WallPlacement;
import quoridian.engine.rules.interfaces.Game;
import quoridian.engine.rules.interfaces.LegalMoveGen;

/**
 * Orchestration layer: validates a move against the legal-move generator,
 * applies it, and hands the resulting immutable state back to the caller.
 *
 * <p>The engine holds no game history — the caller decides whether to keep the
 * states (e.g. the GUI for undo/redo, the AI for search). Every call returns a
 * fresh {@link BoardState}; the input is never mutated.</p>
 *
 * <p>Validation is enforced here, not in {@code apply}, so the AI, GUI and tests
 * all see the same rules: a {@link PawnMove} must appear in the current player's
 * {@link LegalMoveGen#pawnMoves}, and a {@link WallPlacement} must appear in the
 * current player's {@link LegalMoveGen#wallPlacements}.</p>
 */
public class GameImpl implements Game {

    private final LegalMoveGen legalMoveGen = new LegalMoveGenImpl();

    @Override
    public BoardState applyMove(BoardState state, Move move) {
        if (move instanceof PawnMove pawnMove) {
            validatePawn(state, pawnMove);
        } else if (move instanceof WallPlacement wallPlacement) {
            validateWall(state, wallPlacement);
        } else {
            throw new IllegalArgumentException("Unknown move type: " + move.getClass().getName());
        }

        return move.apply(state);
    }

    /** A pawn move must be one of the current player's legal pawn moves. */
    private void validatePawn(BoardState state, PawnMove pawnMove) {
        for (Move legal : legalMoveGen.pawnMoves(state)) {
            PawnMove m = (PawnMove) legal;
            if (m.from().equals(pawnMove.from()) && m.to().equals(pawnMove.to())) {
                return; // legal
            }
        }
        throw new IllegalArgumentException(
                "Illegal pawn move " + pawnMove.from() + "->" + pawnMove.to()
                        + " for player " + state.currentPlayer());
    }

    /** A wall placement must be one of the current player's legal wall placements. */
    private void validateWall(BoardState state, WallPlacement wallPlacement) {
        for (WallPlacement legal : legalMoveGen.wallPlacements(state)) {
            if (legal.wall().equals(wallPlacement.wall())) {
                return; // legal
            }
        }
        throw new IllegalArgumentException(
                "Illegal wall placement " + wallPlacement.wall()
                        + " for player " + state.currentPlayer());
    }

    /** Convenience: all legal moves (pawn steps/jumps + wall placements). */
    public List<Move> allLegalMoves(BoardState state) {
        List<Move> moves = new java.util.ArrayList<>();
        moves.addAll(legalMoveGen.pawnMoves(state));
        moves.addAll(legalMoveGen.wallPlacements(state));
        return moves;
    }
}
