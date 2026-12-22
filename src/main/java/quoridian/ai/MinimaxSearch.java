package quoridian.ai;

import java.util.List;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Move;

/**
 * The shared minimax core. One class, two switches, so Medium (plain minimax), the
 * alpha-beta experiment, and Hard (alpha-beta + iterative deepening) all run the SAME code
 * and can be compared fairly (same move generator, same evaluation, same node counting).
 *
 * <p>Values are always from the point of view of the root player {@code me}: nodes where
 * {@code me} is to move MAXIMISE, nodes where the opponent is to move MINIMISE.</p>
 */
final class MinimaxSearch {

    /** Thrown to unwind the whole recursion when the deadline passes. No stack trace (cheap). */
    static final class TimeUp extends RuntimeException {
        private static final long serialVersionUID = 1L;

        TimeUp() {
            super("time up", null, false, false);
        }
    }

    /** Result of searching all root moves to one depth. */
    record RootResult(Move move, double score) {
    }

    private static final double INF = Double.POSITIVE_INFINITY;

    private final Evaluator evaluator;
    private final MoveGenerator generator;
    private final boolean alphaBeta;

    private long nodes;
    private long deadlineNanos = Long.MAX_VALUE;

    MinimaxSearch(Evaluator evaluator, MoveGenerator generator, boolean alphaBeta) {
        this.evaluator = evaluator;
        this.generator = generator;
        this.alphaBeta = alphaBeta;
    }

    /** Zero the node counter and set the absolute deadline (System.nanoTime value). */
    void reset(long deadlineNanos) {
        this.nodes = 0;
        this.deadlineNanos = deadlineNanos;
    }

    long nodes() {
        return nodes;
    }

    /** Search every root move to {@code depth}; no repetition history. See the 4-argument form. */
    RootResult searchRoot(BoardState root, List<Move> rootMoves, int depth) {
        return searchRoot(root, rootMoves, depth, null);
    }

    /**
     * Search every root move to {@code depth} plies and return the best one. Ties keep the
     * first move in the given order. {@code rootMoves} must be non-empty.
     *
     * <p>{@code repetition} (may be null) subtracts a penalty from moves that return to a
     * square already visited with the same walls (see {@link RepetitionTracker}).</p>
     */
    RootResult searchRoot(BoardState root, List<Move> rootMoves, int depth, RepetitionTracker repetition) {
        int me = root.currentPlayer();
        Move bestMove = rootMoves.get(0);
        double best = -INF;
        double alpha = -INF;
        for (Move m : rootMoves) {
            BoardState child = m.apply(root);
            double penalty = repetition == null ? 0 : repetition.penalty(child, me);
            // v - penalty > alpha  <=>  v > alpha + penalty, so the window can be shifted.
            double v = search(child, depth - 1, alpha + penalty, INF, me) - penalty;
            if (v > best) {
                best = v;
                bestMove = m;
            }
            if (alphaBeta && best > alpha) {
                alpha = best;
            }
        }
        return new RootResult(bestMove, best);
    }

    private double search(BoardState s, int depth, double alpha, double beta, int me) {
        nodes++;
        if (System.nanoTime() > deadlineNanos) {
            throw new TimeUp();
        }
        if (s.isTerminal()) {
            // Reward quick wins / slow losses: more remaining depth = found earlier.
            double score = Evaluator.WIN + depth;
            return s.winner().ordinal() == me ? score : -score;
        }
        if (depth == 0) {
            return evaluator.evaluate(s, me);
        }
        List<Move> moves = generator.orderedMoves(s);
        if (moves.isEmpty()) {
            return evaluator.evaluate(s, me);
        }

        if (s.currentPlayer() == me) { // MAX node
            double best = -INF;
            for (Move m : moves) {
                double v = search(m.apply(s), depth - 1, alpha, beta, me);
                if (v > best) {
                    best = v;
                }
                if (alphaBeta) {
                    if (best > alpha) {
                        alpha = best;
                    }
                    if (alpha >= beta) {
                        break; // beta cut-off: MIN will never allow this line
                    }
                }
            }
            return best;
        } else { // MIN node
            double best = INF;
            for (Move m : moves) {
                double v = search(m.apply(s), depth - 1, alpha, beta, me);
                if (v < best) {
                    best = v;
                }
                if (alphaBeta) {
                    if (best < beta) {
                        beta = best;
                    }
                    if (alpha >= beta) {
                        break; // alpha cut-off: MAX already has a better option
                    }
                }
            }
            return best;
        }
    }
}
