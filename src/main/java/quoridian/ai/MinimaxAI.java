package quoridian.ai;

import java.util.List;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Move;

/**
 * Medium level: minimax to a FIXED depth (default 3) with the hand-designed evaluation.
 *
 * <p>With {@code alphaBeta = false} this is plain minimax (what the spec asks for Medium).
 * The flag exists so the pruning experiment can run the identical search with and without
 * alpha-beta at the same depth and compare node counts; both must return the same move.</p>
 */
public final class MinimaxAI implements IAI {

    private final int depth;
    private final boolean alphaBeta;
    private final MoveGenerator generator = new MoveGenerator();
    private final MinimaxSearch search;
    private final RepetitionTracker repetition = new RepetitionTracker();

    private SearchStats stats = SearchStats.NONE;
    private double lastScore;

    /** Plain minimax, fixed depth, default evaluation. */
    public MinimaxAI(int depth) {
        this(depth, false, DefaultEvaluator.DEFAULT);
    }

    public MinimaxAI(int depth, boolean alphaBeta, Evaluator evaluator) {
        if (depth < 1) {
            throw new IllegalArgumentException("depth must be >= 1");
        }
        this.depth = depth;
        this.alphaBeta = alphaBeta;
        this.search = new MinimaxSearch(evaluator, generator, alphaBeta);
    }

    @Override
    public Move chooseMove(BoardState state) {
        long start = System.nanoTime();
        List<Move> moves = generator.orderedMoves(state);
        if (moves.isEmpty()) {
            moves = generator.allLegalMoves(state); // safety net, never empty in a live game
        }
        search.reset(Long.MAX_VALUE);
        Move best = moves.get(0);
        if (moves.size() > 1) {
            MinimaxSearch.RootResult r = search.searchRoot(state, moves, depth, repetition);
            best = r.move();
            lastScore = r.score();
        }
        repetition.record(best.apply(state), state.currentPlayer());
        long ms = (System.nanoTime() - start) / 1_000_000;
        stats = new SearchStats(search.nodes(), depth, ms, false);
        return best;
    }

    /** Minimax value of the root position for the player to move (for tests / experiments). */
    public double lastScore() {
        return lastScore;
    }

    @Override
    public void newGame() {
        repetition.clear();
    }

    @Override
    public String name() {
        return "Medium (" + (alphaBeta ? "alpha-beta" : "minimax") + " depth " + depth + ")";
    }

    @Override
    public SearchStats lastStats() {
        return stats;
    }
}
