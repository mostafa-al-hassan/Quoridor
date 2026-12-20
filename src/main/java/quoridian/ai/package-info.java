/**
 * (Dev B) AI search and evaluation.
 *
 * <ul>
 *   <li>{@link quoridian.ai.IAI} - the single interface the GUI / test harness call.</li>
 *   <li>{@link quoridian.ai.RandomAI}, {@link quoridian.ai.GreedyAI} - Easy level.</li>
 *   <li>{@link quoridian.ai.MinimaxAI} - Medium level (fixed-depth minimax).</li>
 *   <li>{@link quoridian.ai.IterativeDeepeningAI} - Hard level (alpha-beta + iterative
 *       deepening + 2 s limit).</li>
 *   <li>{@link quoridian.ai.DefaultEvaluator} / {@link quoridian.ai.EvalWeights} - evaluation.</li>
 *   <li>{@link quoridian.ai.AIFactory} - build an AI from an {@link quoridian.ai.AILevel}.</li>
 * </ul>
 *
 * <p>Consumes only the engine API (BoardState, Move, LegalMoveGen, WallGrid); never
 * modifies it.</p>
 */
package quoridian.ai;
