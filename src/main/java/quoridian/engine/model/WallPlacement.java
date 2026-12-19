package quoridian.engine.model;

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
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
