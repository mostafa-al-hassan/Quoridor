/**
 * JavaFX presentation and integration layer for Quoridor.
 *
 * <p>{@link quoridian.gui.MainApp} owns the current immutable game state,
 * delegates move validation to the engine, and runs AI search in a JavaFX
 * {@code Task} on a dedicated background executor. {@link quoridian.gui.BoardPane}
 * renders the 9x9 board, pawns, walls, and legal move targets.</p>
 */
package quoridian.gui;
