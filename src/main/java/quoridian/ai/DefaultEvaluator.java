package quoridian.ai;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Pawn;
import quoridian.engine.rules.WallGrid;

/**
 * Hand-designed evaluation: a weighted sum of three features, from {@code me}'s view.
 *
 * <pre>
 * score = W_path * (oppShortestPath - myShortestPath)
 *       + W_walls * (myWallsLeft   - oppWallsLeft)
 *       + W_mob   * (myOpenNeighbours - oppOpenNeighbours)
 * </pre>
 *
 * <ol>
 *   <li><b>Path difference</b> - the core Quoridor idea: whoever needs fewer steps is
 *       winning. Walls change both distances, so this single feature scores pawn moves and
 *       wall placements on the same scale.</li>
 *   <li><b>Walls left</b> - a wall in hand is a future option; this stops the AI from
 *       wasting walls that gain nothing and from hoarding (weight is small compared to
 *       one step of path difference).</li>
 *   <li><b>Mobility</b> - a pawn with few open neighbours (corner, corridor) is easy to
 *       trap with one more wall, so having more exits than the opponent is better.</li>
 * </ol>
 *
 * <p>Special case: if the side to move is exactly one step from its goal, the position is
 * scored +/-{@link Evaluator#IMMINENT} (it will win on the very next move). The function is
 * exactly antisymmetric: {@code evaluate(s, 0) == -evaluate(s, 1)}.</p>
 */
public final class DefaultEvaluator implements Evaluator {

    public static final DefaultEvaluator DEFAULT = new DefaultEvaluator(EvalWeights.DEFAULT);

    private static final int UNREACHABLE = 99;

    private final EvalWeights weights;

    public DefaultEvaluator(EvalWeights weights) {
        this.weights = weights;
    }

    public EvalWeights weights() {
        return weights;
    }

    @Override
    public double evaluate(BoardState state, int me) {
        int opp = 1 - me;
        if (state.isTerminal()) {
            return state.winner().ordinal() == me ? WIN : -WIN;
        }
        Pawn pm = PathUtil.pawn(state, me);
        Pawn po = PathUtil.pawn(state, opp);
        WallGrid grid = new WallGrid(state.walls());

        int dm = PathUtil.distanceOf(grid, pm);
        int dop = PathUtil.distanceOf(grid, po);
        if (dm < 0) {
            dm = UNREACHABLE;
        }
        if (dop < 0) {
            dop = UNREACHABLE;
        }

        // The side to move at distance 1 wins next move (nothing can stop it in between).
        int mover = state.currentPlayer();
        if (mover == me && dm == 1) {
            return IMMINENT;
        }
        if (mover == opp && dop == 1) {
            return -IMMINENT;
        }

        int[] wl = state.wallsLeft();
        int mobMe = PathUtil.freeNeighbours(grid, pm.position().row(), pm.position().col());
        int mobOpp = PathUtil.freeNeighbours(grid, po.position().row(), po.position().col());

        return weights.path() * (dop - dm)
                + weights.walls() * (wl[me] - wl[opp])
                + weights.mobility() * (mobMe - mobOpp);
    }
}
