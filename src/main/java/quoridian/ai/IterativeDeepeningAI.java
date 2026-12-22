package quoridian.ai;

import java.util.ArrayList;
import java.util.List;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Move;

/**
 * Hard level: minimax + alpha-beta pruning + iterative deepening under a time limit.
 *
 * <p>Iterative deepening: search depth 1, then 2, then 3, ... After every COMPLETED depth the
 * best move is remembered and tried first at the next depth (which makes alpha-beta prune
 * much more). When the deadline passes mid-iteration the half-finished iteration is thrown
 * away and the move from the last completed depth is returned. So the AI always has a legal
 * move ready: even if no depth finishes, the first move of the ordered list is returned.</p>
 *
 * <p>Time: the search deadline is {@code limit - safetyMargin} so that move generation,
 * unwinding and the return all fit inside the real limit (default 2000 ms, margin 150 ms).</p>
 */
public final class IterativeDeepeningAI implements IAI {

    public static final long DEFAULT_SAFETY_MARGIN_MS = 150;
    private static final int MAX_DEPTH = 40;

    private final long timeLimitMs;
    private final long safetyMarginMs;
    private final MoveGenerator generator = new MoveGenerator();
    private final MinimaxSearch search;
    private final RepetitionTracker repetition = new RepetitionTracker();

    private SearchStats stats = SearchStats.NONE;

    public IterativeDeepeningAI(long timeLimitMs) {
        this(timeLimitMs, DEFAULT_SAFETY_MARGIN_MS, DefaultEvaluator.DEFAULT);
    }

    public IterativeDeepeningAI(long timeLimitMs, long safetyMarginMs, Evaluator evaluator) {
        this.timeLimitMs = timeLimitMs;
        this.safetyMarginMs = Math.min(safetyMarginMs, timeLimitMs / 2);
        this.search = new MinimaxSearch(evaluator, generator, true);
    }

    @Override
    public Move chooseMove(BoardState state) {
        long start = System.nanoTime();
        long deadline = start + (timeLimitMs - safetyMarginMs) * 1_000_000L;

        List<Move> moves = generator.orderedMoves(state);
        if (moves.isEmpty()) {
            moves = generator.allLegalMoves(state); // safety net
        }
        search.reset(deadline);

        Move best = moves.get(0); // legal fallback if not even depth 1 finishes
        int depthReached = 0;
        boolean timedOut = false;

        if (moves.size() > 1) {
            for (int depth = 1; depth <= MAX_DEPTH; depth++) {
                try {
                    MinimaxSearch.RootResult r = search.searchRoot(state, moves, depth, repetition);
                    best = r.move();
                    depthReached = depth;
                    moves = bestFirst(moves, best); // principal-variation move first next time
                    if (Math.abs(r.score()) >= Evaluator.WIN) {
                        break; // forced win / forced loss found: deeper search cannot change it
                    }
                } catch (MinimaxSearch.TimeUp e) {
                    timedOut = true;
                    break; // discard the unfinished iteration
                }
            }
        }

        repetition.record(best.apply(state), state.currentPlayer());
        long ms = (System.nanoTime() - start) / 1_000_000;
        stats = new SearchStats(search.nodes(), depthReached, ms, timedOut);
        return best;
    }

    private static List<Move> bestFirst(List<Move> moves, Move best) {
        List<Move> out = new ArrayList<>(moves.size());
        out.add(best);
        for (Move m : moves) {
            if (m != best) {
                out.add(m);
            }
        }
        return out;
    }

    @Override
    public void newGame() {
        repetition.clear();
    }

    @Override
    public String name() {
        return "Hard (alpha-beta + iterative deepening, " + timeLimitMs + " ms)";
    }

    @Override
    public SearchStats lastStats() {
        return stats;
    }
}
