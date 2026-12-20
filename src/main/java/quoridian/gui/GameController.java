package quoridian.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import quoridian.ai.AIFactory;
import quoridian.ai.IAI;
import quoridian.ai.SearchStats;
import quoridian.engine.model.BoardState;
import quoridian.engine.model.Move;
import quoridian.engine.model.Pawn;
import quoridian.engine.model.PawnMove;
import quoridian.engine.model.Player;
import quoridian.engine.model.Position;
import quoridian.engine.model.Wall;
import quoridian.engine.model.WallPlacement;
import quoridian.engine.rules.BfsPathFinder;
import quoridian.engine.rules.GameImpl;
import quoridian.engine.rules.LegalMoveGenImpl;

/**
 * (Dev C) Game flow for the GUI: holds the current position and the history, validates human
 * input through the engine, and runs the computer player on a background thread.
 *
 * <p>This class contains no JavaFX nodes on purpose: the views only talk to it through
 * {@link Listener}. All listener callbacks are delivered on the UI thread via the
 * {@code uiThread} executor (the app passes {@code Platform::runLater}), so the views never
 * touch a node from the AI thread. The engine and AI are used as they are (no changes there).</p>
 *
 * <p>Threading rule: every public method must be called on the UI thread. The only code that
 * runs elsewhere is {@code IAI.chooseMove}, on a daemon thread, which works on an immutable
 * {@link BoardState} snapshot.</p>
 */
public final class GameController {

    /** Callbacks for the view. Always invoked on the UI thread. */
    public interface Listener {
        /** The position, history or winner changed: redraw everything. */
        void onStateChanged();

        /** A short message for the player; {@code error} is true for invalid moves. */
        void onMessage(String text, boolean error);

        /** The computer started or stopped thinking. */
        void onAiThinking(boolean thinking);
    }

    /** Easy/Medium answer instantly; a short pause makes the computer's move easier to follow. */
    private static final long MIN_AI_DELAY_MS = 350;

    private final GameConfig config;
    private final Consumer<Runnable> uiThread;
    private final Listener listener;

    private final GameImpl game = new GameImpl();
    private final LegalMoveGenImpl moveGen = new LegalMoveGenImpl();
    private final BfsPathFinder pathFinder = new BfsPathFinder();

    /** Every position of the game so far (index 0 = start); {@code cursor} is the current one. */
    private final List<BoardState> history = new ArrayList<>();
    private int cursor;

    private IAI ai;
    /** Incremented to invalidate an AI computation that is still running (reset/undo/dispose). */
    private int aiToken;
    private boolean thinking;
    private boolean disposed;
    private SearchStats lastStats = SearchStats.NONE;

    // Cache of the human's legal pawn destinations for the current position.
    private BoardState cachedFor;
    private List<PawnMove> cachedMoves = List.of();

    public GameController(GameConfig config, Consumer<Runnable> uiThread, Listener listener) {
        this.config = config;
        this.uiThread = uiThread;
        this.listener = listener;
        history.add(initialState());
        cursor = 0;
        ai = newAi();
    }

    /** Standard start: P1 (8,4) -> row 0, P2 (0,4) -> row 8, 10 walls each, P1 moves first. */
    public static BoardState initialState() {
        return new BoardState(
                List.of(new Pawn(new Position(8, 4), Player.P1, 0),
                        new Pawn(new Position(0, 4), Player.P2, 8)),
                Set.of(), new int[] {10, 10}, 0);
    }

    // ---------------------------------------------------------------- queries

    public GameConfig config() {
        return config;
    }

    public BoardState state() {
        return history.get(cursor);
    }

    public boolean isGameOver() {
        return state().isTerminal();
    }

    /** Winner as player index (0/1), or -1 while the game is running. */
    public int winnerIndex() {
        Player w = state().winner();
        return w == null ? -1 : w.ordinal();
    }

    public boolean isAiThinking() {
        return thinking;
    }

    /** True when the user may act now (game running, and it is a human's turn). */
    public boolean isHumanTurn() {
        return !disposed && !isGameOver() && !thinking && isHumanToMove(state());
    }

    /** Legal destination squares of the player to move (empty unless it is a human's turn). */
    public List<Position> legalTargets() {
        List<Position> out = new ArrayList<>();
        if (isHumanTurn()) {
            for (PawnMove m : humanPawnMoves()) {
                out.add(m.to());
            }
        }
        return out;
    }

