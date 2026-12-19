package quoridian.engine.model;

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
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
