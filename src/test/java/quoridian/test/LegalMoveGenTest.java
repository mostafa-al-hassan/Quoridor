package quoridian.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Orientation;
import quoridian.engine.model.Pawn;
import quoridian.engine.model.PawnMove;
import quoridian.engine.model.Player;
import quoridian.engine.model.Position;
import quoridian.engine.model.Wall;
import quoridian.engine.rules.LegalMoveGenImpl;

/** Behavioural checks for the pawn move generator. */
class LegalMoveGenTest {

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

    /** The jump moves among the generated moves. */
    private static List<PawnMove> jumps(List<? extends quoridian.engine.model.Move> moves) {
        List<PawnMove> jumps = new ArrayList<>();
        for (quoridian.engine.model.Move m : moves) {
            PawnMove pm = (PawnMove) m;
            if (pm.jumped()) {
                jumps.add(pm);
            }
        }
        return jumps;
    }

    @Test
    void fourOpenMovesWhenNothingBlocks() {
        // P1 at (5,4) with an empty board: up, down, left, right.
        BoardState state = board(5, 4, 3, 4);
        assertEquals(4, gen.pawnMoves(state).size());
    }

    @Test
    void backwardAndSidewaysAreLegal() {
        // P1 at the top edge: cannot go up (off board) but can go down/left/right.
        BoardState state = board(0, 4, 3, 4);
        assertEquals(3, gen.pawnMoves(state).size());
    }

    @Test
    void wallBlocksOneDirection() {
        // H(4,4) blocks the vertical edge between (4,4) and (5,4): blocks up.
        BoardState state = board(5, 4, 3, 4, new Wall(Orientation.H, 4, 4));
        assertEquals(3, gen.pawnMoves(state).size());
    }

    @Test
    void straightJumpWhenLandingIsClear() {
        // P1 (5,4) jumps over P2 (4,4): straight to (3,4) plus two diagonal
        // sidesteps (4,3) and (4,5) — on P2's row beside P2; plus the three
        // normal moves down/left/right.
        BoardState state = board(5, 4, 4, 4);
        List<PawnMove> moves = (List<PawnMove>) (List<?>) gen.pawnMoves(state);
        assertEquals(6, moves.size());

        Set<Position> jumpLands = new HashSet<>();
        for (PawnMove m : jumps(moves)) {
            jumpLands.add(m.to());
        }
        assertEquals(3, jumps(moves).size());
        assertTrue(jumpLands.contains(new Position(3, 4)));
        assertTrue(jumpLands.contains(new Position(4, 3)));
        assertTrue(jumpLands.contains(new Position(4, 5)));
    }

    @Test
    void sidestepWhenStraightIsWallBlocked() {
        // P1 (5,4) jumps over P2 (4,4). H(3,4) blocks the straight landing (3,4),
        // so only the side jumps to (4,3) and (4,5) remain — on P2's row beside P2.
        BoardState state = board(5, 4, 4, 4, new Wall(Orientation.H, 3, 4));
        List<PawnMove> moves = (List<PawnMove>) (List<?>) gen.pawnMoves(state);
        assertEquals(5, moves.size()); // 3 normal + 2 sidesteps

        Set<Position> jumpLands = new HashSet<>();
        for (PawnMove m : jumps(moves)) {
            jumpLands.add(m.to());
        }
        assertEquals(2, jumps(moves).size());
        assertTrue(jumpLands.contains(new Position(4, 3)));
        assertTrue(jumpLands.contains(new Position(4, 5)));
        assertFalse(jumpLands.contains(new Position(3, 4)));
    }

    @Test
    void wallBetweenPawnsBlocksJump() {
        // H(4,4) sits between P1 (5,4) and P2 (4,4): the up-jump is illegal,
        // but the pawn can still step down/left/right.
        BoardState state = board(5, 4, 4, 4, new Wall(Orientation.H, 4, 4));
        List<PawnMove> moves = (List<PawnMove>) (List<?>) gen.pawnMoves(state);
        assertEquals(3, moves.size());
        assertTrue(jumps(moves).isEmpty());
    }

    @Test
    void wallBlocksOneSidestep() {
        // P1 (5,4) jumps over P2 (4,4). H(3,4) blocks straight landing (3,4);
        // V(4,3) blocks the edge between P2 (4,4) and left side cell (4,3), so only
        // the right sidestep (4,5) remains among the jumps.
        BoardState state = board(5, 4, 4, 4,
                new Wall(Orientation.H, 3, 4), new Wall(Orientation.V, 4, 3));
        List<PawnMove> moves = (List<PawnMove>) (List<?>) gen.pawnMoves(state);
        // V(4,3) also blocks the left normal move, so only down/right remain.
        assertEquals(3, moves.size()); // 2 normal + 1 sidestep
        assertEquals(1, jumps(moves).size());
        assertEquals(new Position(4, 5), jumps(moves).get(0).to());
    }

    @Test
    void jumpNearSideEdgeOneSidestepOffBoard() {
        // P1 (0,4) jumps right over P2 (0,5). Straight to (0,6); sidesteps are
        // (-1,5) off board and (1,5) on board — on P2's column beside P2.
        BoardState state = board(0, 4, 0, 5);
        List<PawnMove> moves = (List<PawnMove>) (List<?>) gen.pawnMoves(state);
        assertEquals(4, moves.size()); // 2 normal (down,left) + 2 jumps (straight, one sidestep)
        assertEquals(2, jumps(moves).size());
        Set<Position> jumpLands = new HashSet<>();
        for (PawnMove m : jumps(moves)) {
            jumpLands.add(m.to());
        }
        assertTrue(jumpLands.contains(new Position(0, 6)));
        assertTrue(jumpLands.contains(new Position(1, 5)));
        assertFalse(jumpLands.contains(new Position(-1, 5)));
    }

    @Test
    void jumpTowardBoardEdgeGivesSideJumps() {
        // P1 (7,4) adjacent to P2 (8,4). Straight down (9,4) is off board, but
        // the sidesteps (8,3) and (8,5) are on board — on P2's row beside P2.
        BoardState state = board(7, 4, 8, 4);
        List<PawnMove> moves = (List<PawnMove>) (List<?>) gen.pawnMoves(state);
        assertEquals(5, moves.size()); // 3 normal (up,left,right) + 2 sidesteps
        assertEquals(2, jumps(moves).size());
        Set<Position> jumpLands = new HashSet<>();
        for (PawnMove m : jumps(moves)) {
            jumpLands.add(m.to());
        }
        assertTrue(jumpLands.contains(new Position(8, 3)));
        assertTrue(jumpLands.contains(new Position(8, 5)));
    }

    @Test
    void noJumpWhenNotAdjacent() {
        // P1 (6,4), P2 (3,4): far apart, only normal steps (up/down/left/right).
        BoardState state = board(6, 4, 3, 4);
        List<PawnMove> moves = (List<PawnMove>) (List<?>) gen.pawnMoves(state);
        assertEquals(4, moves.size());
        assertTrue(jumps(moves).isEmpty());
    }
}
