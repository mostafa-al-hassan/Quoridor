package quoridian.ai;

import java.util.Random;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Move;

/**
 * Report example (spec 3.4): finds positions where changing ONE evaluation weight changes the
 * move the AI picks, and prints the position and both decisions.
 *
 * <p>Usage: {@code WeightDemo [path|walls|mobility] [howMany]}</p>
 */
public final class WeightDemo {

    private WeightDemo() {
    }

    public static void main(String[] args) {
        String which = args.length > 0 ? args[0] : "walls";
        int wanted = args.length > 1 ? Integer.parseInt(args[1]) : 2;
        EvalWeights base = EvalWeights.DEFAULT;
        EvalWeights changed;
        switch (which) {
            case "path":
                changed = base.withPath(2);
                break;
            case "mobility":
                changed = base.withMobility(5);
                break;
            default:
                changed = base.withWalls(8);
        }
        Random rnd = new Random(2026);
        int found = 0;
        for (int i = 0; i < 400 && found < wanted; i++) {
            BoardState s = TestSupport.randomPosition(rnd, 4 + rnd.nextInt(30));
            MinimaxAI a = new MinimaxAI(3, true, new DefaultEvaluator(base));
            MinimaxAI b = new MinimaxAI(3, true, new DefaultEvaluator(changed));
            Move ma = a.chooseMove(s);
            Move mb = b.chooseMove(s);
            if (!TestSupport.describe(ma).equals(TestSupport.describe(mb))) {
                found++;
                System.out.println("=== example " + found + " (depth-3 alpha-beta) ===");
                System.out.println(TestSupport.ascii(s));
                System.out.printf("weights %s  ->  %s   (value %.1f)%n", base, TestSupport.describe(ma), a.lastScore());
                System.out.printf("weights %s  ->  %s   (value %.1f)%n%n", changed, TestSupport.describe(mb), b.lastScore());
            }
        }
        if (found == 0) {
            System.out.println("no differing position found in 400 samples");
        }
    }
}
