# Quoridor with Classical AI

CSE472s - Artificial Intelligence, Fall 2026. Term project: a two-player
Quoridor game (9x9, 10 walls each) with a classical-AI opponent.

## Build requirements

- JDK 17+ (project targets release 17; runtime on this machine is JDK 27).
- Maven 3.9+ (declared dependencies: JavaFX 21.0.2, JUnit 5).

## Build & run

```bash
mvn compile            # build the engine + AI + GUI
mvn test               # run Dev D's test harness
mvn javafx:run         # launch the JavaFX GUI (main class: quoridian.gui.MainApp)
```

Each developer resolves the same declared dependencies, so no manual jar
setup is needed.

## Project layout

```
src/main/java/quoridian/
  engine/   (Dev A)  Core engine & pathfinding
  ai/       (Dev B)  Minimax + alpha-beta + iterative deepening, evaluation
  gui/      (Dev C)  JavaFX board rendering, input, background-thread AI
  test/     (Dev D)  Headless runner, automated matchups, experiment data
```

Package responsibilities:

- `engine` - immutable `BoardState`, legal-move generation, BFS pathfinding,
  win detection. Pure, GUI-independent. This is the API everyone else depends on.
- `ai` - `IAI` interface + minimax/alpha-beta/iterative-deepening implementation
  and the evaluation function. Consumes the engine API.
- `gui` - JavaFX rendering and input; runs the AI on a background `Task`.
- `test` - headless runner and the 50+ game experiment harness for the report.
