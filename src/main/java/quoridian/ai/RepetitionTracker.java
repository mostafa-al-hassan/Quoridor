package quoridian.ai;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Position;
import quoridian.engine.model.Wall;

/**
 * Stops the AI from "dithering": stepping back and forth between two squares while the walls
 * on the board do not change.
 *
 * <p>With the walls fixed, a shortest path never visits the same square twice, so returning
 * to a square (with the same walls) is never progress. A deep search can still prefer it
 * because it assumes the opponent will keep placing walls and sees "waiting" as safer than
 * advancing (a horizon effect). This class remembers the (walls, my pawn square) pairs the AI
 * has already reached and charges a growing penalty at the ROOT for moving to one again, so a
 * cycle always breaks after a few turns. It never touches the search below the root, so
 * minimax / alpha-beta results are unchanged when there is no history.</p>
 */
final class RepetitionTracker {

    /** Cost (in evaluation points) of one revisit; 10 points = one step of path difference. */
    static final double PENALTY_PER_VISIT = 15.0;

    private record Visit(Set<Wall> walls, Position pawn) {
    }

    private final Map<Visit, Integer> counts = new HashMap<>();

    private static Visit visitOf(BoardState after, int mover) {
        return new Visit(after.walls(), PathUtil.pawn(after, mover).position());
    }

    /** Penalty (>= 0) for reaching {@code after} with player {@code mover}'s move. */
    double penalty(BoardState after, int mover) {
        return PENALTY_PER_VISIT * counts.getOrDefault(visitOf(after, mover), 0);
    }

    /** Remember that the AI chose a move leading to {@code after}. */
    void record(BoardState after, int mover) {
        counts.merge(visitOf(after, mover), 1, Integer::sum);
    }

    void clear() {
        counts.clear();
    }
}
