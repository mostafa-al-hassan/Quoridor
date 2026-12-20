package quoridian.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
import quoridian.engine.rules.GameImpl;

/** Behavioural checks for the Game orchestration layer. */
class GameImplTest {

    private final GameImpl game = new GameImpl();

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
    void legalPawnMoveAppliesAndSwitchesTurn() {
        BoardState state = board(8, 4, 0, 4);
        BoardState next = game.applyMove(state, new PawnMove(new Position(8, 4), new Position(7, 4), false));
        assertEquals(7, next.pawns().get(0).position().row());
        assertEquals(1, next.currentPlayer());
    }

    @Test
    void legalWallPlacementAppliesAndSwitchesTurn() {
        BoardState state = board(8, 4, 0, 4);
        BoardState next = game.applyMove(state, new WallPlacement(new Wall(Orientation.H, 4, 4), 0));
        assertTrue(next.walls().contains(new Wall(Orientation.H, 4, 4)));
        assertEquals(1, next.currentPlayer());
    }

    @Test
    void illegalPawnMoveRejected() {
        BoardState state = board(8, 4, 0, 4);
        // P1 at (8,4) cannot jump straight onto (6,4) — P2 is at (0,4), not adjacent.
        assertThrows(IllegalArgumentException.class, () ->
                game.applyMove(state, new PawnMove(new Position(8, 4), new Position(6, 4), true)));
    }

    @Test
    void illegalWallPlacementRejected() {
        BoardState state = board(8, 4, 0, 4);
        // H(4,4) is a legal wall, but the exact same wall applied by P2 would
        // still be legal; test a clearly illegal one instead: a wall that
        // overlaps an existing wall is rejected by the generator.
        BoardState withWall = game.applyMove(state, new WallPlacement(new Wall(Orientation.H, 4, 4), 0));
        // H(4,3) overlaps H(4,4): not a legal placement.
        assertThrows(IllegalArgumentException.class, () ->
                game.applyMove(withWall, new WallPlacement(new Wall(Orientation.H, 4, 3), 1)));
    }

    @Test
    void allLegalMovesIncludesPawnAndWall() {
        BoardState state = board(8, 4, 0, 4);
        List<quoridian.engine.model.Move> moves = game.allLegalMoves(state);
        boolean hasPawn = moves.stream().anyMatch(m -> m instanceof PawnMove);
        boolean hasWall = moves.stream().anyMatch(m -> m instanceof WallPlacement);
        assertTrue(hasPawn, "should include pawn moves");
        assertTrue(hasWall, "should include wall placements");
    }

    @Test
    void noWallsLeftNoWallMoves() {
        BoardState state = board(8, 4, 0, 4);
        BoardState noWalls = new BoardState(state.pawns(), state.walls(), new int[] {0, 0}, 0);
        List<quoridian.engine.model.Move> moves = game.allLegalMoves(noWalls);
        assertFalse(moves.stream().anyMatch(m -> m instanceof WallPlacement), "no walls left");
        assertTrue(moves.stream().anyMatch(m -> m instanceof PawnMove), "pawns still move");
    }
}
