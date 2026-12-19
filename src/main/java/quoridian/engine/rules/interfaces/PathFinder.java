package quoridian.engine.rules.interfaces;

import quoridian.engine.model.*;

/**
 * BFS path-finding utility. Pure: it only measures distances and reachability.
 *
 * <p>Pathfinding is a helper, not a decision-maker. The AI consumes these
 * distances inside its evaluation function.</p>
 */
public interface PathFinder {

    /**
     * Shortest number of steps for the given player to reach their goal row,
     * given the current walls. Returns {@code -1} if no path exists.
     */
    int shortestPath(BoardState state, int player);

    /**
     * True if every player still has a path to their goal (the path rule).
     * Used to validate wall placements.
     */
    boolean reachabilityValid(BoardState state);
}
