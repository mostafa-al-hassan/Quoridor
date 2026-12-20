package quoridian.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Move;
import quoridian.engine.model.WallPlacement;
import quoridian.engine.rules.WallGrid;

/** Tests of what the AIs actually do: legality, tactics, pruning correctness, time limit. */
class AiBehaviourTest {

    // ---------------- Every AI only ever returns legal moves ----------------

    @Test
    void allAisReturnLegalMovesOnRandomPositions() {
        Random rnd = new Random(10);
        IAI[] ais = {new RandomAI(new Random(1)), new GreedyAI(new Random(2)), new MinimaxAI(2),
                new MinimaxAI(3, true, DefaultEvaluator.DEFAULT), new IterativeDeepeningAI(150, 30, DefaultEvaluator.DEFAULT)};
        for (int i = 0; i < 25; i++) {
            BoardState s = TestSupport.randomPosition(rnd, rnd.nextInt(50));
            for (IAI ai : ais) {
                Move m = ai.chooseMove(s);
                assertTrue(TestSupport.isLegal(s, m),
                        ai.name() + " played illegal " + TestSupport.describe(m) + "\n" + TestSupport.ascii(s));
            }
        }
    }

    @Test
    void greedyNeverPlacesWalls() {
        Random rnd = new Random(11);
        GreedyAI ai = new GreedyAI(new Random(3));
        for (int i = 0; i < 40; i++) {
            BoardState s = TestSupport.randomPosition(rnd, rnd.nextInt(50));
            assertTrue(!(ai.chooseMove(s) instanceof WallPlacement));
        }
    }

    // ---------------- Tactics ----------------

    @Test
    void everySearchAiTakesAWinInOne() {
        BoardState s = TestSupport.board(1, 2, 5, 5, 0); // P1 one step from row 0, P1 to move
        IAI[] ais = {new MinimaxAI(3), new MinimaxAI(3, true, DefaultEvaluator.DEFAULT),
                new IterativeDeepeningAI(500, 50, DefaultEvaluator.DEFAULT), new GreedyAI()};
        for (IAI ai : ais) {
            BoardState next = TestSupport.GAME.applyMove(s, ai.chooseMove(s));
            assertTrue(next.isTerminal(), ai.name() + " missed a win in one");
            assertEquals(0, next.winner().ordinal());
        }
    }

    @Test
    void searchAisBlockAnOpponentWhoWinsNextMove() {
        // P2 is one step from row 8 and P1 (4 steps away) cannot win first: only a wall helps.
        BoardState s = TestSupport.board(4, 0, 7, 4, 0);
        IAI[] ais = {new MinimaxAI(3), new MinimaxAI(3, true, DefaultEvaluator.DEFAULT),
                new IterativeDeepeningAI(500, 50, DefaultEvaluator.DEFAULT)};
        for (IAI ai : ais) {
            Move m = ai.chooseMove(s);
            assertTrue(m instanceof WallPlacement, ai.name() + " did not block: " + TestSupport.describe(m));
            BoardState next = TestSupport.GAME.applyMove(s, m);
            int oppDist = PathUtil.distanceOf(new WallGrid(next.walls()), PathUtil.pawn(next, 1));
            assertTrue(oppDist >= 2, ai.name() + " left the opponent one step from winning");
        }
    }

    @Test
    void hardStopsEarlyWhenItSeesAForcedWin() {
        BoardState s = TestSupport.board(1, 2, 5, 5, 0);
        IterativeDeepeningAI ai = new IterativeDeepeningAI(2000);
        ai.chooseMove(s);
        assertTrue(ai.lastStats().depthReached() <= 2);
        assertTrue(ai.lastStats().elapsedMillis() < 500);
    }

    // ---------------- Alpha-beta correctness ----------------

