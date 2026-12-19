package quoridian.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Pawn;
import quoridian.engine.model.Player;
import quoridian.engine.model.Position;
import quoridian.engine.rules.WinConditionChecker;

/** Sanity checks for the win-condition checker. */
class WinConditionCheckerTest {

    private final WinConditionChecker wc = new WinConditionChecker();

    private BoardState board(int p1Row, int p2Row) {
        List<Pawn> pawns = List.of(
                new Pawn(new Position(p1Row, 4), Player.P1, 0),
                new Pawn(new Position(p2Row, 4), Player.P2, 8));
        return new BoardState(pawns, new java.util.HashSet<>(), new int[] {10, 10}, 0);
    }

    @Test
    void noWinnerWhileBothInPlay() {
        BoardState state = board(3, 5);
        assertFalse(wc.isTerminal(state));
        assertNull(wc.winner(state));
    }

    @Test
    void p1WinsOnRowZero() {
        BoardState state = board(0, 5);
        assertTrue(wc.isTerminal(state));
        assertEquals(Player.P1, wc.winner(state));
    }

    @Test
    void p2WinsOnRowEight() {
        BoardState state = board(3, 8);
        assertTrue(wc.isTerminal(state));
        assertEquals(Player.P2, wc.winner(state));
    }
}
