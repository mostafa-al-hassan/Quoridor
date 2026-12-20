package quoridian.ai;

/**
 * Weights of the evaluation features (see {@link DefaultEvaluator}).
 *
 * @param path     weight of (opponent shortest path - my shortest path)
 * @param walls    weight of (my walls left - opponent walls left)
 * @param mobility weight of (my open neighbour squares - opponent's)
 */
public record EvalWeights(double path, double walls, double mobility) {

    /**
     * Defaults chosen by self-play tuning (depth-3 alpha-beta, sides alternating, 24 games per
     * pair): (10, 3, 0) beat (10, 1.5, 0.5) 15-9, while (10, 3, 0.5) only tied it 12-12, so
     * the mobility feature is kept in the code but its weight is 0 (it did not help).
     */
    public static final EvalWeights DEFAULT = new EvalWeights(10.0, 3.0, 0.0);

    public EvalWeights withPath(double v) {
        return new EvalWeights(v, walls, mobility);
    }

    public EvalWeights withWalls(double v) {
        return new EvalWeights(path, v, mobility);
    }

    public EvalWeights withMobility(double v) {
        return new EvalWeights(path, walls, v);
    }
}
