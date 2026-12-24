# Quoridor with Classical AI

CSE472s — Artificial Intelligence, Fall 2026 · Term Project

A complete two-player implementation of the board game **Quoridor**, built around
a classical-search computer opponent. The repository contains the game engine,
three AI difficulty levels, a JavaFX graphical interface, and the experiment
harness used to measure the AI.

## Demo video

[▶ Watch the demo video](https://drive.google.com/file/d/1SRqA4Iuvj_EthY7L0iVmRqN21_-RQhfi/view?usp=sharing)

*(3–5 minutes: game setup and UI overview, Human vs Human play, and Human vs
Computer play at each AI level.)*

---

## Project overview

You build the standard 9×9 Quoridor game and then put the emphasis on the AI, as
required by the project spec:

- **Game engine** — the full ruleset, including the path rule enforced with a
  path-finding algorithm.
- **User interface** — JavaFX rendering of the board, pawns and walls, with
  move validation, illegal-move prevention, turn indicator, walls-left counts,
  and game reset.
- **Computer opponent** — three levels built on minimax, alpha-beta pruning and
  iterative deepening, with a hand-designed evaluation function.
- **Experiments** — automated matchups that produce the win-rate and pruning
  tables required by the spec.

### Game rules (implemented)

| Aspect | Rule |
| --- | --- |
| Board | 9×9 square grid |
| Players | 2; each pawn starts at the centre of its own base line |
| Walls | 10 per player |
| Objective | Move your pawn to any square on the opposite base line first |
| Turn | Either move your pawn **or** place one wall |
| Pawn move | One square orthogonally (never diagonally); cannot pass a wall or the opponent |
| Jump | If adjacent to the opponent and no wall blocks the jump, leap straight onto the square behind; if that square is blocked, jump diagonally around the opponent |
| Walls | Two squares long, lie on the edges between squares; cannot overlap or cross another wall; cannot be moved once placed |
| Path rule | A wall may never completely cut a player off from the goal — a valid path must always exist for both players |

---

## Screenshots

> Add actual screenshots from your machine by dragging the image files into the
> `docs/screenshots/` folder and replacing the paths below.

1. **Main menu** — choose game mode and AI difficulty.
   ![Main menu](docs/screenshots/menu.png)

2. **In-game board** — turn indicator, walls-left counters, valid-move
   highlighting and wall preview.
   ![Board](docs/screenshots/board.png)

3. **Human vs Computer** — the computer thinking at the Hard level.
   ![AI play](docs/screenshots/ai-play.png)

---

## Installation

### Requirements

- **JDK 17+** (the project targets release 17; verified on JDK 27).
- **Maven 3.9+** for the build.

All dependencies (JavaFX 21.0.2, JUnit 5) are declared in `pom.xml`, so no manual
JAR setup is needed — Maven resolves them automatically.

### Clone

```bash
git clone https://github.com/mostafa-al-hassan/Quoridor.git
cd Quoridor
```

---

## Build and run

```bash
mvn compile            # build engine + AI + GUI
mvn javafx:run         # launch the JavaFX GUI  (main class: quoridian.gui.MainApp)
mvn test               # run the full test suite (engine + AI)
```

The GUI opens with a main menu. Choose a mode and start:

- **Human vs Human** — two players share the same screen, alternating turns.
- **Human vs Computer** — pick a difficulty (Easy / Medium / Hard) and which side
  you play. The computer moves on a background thread, so the interface stays
  responsive.

---

## Controls

| Action | How |
| --- | --- |
| Move a pawn | Click a **green** highlighted square |
| Preview a wall | Hover the groove between two squares |
| Place a wall | Click the previewed groove |
| Rotate a wall | Right-click or press **R** (only where grooves cross) |
| Undo / Redo | **Ctrl+Z** / **Ctrl+Y**, or the on-screen buttons |
| New game | **New Game** button |
| Back to menu | **Main Menu** button |

The right panel shows whose turn it is, each player's remaining walls, and — in
Human vs Computer mode — the computer's search statistics (nodes searched, depth
reached) once it finishes a move.

