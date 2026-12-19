package quoridian.engine.model;

/**
 * An immutable wall: an orientation and an anchor (r, c), with r, c in [0, 7].
 *
 * <p>A wall spans exactly two cells and sits on the grid line between them:</p>
 * <ul>
 *   <li>{@code H(r, c)} blocks vertical movement across the edge below cells
 *       (r,c) and (r,c+1).</li>
 *   <li>{@code V(r, c)} blocks horizontal movement across the edge right of
 *       cells (r,c) and (r+1,c).</li>
 * </ul>
 */
public record Wall(Orientation orientation, int r, int c) {

    /**
     * Canonical key for this wall. Used for O(1) overlap/cross checks and to
     * build the "walls used" set shared between players for the path rule.
     */
    public String canonicalId() {
        return orientation.name() + "(" + r + "," + c + ")";
    }
}