    /** True if the player to move may place {@code wall} now (rules, path rule, walls left). */
    public boolean canPlaceWall(Wall wall) {
        return isHumanTurn() && wallRejection(wall) == null;
    }

    public int wallsLeft(int player) {
        return state().wallsLeft()[player];
    }

    public SearchStats lastAiStats() {
        return lastStats;
    }

    public String aiName() {
        return ai == null ? "" : ai.name();
    }

    /** "Player 1" / "Player 2" in Human vs Human, "You" / "Computer (Hard)" otherwise. */
    public String playerName(int player) {
        if (!config.vsComputer()) {
            return "Player " + (player + 1);
        }
        return player == config.humanPlayer() ? "You" : "Computer (" + levelName() + ")";
    }

    /** Text for the turn indicator. */
    public String turnText() {
        if (isGameOver()) {
            return winnerText();
        }
        int p = state().currentPlayer();
        if (!config.vsComputer()) {
            return "Player " + (p + 1) + "'s turn";
        }
        return p == config.humanPlayer() ? "Your turn" : "Computer is thinking...";
    }

    /** Text for the winner announcement ("" while the game runs). */
    public String winnerText() {
        int w = winnerIndex();
        if (w < 0) {
            return "";
        }
        if (!config.vsComputer()) {
            return "Player " + (w + 1) + " wins!";
        }
        return w == config.humanPlayer() ? "You win!" : "Computer wins!";
    }

    // ---------------------------------------------------------------- human input

    /** The human clicked a square. Returns true if the pawn was moved. */
    public boolean tryMove(Position to) {
        if (!isHumanTurn()) {
            return false;
        }
        for (PawnMove m : humanPawnMoves()) {
            if (m.to().equals(to)) {
                apply(m);
                return true;
            }
        }
        listener.onMessage("Invalid move: a pawn moves one square (or jumps over the opponent).", true);
        return false;
    }

    /** The human clicked to place a wall. Returns true if the wall was placed. */
    public boolean tryWall(Wall wall) {
        if (!isHumanTurn()) {
            return false;
        }
        String reason = wallRejection(wall);
        if (reason != null) {
            listener.onMessage(reason, true);
            return false;
        }
        apply(new WallPlacement(wall, state().currentPlayer()));
        return true;
    }

    // ---------------------------------------------------------------- game controls

    public void start() {
        listener.onStateChanged();
        maybeStartAi();
    }

    /** New game with the same settings. */
    public void reset() {
        cancelAi();
        history.clear();
        history.add(initialState());
        cursor = 0;
        lastStats = SearchStats.NONE;
        cachedFor = null;
        listener.onStateChanged();
        listener.onMessage("New game started.", false);
        maybeStartAi();
    }

    public boolean canUndo() {
        return !disposed && !thinking && undoTarget() >= 0;
    }

    public boolean canRedo() {
        return !disposed && !thinking && redoTarget() >= 0;
    }

    /** Go back to the previous position where a human was to move (a full turn in vs-Computer). */
    public void undo() {
        if (!canUndo()) {
            return;
        }
        cursor = undoTarget();
        cachedFor = null;
        listener.onStateChanged();
        listener.onMessage("Move undone.", false);
    }

    public void redo() {
        if (!canRedo()) {
            return;
        }
        cursor = redoTarget();
        cachedFor = null;
        listener.onStateChanged();
        listener.onMessage("Move redone.", false);
        maybeStartAi();
    }

    /** Stop any running AI computation; the controller is not used afterwards. */
    public void dispose() {
        disposed = true;
        aiToken++;
        thinking = false;
    }

    // ---------------------------------------------------------------- internals

    private String levelName() {
        String n = config.level().name();
        return n.charAt(0) + n.substring(1).toLowerCase();
    }

    private IAI newAi() {
        return config.vsComputer() ? AIFactory.create(config.level()) : null;
    }

    private boolean isHumanToMove(BoardState s) {
        return !config.vsComputer() || s.currentPlayer() == config.humanPlayer();
    }

    private List<PawnMove> humanPawnMoves() {
        BoardState s = state();
        if (cachedFor != s) {
            List<PawnMove> list = new ArrayList<>();
            for (Move m : moveGen.pawnMoves(s)) {
                list.add((PawnMove) m);
            }
            cachedMoves = list;
            cachedFor = s;
        }
        return cachedMoves;
    }

