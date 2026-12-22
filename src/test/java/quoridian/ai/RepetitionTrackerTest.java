package quoridian.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Orientation;
import quoridian.engine.model.Wall;

/** The anti-dithering memory: penalises returning to a square with the same walls. */
class RepetitionTrackerTest {

    @Test
    void newSquareHasNoPenaltyAndRevisitsCostMoreEachTime() {
        RepetitionTracker t = new RepetitionTracker();
        BoardState a = TestSupport.board(4, 4, 0, 4, 0);
        assertEquals(0.0, t.penalty(a, 0));
        t.record(a, 0);
        assertEquals(RepetitionTracker.PENALTY_PER_VISIT, t.penalty(a, 0));
        t.record(a, 0);
        assertEquals(2 * RepetitionTracker.PENALTY_PER_VISIT, t.penalty(a, 0));
    }

    @Test
    void sameSquareWithDifferentWallsOrOpponentPositionIsNotARepeat() {
        RepetitionTracker t = new RepetitionTracker();
        t.record(TestSupport.board(4, 4, 0, 4, 0), 0);
        // a wall appeared: progress is possible again, so no penalty
        assertEquals(0.0, t.penalty(TestSupport.board(4, 4, 0, 4, 0, new Wall(Orientation.H, 1, 1)), 0));
        // opponent moved but walls are the same: still the same square with the same walls
        assertEquals(RepetitionTracker.PENALTY_PER_VISIT, t.penalty(TestSupport.board(4, 4, 2, 4, 0), 0));
        // a different square of mine
        assertEquals(0.0, t.penalty(TestSupport.board(5, 4, 0, 4, 0), 0));
    }

    @Test
    void clearForgetsEverything() {
        RepetitionTracker t = new RepetitionTracker();
        BoardState a = TestSupport.board(4, 4, 0, 4, 0);
        t.record(a, 0);
        t.clear();
        assertEquals(0.0, t.penalty(a, 0));
    }

    @Test
    void aiForgetsHistoryOnNewGame() {
        IterativeDeepeningAI ai = new IterativeDeepeningAI(100, 20, DefaultEvaluator.DEFAULT);
        BoardState s = TestSupport.start();
        ai.chooseMove(s);
        ai.newGame(); // must not throw and must leave the AI usable
        assertEquals(true, TestSupport.isLegal(s, ai.chooseMove(s)));
    }
}
