package quoridian.engine.rules;

import java.util.ArrayDeque;
import java.util.Deque;

import quoridian.engine.model.*;
import quoridian.engine.rules.interfaces.PathFinder;

/**
 * BFS path-finding implementation.
 *
 * <p>Expands outward from a pawn one step at a time, in distance order, so the
 * first goal-row square reached is guaranteed nearest. Stops early (early exit)
 * the moment a goal-row square is dequeued.</p>
 */
public class BfsPathFinder implements PathFinder {

    private static final int SIZE = 9;

    @Override
    public int shortestPath(BoardState state, int player) {
        Pawn pawn = pawnOf(state, player);
        boolean[][] horiz = buildHoriz(state);
        boolean[][] vert = buildVert(state);

        int startRow = pawn.position().row();
        int startCol = pawn.position().col();
        int goalRow = pawn.goalRow();

        boolean[][] visited = new boolean[SIZE][SIZE];
        Deque<int[]> queue = new ArrayDeque<>(); // {row, col, distance}
        queue.add(new int[]{startRow, startCol, 0});
        visited[startRow][startCol] = true;

        while (!queue.isEmpty()) {
            int[] cur = queue.poll();
            int r = cur[0];
            int c = cur[1];
            int dist = cur[2];

            // First goal-row square dequeued is the nearest (BFS explores in
            // distance order), so we can stop here.
            if (r == goalRow) {
                return dist;
            }

            // down
            if (r + 1 < SIZE && !edgeBlockedDown(horiz, r, c) && !visited[r + 1][c]) {
                add(queue, visited, r + 1, c, dist + 1);
            }
            // up
            if (r - 1 >= 0 && !edgeBlockedDown(horiz, r - 1, c) && !visited[r - 1][c]) {
                add(queue, visited, r - 1, c, dist + 1);
            }
            // right
            if (c + 1 < SIZE && !edgeBlockedRight(vert, r, c) && !visited[r][c + 1]) {
                add(queue, visited, r, c + 1, dist + 1);
            }
            // left
            if (c - 1 >= 0 && !edgeBlockedRight(vert, r, c - 1) && !visited[r][c - 1]) {
                add(queue, visited, r, c - 1, dist + 1);
            }
        }

        return -1; // no path to the goal row
    }

    @Override
    public boolean reachabilityValid(BoardState state) {
        // The path rule: both players must still be able to reach their goal.
        return shortestPath(state, 0) != -1 && shortestPath(state, 1) != -1;
    }

    // --- helpers -----------------------------------------------------------

    private Pawn pawnOf(BoardState state, int player) {
        for (Pawn p : state.pawns()) {
            if (p.player() == Player.values()[player]) {
                return p;
            }
        }
        throw new IllegalArgumentException("No pawn for player " + player);
    }

    /** Horizontal walls, indexed by anchor (r, c). */
    private boolean[][] buildHoriz(BoardState state) {
        boolean[][] h = new boolean[SIZE][SIZE];
        for (Wall w : state.walls()) {
            if (w.orientation() == Orientation.H) {
                h[w.r()][w.c()] = true;
            }
        }
        return h;
    }

    /** Vertical walls, indexed by anchor (r, c). */
    private boolean[][] buildVert(BoardState state) {
        boolean[][] v = new boolean[SIZE][SIZE];
        for (Wall w : state.walls()) {
            if (w.orientation() == Orientation.V) {
                v[w.r()][w.c()] = true;
            }
        }
        return v;
    }

    /**
     * Is the vertical edge between (r,c) and (r+1,c) blocked? A horizontal wall
     * at H(r,c) or H(r,c-1) covers it.
     */
    private boolean edgeBlockedDown(boolean[][] horiz, int r, int c) {
        if (r < 0 || r > SIZE - 2 || c < 0 || c > SIZE - 1) {
            return false;
        }
        if (horiz[r][c]) {
            return true;
        }
        return c - 1 >= 0 && horiz[r][c - 1];
    }

    /**
     * Is the horizontal edge between (r,c) and (r,c+1) blocked? A vertical wall
     * at V(r,c) or V(r-1,c) covers it.
     */
    private boolean edgeBlockedRight(boolean[][] vert, int r, int c) {
        if (r < 0 || r > SIZE - 1 || c < 0 || c > SIZE - 2) {
            return false;
        }
        if (vert[r][c]) {
            return true;
        }
        return r - 1 >= 0 && vert[r - 1][c];
    }

    private void add(Deque<int[]> queue, boolean[][] visited, int r, int c, int dist) {
        visited[r][c] = true;
        queue.add(new int[]{r, c, dist});
    }
}
