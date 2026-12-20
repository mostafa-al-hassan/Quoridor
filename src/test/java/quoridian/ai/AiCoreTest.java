package quoridian.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Move;
import quoridian.engine.model.PawnMove;
import quoridian.engine.model.Wall;
import quoridian.engine.model.WallPlacement;
import quoridian.engine.rules.BfsPathFinder;
import quoridian.engine.rules.WallGrid;

/** Unit tests of the AI building blocks: path util, move generator, evaluation. */
class AiCoreTest {

    // ---------------- PathUtil vs the engine's BFS ----------------

    @Test
    void myDistanceMatchesEngineBfsOnRandomPositions() {
        Random rnd = new Random(1);
        BfsPathFinder engine = new BfsPathFinder();
        for (int i = 0; i < 300; i++) {
            BoardState s = TestSupport.randomPosition(rnd, rnd.nextInt(70));
            WallGrid g = new WallGrid(s.walls());
            for (int p = 0; p < 2; p++) {
                assertEquals(engine.shortestPath(s, p), PathUtil.distanceOf(g, PathUtil.pawn(s, p)),
                        "distance mismatch for player " + p + "\n" + TestSupport.ascii(s));
            }
        }
    }

    @Test
    void shortestPathIsAValidWalkOfCorrectLength() {
        Random rnd = new Random(2);
        for (int i = 0; i < 200; i++) {
            BoardState s = TestSupport.randomPosition(rnd, rnd.nextInt(70));
            WallGrid g = new WallGrid(s.walls());
            var pawn = PathUtil.pawn(s, rnd.nextInt(2));
            int[] path = PathUtil.shortestPath(g, pawn.position().row(), pawn.position().col(), pawn.goalRow());
            assertNotNull(path);
            assertEquals(PathUtil.distanceOf(g, pawn), path.length - 1);
            assertEquals(pawn.position().row() * 9 + pawn.position().col(), path[0]);
            assertEquals(pawn.goalRow(), path[path.length - 1] / 9);
            for (int k = 0; k + 1 < path.length; k++) {
                boolean ok = false;
                for (int d = 0; d < 4; d++) {
                    int r = path[k] / 9 + new int[] {-1, 1, 0, 0}[d];
                    int c = path[k] % 9 + new int[] {0, 0, -1, 1}[d];
                    if (r * 9 + c == path[k + 1] && PathUtil.canStep(g, path[k] / 9, path[k] % 9, d)) {
                        ok = true;
                    }
                }
                assertTrue(ok, "step " + k + " crosses a wall or is not adjacent");
            }
        }
    }

    // ---------------- Move generator ----------------

    @Test
    void orderedMovesAreAlwaysLegalAndNonEmpty() {
        Random rnd = new Random(3);
        MoveGenerator gen = new MoveGenerator();
        for (int i = 0; i < 150; i++) {
            BoardState s = TestSupport.randomPosition(rnd, rnd.nextInt(60));
            List<Move> moves = gen.orderedMoves(s);
            assertFalse(moves.isEmpty());
            for (Move m : moves) {
                assertTrue(TestSupport.isLegal(s, m),
                        TestSupport.describe(m) + " is illegal\n" + TestSupport.ascii(s));
            }
        }
    }

    @Test
    void orderedMovesContainEveryLegalPawnMove() {
        Random rnd = new Random(4);
        MoveGenerator gen = new MoveGenerator();
        for (int i = 0; i < 100; i++) {
            BoardState s = TestSupport.randomPosition(rnd, rnd.nextInt(60));
            long expected = gen.pawnMoves(s).size();
            long got = gen.orderedMoves(s).stream().filter(m -> m instanceof PawnMove).count();
            assertEquals(expected, got);
        }
    }

    @Test
    void wallCountIsBoundedAndPawnMovesComeFirstAtStart() {
        MoveGenerator gen = new MoveGenerator();
        List<Move> moves = gen.orderedMoves(TestSupport.start());
        long walls = moves.stream().filter(m -> m instanceof WallPlacement).count();
        assertTrue(walls <= MoveGenerator.DEFAULT_MAX_WALLS);
        assertTrue(moves.get(0) instanceof PawnMove, "advancing should be ranked above early walls");
    }

