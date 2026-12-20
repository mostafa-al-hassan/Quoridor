package quoridian.engine.model;

import java.util.HashSet;
import java.util.Set;

/** A wall placement move by a given player (0 or 1). */
public class WallPlacement extends Move {

    private final Wall wall;
    private final int player;

    public WallPlacement(Wall wall, int player) {
        this.wall = wall;
        this.player = player;
    }

    public Wall wall() {
        return wall;
    }

    public int player() {
        return player;
    }

    @Override
    public BoardState apply(BoardState state) {
        // Add the wall, decrement this player's wall supply, and pass the turn.
        // The caller (Game) has already validated that this placement is legal.
        Set<Wall> newWalls = new HashSet<>(state.walls());
        newWalls.add(wall);

        int[] newWallsLeft = state.wallsLeft().clone();
        newWallsLeft[state.currentPlayer()]--;

        int nextPlayer = 1 - state.currentPlayer();
        return new BoardState(state.pawns(), newWalls, newWallsLeft, nextPlayer);
    }
}
