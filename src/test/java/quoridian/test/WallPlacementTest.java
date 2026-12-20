package quoridian.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import quoridian.engine.model.Wall;
import quoridian.engine.model.WallPlacement;
import quoridian.engine.rules.LegalMoveGenImpl;

/** Behavioural checks for wall placement generation and validity. */
class WallPlacementTest {

    private final LegalMoveGenImpl gen = new LegalMoveGenImpl();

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
    void emptyBoardAllPlacementsLegal() {
        BoardState state = board(8, 4, 0, 4);
        List<WallPlacement> placements = gen.wallPlacements(state);
        // 8x8 = 64 horizontal + 64 vertical = 128 possible placements.
        assertEquals(128, placements.size());
    }

    @Test
    void overlappingWallIsInvalid() {
        // H(4,4) already on board: H(4,4), H(4,3), H(4,5) all overlap.
        BoardState state = board(8, 4, 0, 4, new Wall(Orientation.H, 4, 4));
        assertFalse(gen.isWallValid(state, new Wall(Orientation.H, 4, 4)));
        assertFalse(gen.isWallValid(state, new Wall(Orientation.H, 4, 3)));
        assertFalse(gen.isWallValid(state, new Wall(Orientation.H, 4, 5)));
        // H(4,2) and H(4,6) do not overlap.
        assertTrue(gen.isWallValid(state, new Wall(Orientation.H, 4, 2)));
        assertTrue(gen.isWallValid(state, new Wall(Orientation.H, 4, 6)));
    }

    @Test
    void crossingWallIsInvalid() {
        // H(4,4) already on board: V(4,4) and V(3,4) cross it.
        BoardState state = board(8, 4, 0, 4, new Wall(Orientation.H, 4, 4));
        assertFalse(gen.isWallValid(state, new Wall(Orientation.V, 4, 4)));
        assertFalse(gen.isWallValid(state, new Wall(Orientation.V, 3, 4)));
        // V(4,3) does not cross H(4,4).
        assertTrue(gen.isWallValid(state, new Wall(Orientation.V, 4, 3)));
    }

    @Test
    void pathRuleAllowsDetour() {
        // A single wall never blocks a path on an empty board — there is always
        // a way around.
        BoardState state = board(8, 4, 0, 4);
        assertTrue(gen.isWallValid(state, new Wall(Orientation.H, 4, 4)));
        assertTrue(gen.isWallValid(state, new Wall(Orientation.V, 4, 4)));
    }

    @Test
    void noWallsLeftNoPlacements() {
        BoardState state = board(8, 4, 0, 4);
        // Override wallsLeft to 0 for P1.
        BoardState noWalls = new BoardState(state.pawns(), state.walls(), new int[] {0, 10}, 0);
        List<WallPlacement> placements = gen.wallPlacements(noWalls);
        assertTrue(placements.isEmpty());
    }

    @Test
    void wallPlacementsRespectsOverlapAndCross() {
        // With H(4,4) on board, placements should exclude overlapping and
        // crossing walls.
        BoardState state = board(8, 4, 0, 4, new Wall(Orientation.H, 4, 4));
        List<WallPlacement> placements = gen.wallPlacements(state);

        // None of the returned placements should be H(4,3), H(4,4), H(4,5)
        // (overlap) or V(3,4), V(4,4) (cross).
        for (WallPlacement p : placements) {
            Wall w = p.wall();
            assertFalse(w.orientation() == Orientation.H && w.r() == 4 && Math.abs(w.c() - 4) <= 1,
                    "overlapping horizontal wall should not be generated: " + w);
            assertFalse(w.orientation() == Orientation.V && w.c() == 4 && (w.r() == 4 || w.r() == 3),
                    "crossing vertical wall should not be generated: " + w);
        }
    }
}
