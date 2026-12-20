package quoridian.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Orientation;
import quoridian.engine.model.Pawn;
import quoridian.engine.model.Player;
import quoridian.engine.model.Position;
import quoridian.engine.model.PawnMove;
import quoridian.engine.model.Wall;
import quoridian.engine.model.WallPlacement;

/** Behavioural checks for move application and turn switching. */
class MoveApplyTest {

    private BoardState board(int p1Row, int p1Col, int p2Row, int p2Col, Wall... walls) {
        List<Pawn> pawns = List.of(
                new Pawn(new Position(p1Row, p1Col), Player.P1, 0),
                new Pawn(new Position(p2Row, p2Col), Player.P2, 8));
        Set<Wall> wallSet = new HashSet<>();
        for (Wall w : walls) {
            wallSet.add(w);
        }
        return new BoardState(pawns, wallSet, new int[] {10, 10}, 0);
    }

    @Test
    void pawnMoveAdvancesAndSwitchesTurn() {
        BoardState state = board(8, 4, 0, 4);
        BoardState next = new PawnMove(new Position(8, 4), new Position(7, 4), false).apply(state);

        // P1 pawn advanced one square.
        assertEquals(7, next.pawns().get(0).position().row());
        // Turn passed to P2.
        assertEquals(1, next.currentPlayer());
        // P2 pawn untouched.
        assertEquals(0, next.pawns().get(1).position().row());
    }

    @Test
    void pawnMoveIsImmutable() {
        BoardState state = board(8, 4, 0, 4);
        BoardState next = new PawnMove(new Position(8, 4), new Position(7, 4), false).apply(state);

        // Original state unchanged (immutability).
        assertEquals(8, state.pawns().get(0).position().row());
        // The new state is a different object.
        assertFalse(state == next);
        assertNotNull(next);
    }

    @Test
    void jumpSwitchesTurnAndKeepsPawnFlag() {
        BoardState state = board(8, 4, 7, 4);
        // P1 at (8,4) jumps straight over P2 at (7,4) onto (6,4).
        BoardState next = new PawnMove(new Position(8, 4), new Position(6, 4), true).apply(state);
        assertEquals(6, next.pawns().get(0).position().row());
        assertEquals(1, next.currentPlayer());
    }

    @Test
    void wallPlacementAddsWallAndDecrement() {
        BoardState state = board(8, 4, 0, 4);
        WallPlacement move = new WallPlacement(new Wall(Orientation.H, 4, 4), 0);
        BoardState next = move.apply(state);

        // Wall is now on the board.
        assertTrue(next.walls().contains(new Wall(Orientation.H, 4, 4)));
        // P1's supply decremented (10 -> 9).
        assertEquals(9, next.wallsLeft()[0]);
        // P2's supply untouched.
        assertEquals(10, next.wallsLeft()[1]);
        // Turn passed to P2.
        assertEquals(1, next.currentPlayer());
    }

    @Test
    void consecutiveWallPlacementsDecrementEachPlayer() {
        // P1 places, then P2 places: each decrements only their own supply.
        BoardState state = board(8, 4, 0, 4);
        BoardState afterP1 = new WallPlacement(new Wall(Orientation.H, 4, 4), 0).apply(state);
        BoardState afterP2 =
                new WallPlacement(new Wall(Orientation.V, 3, 4), 1).apply(afterP1);

        assertEquals(9, afterP1.wallsLeft()[0]);
        assertEquals(10, afterP1.wallsLeft()[1]);
        assertEquals(9, afterP2.wallsLeft()[0]);
        assertEquals(9, afterP2.wallsLeft()[1]);
    }

    @Test
    void applyMoveRoundTripMatchesLegalGenerator() {
        // A move produced by the legal generator must apply cleanly and switch
        // the turn, which is the invariant Game.applyMove relies on.
        BoardState state = board(8, 4, 0, 4);
        quoridian.engine.rules.LegalMoveGenImpl gen = new quoridian.engine.rules.LegalMoveGenImpl();
        List<quoridian.engine.model.Move> moves = gen.pawnMoves(state);
        assertFalse(moves.isEmpty());
        quoridian.engine.model.Move move = moves.get(0);
        BoardState next = move.apply(state);
        assertEquals(1 - state.currentPlayer(), next.currentPlayer());
    }
}
