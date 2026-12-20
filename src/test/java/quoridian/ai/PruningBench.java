package quoridian.ai;

import java.util.Random;

import quoridian.engine.model.BoardState;

/**
 * Report experiment: nodes searched per move WITH and WITHOUT alpha-beta, same depth, on 20
 * random mid-game positions. Also checks that both return the same move.
 *
 * <p>Usage: {@code PruningBench [depth]} (default 3).</p>
 */
public final class PruningBench {

    private PruningBench() {
    }

    public static void main(String[] args) {
        int depth = args.length > 0 ? Integer.parseInt(args[0]) : 3;
        Random rnd = new Random(777);
        int positions = 20;
        long plainTotal = 0;
        long prunedTotal = 0;
        int same = 0;
        System.out.printf("depth %d, %d positions%n", depth, positions);
        System.out.println("pos | minimax nodes | alpha-beta nodes | saved");
        for (int i = 0; i < positions; i++) {
            BoardState s = TestSupport.randomPosition(rnd, 6 + rnd.nextInt(30));
            MinimaxAI plain = new MinimaxAI(depth, false, DefaultEvaluator.DEFAULT);
            MinimaxAI pruned = new MinimaxAI(depth, true, DefaultEvaluator.DEFAULT);
            var a = plain.chooseMove(s);
            var b = pruned.chooseMove(s);
            if (TestSupport.describe(a).equals(TestSupport.describe(b))
                    && plain.lastScore() == pruned.lastScore()) {
                same++;
            }
            long n1 = plain.lastStats().nodes();
            long n2 = pruned.lastStats().nodes();
            plainTotal += n1;
            prunedTotal += n2;
            System.out.printf("%3d | %13d | %16d | %4.1f%%%n", i + 1, n1, n2, 100.0 * (n1 - n2) / n1);
        }
        System.out.printf("avg | %13d | %16d | %4.1f%%   (same move & value in %d/%d positions)%n",
                plainTotal / positions, prunedTotal / positions,
                100.0 * (plainTotal - prunedTotal) / plainTotal, same, positions);
    }
}
