package quoridian.Experiments;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.function.Supplier;

import quoridian.ai.DefaultEvaluator;
import quoridian.ai.GreedyAI;
import quoridian.ai.IAI;
import quoridian.ai.IterativeDeepeningAI;
import quoridian.ai.MinimaxAI;
import quoridian.ai.RandomAI;
import quoridian.ai.SearchStats;
import quoridian.engine.model.BoardState;
import quoridian.engine.model.Move;
import quoridian.engine.model.Pawn;
import quoridian.engine.model.Player;
import quoridian.engine.model.Position;

public final class ExperimentRunner {

    private static final int GAMES_PER_MATCHUP = 50;
    private static final int MAX_TURNS = 250;
    private static final long HARD_TIME_LIMIT_MS = 2000L;
    private static final int MEDIUM_DEPTH = 3;

    // Runs all configured AI matchups and saves their results in CSV files.
    public static void main(String[] args) throws IOException {
        Path outDir = Path.of("experiments_out");

        try (MatchLogger logger = new MatchLogger(outDir)) {
            runMatchup(logger, "EASY VS MEDIUM", GAMES_PER_MATCHUP,
                    () -> new GreedyAI(new Random(1001L)),
                    () -> new MinimaxAI(MEDIUM_DEPTH, true, DefaultEvaluator.DEFAULT));

            runMatchup(logger, "EASY VS HARD", GAMES_PER_MATCHUP,
                    () -> new GreedyAI(new Random(2002L)),
                    () -> new IterativeDeepeningAI(HARD_TIME_LIMIT_MS));

            runMatchup(logger, "MEDIUM VS HARD", GAMES_PER_MATCHUP,
                    () -> new MinimaxAI(MEDIUM_DEPTH, true, DefaultEvaluator.DEFAULT),
                    () -> new IterativeDeepeningAI(HARD_TIME_LIMIT_MS));

            runMatchup(logger, "HARD VS RANDOM", GAMES_PER_MATCHUP,
                    () -> new IterativeDeepeningAI(HARD_TIME_LIMIT_MS),
                    () -> new RandomAI(new Random(4004L)));

            runMatchup(logger, "HARD VS GREEDY", GAMES_PER_MATCHUP,
                    () -> new IterativeDeepeningAI(HARD_TIME_LIMIT_MS),
                    () -> new GreedyAI(new Random(5005L)));
        }

        System.out.println("Wrote results to " + outDir.toAbsolutePath());
    }

    // Plays a set of games between two AI types, tracks their performance, and logs each game and move.
    private static void runMatchup(
            MatchLogger logger,
            String matchup,
            int games,
            Supplier<IAI> botAFactory,
            Supplier<IAI> botBFactory
    ) throws IOException {
        int winsA = 0;
        int winsB = 0;
        int winsAAsP0 = 0;
        int winsAAsP1 = 0;
        int winsBAsP0 = 0;
        int winsBAsP1 = 0;
        int drawsOrStops = 0;

        String labelA = null;
        String labelB = null;

        for (int g = 0; g < games; g++) {
            int starter = g % 2;
            IAI botA = botAFactory.get();
            IAI botB = botBFactory.get();

            if (labelA == null) {
                labelA = sanitize(botA.name());
            }
            if (labelB == null) {
                labelB = sanitize(botB.name());
            }

            IAI p0 = (starter == 0) ? botA : botB;
            IAI p1 = (starter == 0) ? botB : botA;

            BoardState state = createInitialBoard();

            long[] totalMs = {0L, 0L};
            long[] maxMs = {0L, 0L};
            int turns = 0;
            int winner = -1;
            String endReason = "MAX_TURNS";

            IAI[] players = {p0, p1};
            while (!state.isTerminal() && turns < MAX_TURNS) {
                int cur = state.currentPlayer();
                IAI currentBot = players[cur];

                Move move = currentBot.chooseMove(state);
                SearchStats stats = currentBot.lastStats();
                logger.logMove(matchup, g, turns, cur, currentBot.name(), stats);

                long elapsed = stats.elapsedMillis();
                totalMs[cur] += elapsed;
                if (elapsed > maxMs[cur]) {
                    maxMs[cur] = elapsed;
                }

                if (move == null) {
                    winner = 1 - cur;
                    endReason = "NULL_MOVE";
                    break;
                }
                state = move.apply(state);
                turns++;
            }

            if (state.isTerminal()) {
                winner = state.winner().ordinal();
                endReason = "GOAL";
            }

            if (winner == 0 || winner == 1) {
                boolean botAWon = (starter == 0 && winner == 0) || (starter == 1 && winner == 1);
                if (botAWon) {
                    winsA++;
                    if (winner == 0) winsAAsP0++; else winsAAsP1++;
                } else {
                    winsB++;
                    if (winner == 0) winsBAsP0++; else winsBAsP1++;
                }
            } else {
                drawsOrStops++;
            }

            logger.logGame(
                    matchup, g, p0.name(), p1.name(), starter, winner, endReason, turns,
                    totalMs[0], totalMs[1], maxMs[0], maxMs[1]
            );
            logger.flushMoves();
        }

        double rateA = (winsA * 100.0) / games;
        double rateB = (winsB * 100.0) / games;
        System.out.printf(
                Locale.ROOT,
                "%s -> %s: %.1f%% (%d) [p0:%d, p1:%d] | %s: %.1f%% (%d) [p0:%d, p1:%d] | NonGoal/Draw: %d%n",
                matchup,
                labelA, rateA, winsA, winsAAsP0, winsAAsP1,
                labelB, rateB, winsB, winsBAsP0, winsBAsP1,
                drawsOrStops
        );
    }

    // Cleans bot names before writing them to CSV output.
    private static String sanitize(String s) {
        return s == null ? "" : s.replace(',', ';').replace('\n', ' ').replace('\r', ' ');
    }

    // Creates the standard starting board used for every experiment game.
    private static BoardState createInitialBoard() {
        Pawn p0 = new Pawn(new Position(0, 4), Player.P1, 8);
        Pawn p1 = new Pawn(new Position(8, 4), Player.P2, 0);
        return new BoardState(
                List.of(p0, p1),
                Set.of(),
                new int[] {10, 10},
                0
        );
    }
}