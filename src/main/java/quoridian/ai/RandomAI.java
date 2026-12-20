package quoridian.ai;

import java.util.List;
import java.util.Random;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Move;

/** Easy (option 1): a uniformly random legal move (pawn moves and wall placements together). */
public final class RandomAI implements IAI {

    private final MoveGenerator generator = new MoveGenerator();
    private final Random random;

    public RandomAI() {
        this(new Random());
    }

    public RandomAI(Random random) {
        this.random = random;
    }

    @Override
    public Move chooseMove(BoardState state) {
        List<Move> all = generator.allLegalMoves(state);
        return all.get(random.nextInt(all.size()));
    }

    @Override
    public String name() {
        return "Easy (random legal move)";
    }
}