    /** Why {@code wall} cannot be placed now, or {@code null} if it can. */
    private String wallRejection(Wall wall) {
        BoardState s = state();
        if (s.wallsLeft()[s.currentPlayer()] <= 0) {
            return "No walls left - move your pawn instead.";
        }
        if (moveGen.isWallValid(s, wall)) {
            return null;
        }
        // Tell the two failure causes apart: would the wall cut a player off from the goal?
        java.util.Set<Wall> walls = new java.util.HashSet<>(s.walls());
        walls.add(wall);
        BoardState hypothetical = new BoardState(s.pawns(), walls, s.wallsLeft(), s.currentPlayer());
        if (pathFinder.shortestPath(hypothetical, 0) == -1 || pathFinder.shortestPath(hypothetical, 1) == -1) {
            return "Invalid wall: it would completely block a player from the goal.";
        }
        return "Invalid wall: it overlaps or crosses another wall.";
    }

    /** Index of the nearest earlier position where a human is to move, or -1. */
    private int undoTarget() {
        for (int j = cursor - 1; j >= 0; j--) {
            if (isHumanToMove(history.get(j))) {
                return j;
            }
        }
        return -1;
    }

    /** Index of the next later position where a human is to move (or the last one), or -1. */
    private int redoTarget() {
        int last = history.size() - 1;
        for (int j = cursor + 1; j <= last; j++) {
            if (j == last || isHumanToMove(history.get(j))) {
                return j;
            }
        }
        return -1;
    }

    /** Validates {@code move} with the engine and makes it the new current position. */
    private boolean apply(Move move) {
        BoardState next;
        try {
            next = game.applyMove(state(), move);
        } catch (IllegalArgumentException e) {
            listener.onMessage("Invalid move: " + e.getMessage(), true);
            return false;
        }
        // A new move discards the redo branch.
        while (history.size() > cursor + 1) {
            history.remove(history.size() - 1);
        }
        history.add(next);
        cursor++;
        cachedFor = null;
        listener.onStateChanged();
        if (next.isTerminal()) {
            listener.onMessage(winnerText(), false);
        } else {
            maybeStartAi();
        }
        return true;
    }

    private void maybeStartAi() {
        if (disposed || !config.vsComputer() || isGameOver() || isHumanToMove(state())) {
            return;
        }
        final int token = ++aiToken;
        final BoardState snapshot = state();
        final IAI worker = ai;
        thinking = true;
        listener.onAiThinking(true);
        listener.onStateChanged();

        Thread t = new Thread(() -> {
            Move chosen = null;
            SearchStats stats = SearchStats.NONE;
            long begin = System.currentTimeMillis();
            try {
                chosen = worker.chooseMove(snapshot);
                stats = worker.lastStats();
                long wait = MIN_AI_DELAY_MS - (System.currentTimeMillis() - begin);
                if (wait > 0) {
                    Thread.sleep(wait);
                }
            } catch (InterruptedException ignored) {
                // fall through: the move is still valid
            } catch (RuntimeException e) {
                chosen = null; // handled below with a fallback move
            }
            final Move result = chosen;
            final SearchStats resultStats = stats;
            uiThread.accept(() -> onAiResult(token, snapshot, result, resultStats));
        }, "quoridor-ai");
        t.setDaemon(true);
        t.start();
    }

    private void onAiResult(int token, BoardState snapshot, Move move, SearchStats stats) {
        if (disposed || token != aiToken || snapshot != state()) {
            return; // stale result (game was reset / undone meanwhile)
        }
        thinking = false;
        lastStats = stats;
        listener.onAiThinking(false);

        // If the AI failed or returned an illegal move, never leave the game stuck:
        // play the first legal pawn move instead.
        if (move == null || !apply(move)) {
            List<Move> fallback = moveGen.pawnMoves(snapshot);
            if (fallback.isEmpty()) {
                listener.onMessage("The computer has no legal move.", true);
                return;
            }
            apply(fallback.get(0));
            listener.onMessage("The computer failed to choose a move; a fallback move was played.", true);
        }
    }

    /** Invalidate a running AI computation and give the next one a fresh AI instance
     *  (AI objects are not thread-safe, the old thread may still be using the old one). */
    private void cancelAi() {
        aiToken++;
        if (thinking) {
            thinking = false;
            listener.onAiThinking(false);
        }
        ai = newAi();
    }
}