    @Test
    void noWallsLeftMeansNoWallMoves() {
        BoardState s = new BoardState(TestSupport.start().pawns(), java.util.Set.of(), new int[] {0, 10}, 0);
        for (Move m : new MoveGenerator().orderedMoves(s)) {
            assertTrue(m instanceof PawnMove);
        }
    }

    // ---------------- Evaluation ----------------

    @Test
    void startPositionIsBalanced() {
        assertEquals(0.0, DefaultEvaluator.DEFAULT.evaluate(TestSupport.start(), 0), 1e-9);
        assertEquals(0.0, DefaultEvaluator.DEFAULT.evaluate(TestSupport.start(), 1), 1e-9);
    }

    @Test
    void evaluationIsAntisymmetric() {
        Random rnd = new Random(5);
        for (int i = 0; i < 300; i++) {
            BoardState s = TestSupport.randomPosition(rnd, rnd.nextInt(70));
            assertEquals(DefaultEvaluator.DEFAULT.evaluate(s, 0), -DefaultEvaluator.DEFAULT.evaluate(s, 1),
                    1e-9, TestSupport.ascii(s));
        }
    }

    @Test
    void beingCloserToTheGoalScoresHigher() {
        BoardState closeP1 = TestSupport.board(3, 4, 0, 4, 0);   // P1 needs 3, P2 needs 8
        BoardState farP1 = TestSupport.board(7, 4, 0, 4, 0);     // P1 needs 7, P2 needs 8
        assertTrue(DefaultEvaluator.DEFAULT.evaluate(closeP1, 0) > DefaultEvaluator.DEFAULT.evaluate(farP1, 0));
    }

    @Test
    void sideToMoveOneStepAwayScoresImminentWin() {
        BoardState s = TestSupport.board(1, 4, 3, 4, 0);          // P1 to move, one step from row 0
        assertEquals(Evaluator.IMMINENT, DefaultEvaluator.DEFAULT.evaluate(s, 0));
        assertEquals(-Evaluator.IMMINENT, DefaultEvaluator.DEFAULT.evaluate(s, 1));
    }

    @Test
    void terminalPositionIsWinScore() {
        BoardState s = TestSupport.board(0, 4, 3, 4, 1);          // P1 already on row 0
        assertEquals(Evaluator.WIN, DefaultEvaluator.DEFAULT.evaluate(s, 0));
        assertEquals(-Evaluator.WIN, DefaultEvaluator.DEFAULT.evaluate(s, 1));
    }

    @Test
    void wallWeightChangesTheScore() {
        BoardState s = new BoardState(TestSupport.start().pawns(), java.util.Set.of(), new int[] {10, 6}, 0);
        double a = new DefaultEvaluator(EvalWeights.DEFAULT.withWalls(0)).evaluate(s, 0);
        double b = new DefaultEvaluator(EvalWeights.DEFAULT.withWalls(2)).evaluate(s, 0);
        assertEquals(0.0, a, 1e-9);
        assertEquals(8.0, b, 1e-9); // 4 more walls * weight 2
    }

    @Test
    void trappedPawnHasLowerMobility() {
        // P1 in the corner (8,0): fewer open neighbours than P2 in the open at (0,4) -> negative mobility term
        BoardState s = TestSupport.board(8, 0, 0, 4, 0);
        double noMob = new DefaultEvaluator(EvalWeights.DEFAULT.withMobility(0)).evaluate(s, 0);
        double mob = new DefaultEvaluator(EvalWeights.DEFAULT.withMobility(1)).evaluate(s, 0);
        assertTrue(mob < noMob);
    }

    @Test
    void sampleWallIsLegalForSanity() {
        assertTrue(TestSupport.isLegal(TestSupport.start(), new WallPlacement(new Wall(
                quoridian.engine.model.Orientation.H, 3, 3), 0)));
    }
}
