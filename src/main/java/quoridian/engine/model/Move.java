package quoridian.engine.model;

/**
 * Abstract move. Concrete moves return the resulting state via {@link #apply}.
 *
 * <p>Moves are pure: {@code apply} never mutates the input state, it returns a
 * new {@link BoardState}.</p>
 */
public abstract class Move {

    public abstract BoardState apply(BoardState state);
}
