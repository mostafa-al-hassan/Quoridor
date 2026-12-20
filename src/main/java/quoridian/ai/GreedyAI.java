package quoridian.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Move;
import quoridian.engine.model.Pawn;
import quoridian.engine.model.PawnMove;
import quoridian.engine.rules.WallGrid;

/**
 * Easy (option 2): greedy - always the pawn move that leaves the shortest path to the goal
 * (i.e. it walks the shortest path, jumping when that helps). It never places walls.
 * Ties are broken randomly.
 */
public final class GreedyAI implements IAI {

    private final MoveGenerator generator = new MoveGenerator();
    private final Random random;

    public GreedyAI() {
        this(new Random());
    }

    public GreedyAI(Random random) {
        this.random = random;
    }

    @Override
    public Move chooseMove(BoardState state) {
        List<Move> pawnMoves = generator.pawnMoves(state);
        if (pawnMoves.isEmpty()) {
            List<Move> all = generator.allLegalMoves(state); // pawn boxed in: any legal move
            return all.get(random.nextInt(all.size()));
        }
        Pawn me = PathUtil.pawn(state, state.currentPlayer());
        WallGrid grid = new WallGrid(state.walls());
        int bestDist = Integer.MAX_VALUE;
        List<Move> best = new ArrayList<>();
        for (Move m : pawnMoves) {
            PawnMove pm = (PawnMove) m;
            int d = PathUtil.distance(grid, pm.to().row(), pm.to().col(), me.goalRow());
            if (d < 0) {
                continue;
            }
            if (d < bestDist) {
                bestDist = d;
                best.clear();
            }
            if (d == bestDist) {
                best.add(m);
            }
        }
        if (best.isEmpty()) {
            best = pawnMoves;
        }
        return best.get(random.nextInt(best.size()));
    }

    @Override
    public String name() {
        return "Easy (greedy shortest path)";
    }
}