---

## AI levels

The spec requires three levels; each is selectable in Human vs Computer mode.

| Level | Algorithm | Details |
| --- | --- | --- |
| **Easy** | Greedy | Follows the shortest path to the goal (`quoridian.ai.GreedyAI`). |
| **Medium** | Minimax | Fixed search depth of 3 with alpha-beta (`quoridian.ai.MinimaxAI`). |
| **Hard** | Minimax + alpha-beta + iterative deepening | 2-second time limit per move with move ordering (`quoridian.ai.IterativeDeepeningAI`). |

### Evaluation function

`quoridian.ai.DefaultEvaluator` scores a position as a weighted sum of three
features (from the side to move's perspective):

```
score = W_path * (oppShortestPath - myShortestPath)
      + W_walls * (myWallsLeft   - oppWallsLeft)
      + W_mob   * (myOpenNeighbours - oppOpenNeighbours)
```

- **Path difference** (`W_path = 10`) — the core Quoridor idea: whoever needs
  fewer steps is ahead. Walls shift both distances, so this single feature scores
  pawn moves and wall placements on the same scale.
- **Walls left** (`W_walls = 3`) — a wall in hand is a future option; the small
  weight stops the AI from wasting or hoarding walls pointlessly.
- **Mobility** (`W_mob = 0`) — more open neighbour squares means fewer chances to
  trap the opponent. Tuned out to a weight of 0 (see below).

A position one step from the goal is scored `±IMMINENT`, since the side to move
wins on the next turn. The function is exactly antisymmetric, so `evaluate(s, 0)
== -evaluate(s, 1)`.

**Weight tuning:** self-play (depth-3 alpha-beta, sides alternating, 24 games per
pair) showed `(10, 3, 0)` beating `(10, 1.5, 0.5)` 15–9, which is why mobility was
kept in the code but weighted at 0 — it did not improve play. Changing a weight
changes the AI's decisions; the `WeightDemo` test demonstrates this.

---

## Project layout

```
src/main/java/quoridian/
  engine/   (game logic)   Immutable BoardState, legal-move generation,
                           BFS pathfinding, win detection, game orchestration
  ai/       (computer)     IAI interface, minimax / alpha-beta / iterative
                           deepening, evaluation function, experiment harness
  gui/      (interface)    JavaFX menu + board rendering, input, background-thread AI
  Experiments/               Automated matchups and match logging
src/test/java/quoridian/
  test/          Engine rule and move-application tests
  ai/            AI behaviour, minimax correctness, pruning benchmark, weight demo
```

Package responsibilities:

- **`engine`** — immutable `BoardState`, legal-move generation, BFS pathfinding,
  win detection and `Game.applyMove`. Pure and GUI-independent; it is the API
  everyone else depends on.
- **`ai`** — the `IAI` interface plus the minimax/alpha-beta/iterative-deepening
  search and the evaluation function. Consumes only the engine API.
- **`gui`** — JavaFX rendering and input; runs the AI on a background `Task` and
  validates human input through the engine.
- **`Experiments`** — match runner that records results for the report.

---

## Testing

```bash
mvn test
```

Covers the rules engine (path rule, jumps, wall validity, win detection, move
application), the game orchestration, and the AI (search correctness, AI
behaviour, pruning savings, weight sensitivity).

---

## Team members

| Role | Responsibility | Name / ID |
| --- | --- | --- |
| Dev A | Game engine & pathfinding | <your name> — <ID> |
| Dev B | AI (minimax, alpha-beta, iterative deepening, evaluation) | <your name> — <ID> |
| Dev C | GUI (JavaFX) | <your name> — <ID> |
| Dev D | Testing & experiments | <your name> — <ID> |

*(Replace the placeholders with the team's names and student IDs. The names must
appear on the top page of the submitted report.)*

---

## References

- Official Quoridor rules and the BoardGameGeek page for Quoridor.
- Quoridor rules as implemented follow the standard ruleset described in the
  project specification (CSE472s Fall 2026).
