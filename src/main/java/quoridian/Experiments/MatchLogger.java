package quoridian.Experiments;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import quoridian.ai.SearchStats;

public final class MatchLogger implements AutoCloseable {

    private final BufferedWriter gameWriter;
    private final BufferedWriter moveWriter;

    // Creates the output folder and CSV files, then writes their column headers.
    public MatchLogger(Path outDir) throws IOException {
        Files.createDirectories(outDir);
        this.gameWriter = Files.newBufferedWriter(outDir.resolve("matchups.csv"));
        this.moveWriter = Files.newBufferedWriter(outDir.resolve("moves.csv"));

        gameWriter.write("matchup,game_index,p0_bot,p1_bot,starter,winner,end_reason,turns,p0_total_ms,p1_total_ms,p0_max_ms,p1_max_ms\n");
        moveWriter.write("matchup,game_index,ply,player,bot_name,nodes,depth_reached,elapsed_ms,timed_out\n");
    }

    // Writes the final result and timing information for one complete game.
    public void logGame(
            String matchup,
            int gameIndex,
            String p0Bot,
            String p1Bot,
            int starter,
            int winner,
            String endReason,
            int turns,
            long p0TotalMs,
            long p1TotalMs,
            long p0MaxMs,
            long p1MaxMs
    ) throws IOException {
        gameWriter.write(String.format(
                Locale.ROOT,
                "%s,%d,%s,%s,%d,%d,%s,%d,%d,%d,%d,%d%n",
                sanitize(matchup), gameIndex, sanitize(p0Bot), sanitize(p1Bot),
                starter, winner, sanitize(endReason), turns,
                p0TotalMs, p1TotalMs, p0MaxMs, p1MaxMs
        ));
        gameWriter.flush();
    }

    // Records the search statistics for a single move made by an AI.
    public void logMove(
            String matchup,
            int gameIndex,
            int ply,
            int player,
            String botName,
            SearchStats stats
    ) throws IOException {
        moveWriter.write(String.format(
                Locale.ROOT,
                "%s,%d,%d,%d,%s,%d,%d,%d,%b%n",
                sanitize(matchup), gameIndex, ply, player, sanitize(botName),
                stats.nodes(), stats.depthReached(), stats.elapsedMillis(), stats.timedOut()
        ));
    }

    // Makes sure move records are written to the file before continuing.
    public void flushMoves() throws IOException {
        moveWriter.flush();
    }

    // Replaces CSV-breaking commas and line breaks in text values.
    private static String sanitize(String s) {
        return s == null ? "" : s.replace(',', ';').replace('\n', ' ').replace('\r', ' ');
    }

    // Flushes and closes both CSV writers when logging is finished.
    @Override
    public void close() throws IOException {
        try (BufferedWriter gw = gameWriter; BufferedWriter mw = moveWriter) {
            gw.flush();
            mw.flush();
        }
    }
}