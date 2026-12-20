package quoridian.ai;

/** Builds the AI for a difficulty level. The GUI only needs this class. */
public final class AIFactory {

    /** Medium search depth (spec: at least 3). */
    public static final int MEDIUM_DEPTH = 3;
    /** Hard time limit per move (spec: 2 seconds). */
    public static final long HARD_TIME_LIMIT_MS = 2000;

    private AIFactory() {
    }

    public static IAI create(AILevel level) {
        switch (level) {
            case EASY:
                return new GreedyAI();
            case MEDIUM:
                return new MinimaxAI(MEDIUM_DEPTH, true, DefaultEvaluator.DEFAULT);
            case HARD:
                return new IterativeDeepeningAI(HARD_TIME_LIMIT_MS);
            default:
                throw new IllegalArgumentException("Unknown level " + level);
        }
    }
}
