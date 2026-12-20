package quoridian.ai;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Move;
import quoridian.engine.model.Orientation;
import quoridian.engine.model.Pawn;
import quoridian.engine.model.PawnMove;
import quoridian.engine.model.Player;
import quoridian.engine.model.Position;
import quoridian.engine.model.Wall;
import quoridian.engine.model.WallPlacement;
import quoridian.engine.rules.GameImpl;
import quoridian.engine.rules.LegalMoveGenImpl;

/** Helpers shared by the AI tests and the AI experiment tools (test scope only). */
final class TestSupport {

    private TestSupport() {
    }

    static final GameImpl GAME = new GameImpl();

    /** Standard start: P1 (8,4) -> row 0, P2 (0,4) -> row 8, 10 walls each, P1 to move. */
    static BoardState start() {
        return new BoardState(
                List.of(new Pawn(new Position(8, 4), Player.P1, 0),
                        new Pawn(new Position(0, 4), Player.P2, 8)),
                Set.of(), new int[] {10, 10}, 0);
    }

    /** Custom position: p1/p2 squares, walls, 10 walls each, {@code toMove} to move. */
    static BoardState board(int r1, int c1, int r2, int c2, int toMove, Wall... walls) {
        Set<Wall> ws = new HashSet<>(List.of(walls));
        return new BoardState(
                List.of(new Pawn(new Position(r1, c1), Player.P1, 0),
                        new Pawn(new Position(r2, c2), Player.P2, 8)),
                ws, new int[] {10, 10}, toMove);
    }

    /** A reachable position after up to {@code plies} random legal moves (about 45% walls). */
    static BoardState randomPosition(Random rnd, int plies) {
        LegalMoveGenImpl gen = new LegalMoveGenImpl();
        BoardState s = start();
        for (int i = 0; i < plies; i++) {
            List<Move> pawn = gen.pawnMoves(s);
            List<WallPlacement> walls = gen.wallPlacements(s);
            Move m;
            if (!walls.isEmpty() && (pawn.isEmpty() || rnd.nextDouble() < 0.45)) {
                m = walls.get(rnd.nextInt(walls.size()));
            } else if (!pawn.isEmpty()) {
                m = pawn.get(rnd.nextInt(pawn.size()));
            } else {
                break;
            }
            BoardState next = m.apply(s);
            if (next.isTerminal()) {
                break;
            }
            s = next;
        }
        return s;
    }

    /** True if the engine accepts {@code m} in {@code s} (GameImpl re-validates every move). */
    static boolean isLegal(BoardState s, Move m) {
        try {
            GAME.applyMove(s, m);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    static String describe(Move m) {
        if (m instanceof PawnMove pm) {
            return (pm.jumped() ? "jump " : "move ") + "(" + pm.from().row() + "," + pm.from().col()
                    + ")->(" + pm.to().row() + "," + pm.to().col() + ")";
        }
        WallPlacement wp = (WallPlacement) m;
        return "wall " + wp.wall().orientation() + "(" + wp.wall().r() + "," + wp.wall().c() + ")";
    }

    /** Result of one game: winner index (0/1) or -1 if the ply cap was hit. */
    record GameResult(int winner, int plies, long[] nanosPerSide, int[] movesPerSide,
            long[] depthSum, int[] depthCount) {
    }

    /**
     * Plays one game. {@code openingPlies} first plies are random pawn moves (variety, since
     * the AIs are otherwise deterministic). Every move is validated by the engine.
     */
    static GameResult play(IAI p1, IAI p2, int maxPlies, int openingPlies, Random rnd) {
        LegalMoveGenImpl gen = new LegalMoveGenImpl();
        IAI[] ais = {p1, p2};
        BoardState s = start();
        long[] nanos = new long[2];
        int[] moves = new int[2];
        long[] depthSum = new long[2];
        int[] depthCount = new int[2];
        int plies = 0;
        while (!s.isTerminal() && plies < maxPlies) {
            int side = s.currentPlayer();
            Move m;
            if (plies < openingPlies) {
                List<Move> pm = new ArrayList<>(gen.pawnMoves(s));
                m = pm.get(rnd.nextInt(pm.size()));
            } else {
                long t0 = System.nanoTime();
                m = ais[side].chooseMove(s);
                nanos[side] += System.nanoTime() - t0;
                moves[side]++;
                SearchStats st = ais[side].lastStats();
                if (st.depthReached() > 0) {
                    depthSum[side] += st.depthReached();
                    depthCount[side]++;
                }
            }
            s = GAME.applyMove(s, m); // throws if the AI ever returns an illegal move
            plies++;
        }
        int winner = s.isTerminal() ? s.winner().ordinal() : -1;
        return new GameResult(winner, plies, nanos, moves, depthSum, depthCount);
    }

    /** ASCII picture of a position (row 0 on top). '1'/'2' pawns, '|' and '-' walls. */
    static String ascii(BoardState s) {
        int n = 9;
        char[][] g = new char[2 * n + 1][2 * n + 1];
        for (char[] row : g) {
            java.util.Arrays.fill(row, ' ');
        }
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                g[2 * r + 1][2 * c + 1] = '.';
            }
        }
        for (Pawn p : s.pawns()) {
            g[2 * p.position().row() + 1][2 * p.position().col() + 1] =
                    p.player() == Player.P1 ? '1' : '2';
        }
        for (Wall w : s.walls()) {
            if (w.orientation() == Orientation.H) {
                for (int k = 0; k < 3; k++) {
                    g[2 * w.r() + 2][2 * w.c() + 1 + k] = '=';
                }
            } else {
                for (int k = 0; k < 3; k++) {
                    g[2 * w.r() + 1 + k][2 * w.c() + 2] = '#';
                }
            }
        }
        StringBuilder sb = new StringBuilder();
        for (char[] row : g) {
            sb.append(new String(row)).append('\n');
        }
        sb.append("to move: P").append(s.currentPlayer() + 1)
                .append("  walls left: ").append(s.wallsLeft()[0]).append('/').append(s.wallsLeft()[1]);
        return sb.toString();
    }
}
