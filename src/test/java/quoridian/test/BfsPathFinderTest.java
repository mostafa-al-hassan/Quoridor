package quoridian.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import quoridian.engine.model.*;
import quoridian.engine.rules.BfsPathFinder;

/** Sanity checks for the BFS path-finder. */
class BfsPathFinderTest {

    private BoardState board(List<Pawn> pawns, List<Wall> walls) {
        return new BoardState(pawns, new java.util.HashSet<>(walls), new int[] {10, 10}, 0);
    }

    private BoardState emptyBoard() {
        List<Pawn> pawns = List.of(
                new Pawn(new Position(8, 4), Player.P1, 0),
                new Pawn(new Position(0, 4), Player.P2, 8));
        return board(pawns, List.of());
    }

    @Test
    void noWallsShortestPathIsEight() {
        BfsPathFinder pf = new BfsPathFinder();
        assertEquals(8, pf.shortestPath(emptyBoard(), 0));
        assertEquals(8, pf.shortestPath(emptyBoard(), 1));
    }

    @Test
    void singleWallReroutesToAdjacentColumn() {
        BfsPathFinder pf = new BfsPathFinder();
        // H(4,4) blocks the column-4 crossing, but column 3 stays open, so P1
        // reroutes up column 3 (9 steps) rather than detouring around the wall.
        List<Wall> walls = List.of(new Wall(Orientation.H, 4, 4));
        assertEquals(9, pf.shortestPath(board(pawns(), walls), 0));
    }

    @Test
    void threeWallsForceDetour() {
        BfsPathFinder pf = new BfsPathFinder();
        // H(4,3),H(4,4),H(4,5) block columns 3-6 at rows 4-5, so P1 must detour
        // to column 2, adding 2 steps => 10.
        List<Wall> walls =
                List.of(new Wall(Orientation.H, 4, 3), new Wall(Orientation.H, 4, 4), new Wall(Orientation.H, 4, 5));
        assertEquals(10, pf.shortestPath(board(pawns(), walls), 0));
    }

    @Test
    void fullBarrierDisconnectsPlayer() {
        BfsPathFinder pf = new BfsPathFinder();
        // Horizontal walls H(4,0)..H(4,7) form a complete barrier across rows
        // 4-5, so P1 can never reach row 0.
        List<Wall> walls = List.of(
                new Wall(Orientation.H, 4, 0), new Wall(Orientation.H, 4, 1),
                new Wall(Orientation.H, 4, 2), new Wall(Orientation.H, 4, 3),
                new Wall(Orientation.H, 4, 4), new Wall(Orientation.H, 4, 5),
                new Wall(Orientation.H, 4, 6), new Wall(Orientation.H, 4, 7));
        assertEquals(-1, pf.shortestPath(board(pawns(), walls), 0));
        assertFalse(pf.reachabilityValid(board(pawns(), walls)));
    }

    @Test
    void partialBarrierStillHasPath() {
        BfsPathFinder pf = new BfsPathFinder();
        // Only H(4,4) placed: P1 can still reach row 0 by going around it.
        List<Wall> walls = List.of(new Wall(Orientation.H, 4, 4));
        assertTrue(pf.reachabilityValid(board(pawns(), walls)));
    }

    private List<Pawn> pawns() {
        return List.of(
                new Pawn(new Position(8, 4), Player.P1, 0),
                new Pawn(new Position(0, 4), Player.P2, 8));
    }
}
