package quoridian.ai;

/**
 * Numbers about one {@link IAI#chooseMove} call, for the experiments in the report.
 *
 * @param nodes         search nodes visited (0 for non-searching AIs)
 * @param depthReached  deepest fully completed search depth (iterative deepening: the
 *                      last finished iteration)
 * @param elapsedMillis wall-clock time spent choosing the move
 * @param timedOut      true if the time limit stopped an unfinished iteration
 */
public record SearchStats(long nodes, int depthReached, long elapsedMillis, boolean timedOut) {

    public static final SearchStats NONE = new SearchStats(0, 0, 0, false);
}
