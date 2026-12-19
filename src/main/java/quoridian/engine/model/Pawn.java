package quoridian.engine.model;

/** An immutable pawn: its position, owner, and goal row. */
public record Pawn(Position position, Player player, int goalRow) {
}