    @Test
    void alphaBetaGivesExactlyTheSameMoveAndValueAsPlainMinimax() {
        Random rnd = new Random(20);
        for (int i = 0; i < 12; i++) {
            BoardState s = TestSupport.randomPosition(rnd, 4 + rnd.nextInt(30));
            for (int depth = 1; depth <= 3; depth++) {
                MinimaxAI plain = new MinimaxAI(depth, false, DefaultEvaluator.DEFAULT);
                MinimaxAI pruned = new MinimaxAI(depth, true, DefaultEvaluator.DEFAULT);
                Move a = plain.chooseMove(s);
                Move b = pruned.chooseMove(s);
                assertEquals(plain.lastScore(), pruned.lastScore(), 1e-9,
                        "depth " + depth + " value differs\n" + TestSupport.ascii(s));
                assertEquals(TestSupport.describe(a), TestSupport.describe(b),
                        "depth " + depth + " move differs\n" + TestSupport.ascii(s));
            }
        }
    }

    @Test
    void alphaBetaSearchesFewerNodes() {
        Random rnd = new Random(21);
        long plainNodes = 0;
        long prunedNodes = 0;
        for (int i = 0; i < 8; i++) {
            BoardState s = TestSupport.randomPosition(rnd, 6 + rnd.nextInt(20));
            MinimaxAI plain = new MinimaxAI(3, false, DefaultEvaluator.DEFAULT);
            MinimaxAI pruned = new MinimaxAI(3, true, DefaultEvaluator.DEFAULT);
            plain.chooseMove(s);
            pruned.chooseMove(s);
            plainNodes += plain.lastStats().nodes();
            prunedNodes += pruned.lastStats().nodes();
        }
        assertTrue(prunedNodes < plainNodes, plainNodes + " vs " + prunedNodes);
    }

    // ---------------- Hard AI time limit ----------------

    @Test
    void hardAiRespectsTheTwoSecondLimitAndReturnsLegalMoves() {
        IterativeDeepeningAI ai = new IterativeDeepeningAI(2000);
        Random rnd = new Random(30);
        for (int i = 0; i < 4; i++) {
            BoardState s = i == 0 ? TestSupport.start() : TestSupport.randomPosition(rnd, 10 + rnd.nextInt(30));
            long t0 = System.nanoTime();
            Move m = ai.chooseMove(s);
            long ms = (System.nanoTime() - t0) / 1_000_000;
            assertTrue(ms <= 2000, "took " + ms + " ms");
            assertTrue(TestSupport.isLegal(s, m));
            assertTrue(ai.lastStats().depthReached() >= 1, "no depth completed");
        }
    }

    @Test
    void hardAiStillReturnsALegalMoveWithAnAbsurdlySmallLimit() {
        IterativeDeepeningAI ai = new IterativeDeepeningAI(1, 0, DefaultEvaluator.DEFAULT);
        BoardState s = TestSupport.randomPosition(new Random(31), 20);
        assertTrue(TestSupport.isLegal(s, ai.chooseMove(s)));
    }

    // ---------------- Whole-game smoke tests (engine validates every move) ----------------

    @Test
    void hardBeatsRandomFromBothSides() {
        Random rnd = new Random(40);
        for (int side = 0; side < 2; side++) {
            IAI hard = new IterativeDeepeningAI(150, 30, DefaultEvaluator.DEFAULT);
            IAI random = new RandomAI(new Random(side));
            TestSupport.GameResult r = side == 0
                    ? TestSupport.play(hard, random, 300, 2, rnd)
                    : TestSupport.play(random, hard, 300, 2, rnd);
            assertEquals(side, r.winner(), "Hard should win as " + (side == 0 ? "P1" : "P2"));
        }
    }

    @Test
    void factoryBuildsAllThreeLevels() {
        for (AILevel level : AILevel.values()) {
            IAI ai = AIFactory.create(level);
            BoardState s = TestSupport.start();
            assertTrue(TestSupport.isLegal(s, ai.chooseMove(s)), level + " illegal first move");
        }
    }
}
