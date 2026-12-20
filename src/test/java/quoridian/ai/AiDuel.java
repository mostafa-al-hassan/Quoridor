package quoridian.ai;

import java.util.Random;

/**
 * Headless AI-vs-AI match with sides alternating (for your own checks and report numbers).
 *
 * <p>Usage: {@code AiDuel <aiA> <aiB> <games> [hardMs]} where ai is one of
 * random | greedy | medium | hard. Prints wins, average ms/move and, for hard, average depth.</p>
 */
public final class AiDuel {

    private AiDuel() {
    }

    static IAI make(String name, long hardMs, long seed) {
        switch (name) {
            case "random":
                return new RandomAI(new Random(seed));
            case "greedy":
                return new GreedyAI(new Random(seed));
            case "medium":
                return AIFactory.create(AILevel.MEDIUM);
            case "hard":
                return new IterativeDeepeningAI(hardMs);
            default:
                throw new IllegalArgumentException("unknown ai " + name);
        }
    }

    public static void main(String[] args) {
        String a = args.length > 0 ? args[0] : "hard";
        String b = args.length > 1 ? args[1] : "greedy";
        int games = args.length > 2 ? Integer.parseInt(args[2]) : 10;
        long hardMs = args.length > 3 ? Long.parseLong(args[3]) : 2000;
        Random rnd = new Random(12345);

        int winsA = 0;
        int winsB = 0;
        int draws = 0;
        double msA = 0;
        double msB = 0;
        long movesA = 0;
        long movesB = 0;
        long depthSumA = 0;
        long depthCntA = 0;
        long depthSumB = 0;
        long depthCntB = 0;

        for (int g = 0; g < games; g++) {
            boolean aIsP1 = g % 2 == 0; // alternate sides
            IAI ai1 = make(a, hardMs, 100 + g);
            IAI ai2 = make(b, hardMs, 900 + g);
            TestSupport.GameResult r = aIsP1
                    ? TestSupport.play(ai1, ai2, 400, 2, rnd)
                    : TestSupport.play(ai2, ai1, 400, 2, rnd);
            int sideA = aIsP1 ? 0 : 1;
            int sideB = 1 - sideA;
            if (r.winner() == sideA) {
                winsA++;
            } else if (r.winner() == sideB) {
                winsB++;
            } else {
                draws++;
            }
            msA += r.nanosPerSide()[sideA] / 1e6;
            msB += r.nanosPerSide()[sideB] / 1e6;
            movesA += r.movesPerSide()[sideA];
            movesB += r.movesPerSide()[sideB];
            depthSumA += r.depthSum()[sideA];
            depthCntA += r.depthCount()[sideA];
            depthSumB += r.depthSum()[sideB];
            depthCntB += r.depthCount()[sideB];
            System.out.printf("game %2d  A=%s  winner=%s  plies=%d%n", g + 1, aIsP1 ? "P1" : "P2",
                    r.winner() < 0 ? "none(cap)" : (r.winner() == sideA ? "A" : "B"), r.plies());
        }
        System.out.printf("%n%s  vs  %s   (%d games, sides alternating)%n", a, b, games);
        System.out.printf("A wins %d (%.0f%%)   B wins %d (%.0f%%)   draws %d%n", winsA, 100.0 * winsA / games,
                winsB, 100.0 * winsB / games, draws);
        System.out.printf("avg ms/move  A %.1f   B %.1f%n", movesA == 0 ? 0 : msA / movesA,
                movesB == 0 ? 0 : msB / movesB);
        if (depthCntA > 0) {
            System.out.printf("A avg depth reached %.2f%n", (double) depthSumA / depthCntA);
        }
        if (depthCntB > 0) {
            System.out.printf("B avg depth reached %.2f%n", (double) depthSumB / depthCntB);
        }
    }
}
