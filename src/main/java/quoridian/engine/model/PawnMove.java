package quoridian.engine.model;

import java.util.ArrayList;
import java.util.List;

/** A pawn move, optionally a jump over the opponent. */
public class PawnMove extends Move {

    private final Position from;
    private final Position to;
    private final boolean jumped;

    public PawnMove(Position from, Position to, boolean jumped) {
        this.from = from;
        this.to = to;
        this.jumped = jumped;
    }

    public Position from() {
        return from;
    }

    public Position to() {
        return to;
    }

    public boolean jumped() {
        return jumped;
    }

    @Override
    public BoardState apply(BoardState state) {
        // Find the current player's pawn and move it to the destination.
        // The caller (Game) has already validated that this move is legal.
        List<Pawn> newPawns = new ArrayList<>();
        for (Pawn p : state.pawns()) {
            if (p.player().ordinal() == state.currentPlayer()) {
                newPawns.add(new Pawn(to, p.player(), p.goalRow()));
            } else {
                newPawns.add(p);
            }
        }

        int nextPlayer = 1 - state.currentPlayer();
        return new BoardState(newPawns, state.walls(), state.wallsLeft(), nextPlayer);
    }
}
