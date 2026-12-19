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

    @Override
    public int shortestPath(BoardState state, int player) {
        Pawn pawn = pawnOf(state, player);
        WallGrid grid = new WallGrid(state.walls());

        int startRow = pawn.position().row();
        int startCol = pawn.position().col();
        int goalRow = pawn.goalRow();

        boolean[][] visited = new boolean[WallGrid.SIZE][WallGrid.SIZE];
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
            if (r + 1 < WallGrid.SIZE && !grid.blocksVerticalEdge(r, c) && !visited[r + 1][c]) {
                add(queue, visited, r + 1, c, dist + 1);
            }
            // up
            if (r - 1 >= 0 && !grid.blocksVerticalEdge(r - 1, c) && !visited[r - 1][c]) {
                add(queue, visited, r - 1, c, dist + 1);
            }
            // right
            if (c + 1 < WallGrid.SIZE && !grid.blocksHorizontalEdge(r, c) && !visited[r][c + 1]) {
                add(queue, visited, r, c + 1, dist + 1);
            }
            // left
            if (c - 1 >= 0 && !grid.blocksHorizontalEdge(r, c - 1) && !visited[r][c - 1]) {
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

    private void add(Deque<int[]> queue, boolean[][] visited, int r, int c, int dist) {
        visited[r][c] = true;
        queue.add(new int[]{r, c, dist});
    }
}
