package quoridian.ai;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Move;
import quoridian.engine.model.Orientation;
import quoridian.engine.model.Pawn;
import quoridian.engine.model.PawnMove;
import quoridian.engine.model.Wall;
import quoridian.engine.model.WallPlacement;
import quoridian.engine.rules.LegalMoveGenImpl;
import quoridian.engine.rules.WallGrid;
import quoridian.engine.rules.interfaces.LegalMoveGen;

/**
 * Generates the moves the search looks at, best-first (move ordering).
 *
 * <p>A position has up to ~130 legal wall placements, which makes full-width search far too
 * slow. So walls are <b>pruned</b>: only walls that block an edge of the opponent's current
 * shortest path are tried, and only if they gain something (opponent's path grows more than
 * mine). Every wall is still validated by the engine ({@link LegalMoveGen#isWallValid}), so
 * only legal moves are ever produced. Pawn moves are never pruned.</p>
 *
 * <p>Ordering score (higher first): pawn move = 10 * (steps it saves me); wall = 10 *
 * (steps it adds for the opponent - steps it adds for me) - 1. Good ordering is what makes
 * alpha-beta cut early.</p>
 */
final class MoveGenerator {

    static final int DEFAULT_MAX_WALLS = 12;

    private final LegalMoveGen legal = new LegalMoveGenImpl();
    private final int maxWalls;

    MoveGenerator() {
        this(DEFAULT_MAX_WALLS);
    }

    MoveGenerator(int maxWalls) {
        this.maxWalls = maxWalls;
    }

    private record Scored(Move move, int score) {
    }

    /** Pruned + ordered moves for the player to move. Never contains an illegal move. */
    List<Move> orderedMoves(BoardState s) {
        int me = s.currentPlayer();
        int opp = 1 - me;
        Pawn pm = PathUtil.pawn(s, me);
        Pawn po = PathUtil.pawn(s, opp);
        WallGrid grid = new WallGrid(s.walls());
        int myDist = PathUtil.distanceOf(grid, pm);
        int oppDist = PathUtil.distanceOf(grid, po);

        List<Scored> scored = new ArrayList<>();

        for (Move m : legal.pawnMoves(s)) {
            PawnMove pmv = (PawnMove) m;
            int d = PathUtil.distance(grid, pmv.to().row(), pmv.to().col(), pm.goalRow());
            scored.add(new Scored(m, 10 * (myDist - d)));
        }

        if (s.wallsLeft()[me] > 0) {
            List<Scored> walls = new ArrayList<>();
            for (Wall w : candidateWalls(grid, po)) {
                if (s.walls().contains(w)) {
                    continue;
                }
                Set<Wall> withWall = new HashSet<>(s.walls());
                withWall.add(w);
                WallGrid g2 = new WallGrid(withWall);
                int o2 = PathUtil.distanceOf(g2, po);
                int m2 = PathUtil.distanceOf(g2, pm);
                if (o2 < 0 || m2 < 0) {
                    continue; // would block a path
                }
                int net = (o2 - oppDist) - (m2 - myDist);
                if (o2 <= oppDist || net < 1) {
                    continue; // does not hurt the opponent more than it hurts me
                }
                if (!legal.isWallValid(s, w)) {
                    continue; // engine decides overlap / crossing / path rule
                }
                walls.add(new Scored(new WallPlacement(w, me), 10 * net - 1));
            }
            walls.sort((a, b) -> Integer.compare(b.score(), a.score()));
            for (int i = 0; i < walls.size() && i < maxWalls; i++) {
                scored.add(walls.get(i));
            }
        }

        scored.sort((a, b) -> Integer.compare(b.score(), a.score())); // stable sort
        List<Move> out = new ArrayList<>(scored.size());
        for (Scored sc : scored) {
            out.add(sc.move());
        }
        return out;
    }

    /** Every legal move (no pruning). Used as a safety net and by the Easy AIs. */
    List<Move> allLegalMoves(BoardState s) {
        List<Move> all = new ArrayList<>(legal.pawnMoves(s));
        all.addAll(legal.wallPlacements(s));
        return all;
    }

    /** Pawn moves only (the Greedy AI). */
    List<Move> pawnMoves(BoardState s) {
        return legal.pawnMoves(s);
    }

    /** Wall placements that block an edge of {@code target}'s current shortest path. */
    private static Set<Wall> candidateWalls(WallGrid grid, Pawn target) {
        Set<Wall> out = new LinkedHashSet<>();
        int[] path = PathUtil.shortestPath(grid, target.position().row(), target.position().col(),
                target.goalRow());
        if (path == null) {
            return out;
        }
        int n = PathUtil.N;
        for (int i = 0; i + 1 < path.length; i++) {
            int ra = path[i] / n;
            int ca = path[i] % n;
            int rb = path[i + 1] / n;
            if (ca == path[i + 1] % n) {
                // vertical step between (min(ra,rb), ca) and the square below it:
                // blocked by H(r, ca) or H(r, ca-1)
                int r = Math.min(ra, rb);
                add(out, Orientation.H, r, ca);
                add(out, Orientation.H, r, ca - 1);
            } else {
                // horizontal step between (ra, c) and (ra, c+1): blocked by V(ra, c) or V(ra-1, c)
                int c = Math.min(ca, path[i + 1] % n);
                add(out, Orientation.V, ra, c);
                add(out, Orientation.V, ra - 1, c);
            }
        }
        return out;
    }

    private static void add(Set<Wall> out, Orientation o, int r, int c) {
        if (r >= 0 && r <= WallGrid.SIZE - 2 && c >= 0 && c <= WallGrid.SIZE - 2) {
            out.add(new Wall(o, r, c));
        }
    }
}
