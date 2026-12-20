package quoridian.ai;

import java.util.Arrays;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Pawn;
import quoridian.engine.rules.WallGrid;

/**
 * Fast, allocation-light grid helpers for the AI (array BFS on a {@link WallGrid}).
 *
 * <p>Same movement rules as the engine's {@code BfsPathFinder} (pawns are ignored, only
 * walls block); a unit test checks both give identical distances. It exists because the
 * search calls this hundreds of thousands of times and it also needs the actual path,
 * which the engine's {@code PathFinder} interface does not return.</p>
 */
final class PathUtil {

    static final int N = WallGrid.SIZE;
    private static final int[] DR = {-1, 1, 0, 0};
    private static final int[] DC = {0, 0, -1, 1};

    private PathUtil() {
    }

    /** dir: 0 = up (row-1), 1 = down (row+1), 2 = left (col-1), 3 = right (col+1). */
    static boolean canStep(WallGrid g, int r, int c, int dir) {
        switch (dir) {
            case 0:
                return r > 0 && !g.blocksVerticalEdge(r - 1, c);
            case 1:
                return r < N - 1 && !g.blocksVerticalEdge(r, c);
            case 2:
                return c > 0 && !g.blocksHorizontalEdge(r, c - 1);
            default:
                return c < N - 1 && !g.blocksHorizontalEdge(r, c);
        }
    }

    /** Number of steps from (row,col) to any square of goalRow, or -1 if unreachable. */
    static int distance(WallGrid g, int row, int col, int goalRow) {
        if (row == goalRow) {
            return 0;
        }
        int[] dist = new int[N * N];
        Arrays.fill(dist, -1);
        int[] queue = new int[N * N];
        int head = 0;
        int tail = 0;
        int start = row * N + col;
        dist[start] = 0;
        queue[tail++] = start;
        while (head < tail) {
            int cur = queue[head++];
            int r = cur / N;
            int c = cur % N;
            for (int d = 0; d < 4; d++) {
                if (!canStep(g, r, c, d)) {
                    continue;
                }
                int nr = r + DR[d];
                int nc = c + DC[d];
                int ni = nr * N + nc;
                if (dist[ni] >= 0) {
                    continue;
                }
                dist[ni] = dist[cur] + 1;
                if (nr == goalRow) {
                    return dist[ni];
                }
                queue[tail++] = ni;
            }
        }
        return -1;
    }

    /** One shortest path as square indices (row*9+col), start first, goal last; null if none. */
    static int[] shortestPath(WallGrid g, int row, int col, int goalRow) {
        int start = row * N + col;
        if (row == goalRow) {
            return new int[] {start};
        }
        int[] parent = new int[N * N];
        Arrays.fill(parent, -2);
        int[] queue = new int[N * N];
        int head = 0;
        int tail = 0;
        parent[start] = -1;
        queue[tail++] = start;
        while (head < tail) {
            int cur = queue[head++];
            int r = cur / N;
            int c = cur % N;
            for (int d = 0; d < 4; d++) {
                if (!canStep(g, r, c, d)) {
                    continue;
                }
                int nr = r + DR[d];
                int nc = c + DC[d];
                int ni = nr * N + nc;
                if (parent[ni] != -2) {
                    continue;
                }
                parent[ni] = cur;
                if (nr == goalRow) {
                    int len = 1;
                    for (int x = ni; parent[x] != -1; x = parent[x]) {
                        len++;
                    }
                    int[] path = new int[len];
                    int x = ni;
                    for (int i = len - 1; i >= 0; i--) {
                        path[i] = x;
                        x = parent[x];
                    }
                    return path;
                }
                queue[tail++] = ni;
            }
        }
        return null;
    }

    /** How many of the (up to 4) neighbouring squares can be entered (walls/edges only). */
    static int freeNeighbours(WallGrid g, int r, int c) {
        int n = 0;
        for (int d = 0; d < 4; d++) {
            if (canStep(g, r, c, d)) {
                n++;
            }
        }
        return n;
    }

    static int distanceOf(WallGrid g, Pawn p) {
        return distance(g, p.position().row(), p.position().col(), p.goalRow());
    }

    /** The pawn of player index {@code player} (0 = P1, 1 = P2). */
    static Pawn pawn(BoardState s, int player) {
        for (Pawn p : s.pawns()) {
            if (p.player().ordinal() == player) {
                return p;
            }
        }
        throw new IllegalArgumentException("No pawn for player " + player);
    }
}
