# Crossing — Artificial Intelligence Term Project

**CSE472s: Artificial Intelligence | Fall 2026**

Crossing is a JavaFX implementation of the two-player board game Quoridor with a classical search-based computer opponent. Players race to the opposite edge of the board, using walls to delay their opponent while preserving a valid route for every player.

- **Repository:** [Artificial-Intelligence-Project](https://github.com/AdhamZahran158/Artificial-Intelligence-Project)
- **Demo video (3–5 minutes):** *Add the public or evaluator-accessible video URL before submission.*
- **Project report:** A 6–10 page PDF covering design, implementation, artificial intelligence, experimental evidence and references.

The project sources are being integrated by the five team members. The features, screenshots and experimental results below describe the integrated reference implementation; re-run the tests and experiments after changes to the implementation.

## Contents

- [Team members and responsibilities](#team-members-and-responsibilities)
- [Features](#features)
- [Game rules](#game-rules)
- [Getting started](#getting-started)
- [How to play](#how-to-play)
- [Architecture](#architecture)
- [Artificial intelligence](#artificial-intelligence)
- [Experimental evaluation](#experimental-evaluation)
- [Testing](#testing)
- [Contribution workflow](#contribution-workflow)
- [Submission checklist](#submission-checklist)

## Team members and responsibilities

The following table records the agreed areas of responsibility during integration, review, testing and further development; it is not a claim of independent authorship of pre-existing code.

| Team member | Role | Assigned files |
| --- | --- | --- |
| **Adham** | Game engine: board state, legal moves, wall constraints, path validation and the winning condition | `Position.java`, `Move.java` |
| **Maged** | AI: heuristic evaluation, greedy movement, minimax, alpha-beta pruning, iterative deepening and search optimizations | `ComputerPlayer.java` |
| **Marwan** | Application UI: main JavaFX interface, modes, configuration, user actions and visual styling | `App.java`, `game.css` |
| **Mohamed** | Board visualization and match management: rendering, coordinate mapping, save/load and undo/redo | `BoardView.java`, `Match.java` |
| **Youssef** | Validation and experimental analysis: reproducible AI comparisons, strength measurements and regression tests | `Experiments.java`, `RulesTest.java` |

Each member should understand the shared game model and AI, review their assigned files, contribute substantive changes and tests, and be able to explain the complete system.

## Features

### Core game

- Standard 9 × 9 board with 10 walls per player.
- Human vs Human (local) and Human vs Computer.
- Complete pawn movement, jumping and conditional diagonal movement.
- Horizontal and vertical wall placement with overlap, crossing and path-preservation checks.
- Three selectable difficulty levels: Easy, Medium and Hard.
- Highlighted valid pawn destinations, wall preview, turn indicator and remaining-wall counter.
- Win detection, invalid-action feedback and match reset.

### Additional features

- Save and load a match using a `.crossing` file.
- Undo and redo moves, including the match timeline.
- Local four-player mode.
- Custom odd-sized boards (5, 7, 9, 11 or 13) and configurable wall counts (0–20 per player).
- Transposition-table caching and move ordering in the Hard AI.

## Screenshots

![Crossing setup dialog](docs/setup.png)

![Crossing main game interface](docs/gameplay.png)

![Crossing match in progress](docs/match.png)

## Game rules

1. Each player starts at the center of their starting edge. The objective is to reach any square on the opposite edge.
2. On every turn, a player moves their pawn or places one wall.
3. A pawn normally moves one square orthogonally; walls and occupied cells cannot be crossed.
4. When pawns are adjacent, a pawn may jump over its opponent if the landing square is accessible. If a wall or board edge blocks a straight jump, a legal diagonal move around that pawn may be available.
5. Each wall occupies two adjacent board edges and stays in place for the duration of the match. Walls cannot overlap or cross.
6. A wall is legal only if every player still has a route to their goal. Breadth-first search (BFS) checks this condition.
7. The first player to reach their finish edge wins.

## Getting started

### Requirements

- Java Development Kit (JDK) 11 or later; the Maven project targets Java 11.
- Apache Maven 3.6+ (or the Maven bundled with Apache NetBeans).
- A desktop environment supporting JavaFX.
- Internet access for the first Maven dependency resolution.

### Clone and run

Once the implementation files and resources are integrated:

```bash
git clone https://github.com/AdhamZahran158/Artificial-Intelligence-Project.git
cd Artificial-Intelligence-Project
mvn clean javafx:run
```

The Maven project declares JavaFX 13 and uses the JavaFX Maven plugin to resolve platform-specific dependencies.

### Run from NetBeans

1. Open NetBeans and choose **File → Open Project**.
2. Select the cloned repository folder containing `pom.xml`.
3. Wait for Maven dependencies to resolve.
4. Right-click the project and choose **Run**.

### Build without launching

```bash
mvn clean package
```

The Maven output is generated under `target/`. A normal Maven JAR requires the appropriate JavaFX runtime; launching through the Maven plugin is recommended.

## How to play

Click **New match**, select a game mode, and configure the board size and wall count. In Human vs Computer mode, choose Easy, Medium or Hard.

| Action | Control |
| --- | --- |
| Move pawn | Select Pawn and click a highlighted destination |
| Place horizontal wall | Choose Horizontal wall or press **H** |
| Place vertical wall | Choose Vertical wall or press **V** |
| Return to pawn movement | **Esc** |
| Undo | Undo button or **Ctrl+Z** |
| Redo | Redo button or **Ctrl+Y** |
| Save / Load | Save or Load button; uses `.crossing` files |
| Restart | Restart button |

Hover over a wall anchor to preview the placement. A red preview indicates an invalid wall. The interface displays the current player and wall inventory, and the colored finish edges indicate the winning destinations. In local four-player mode, each player has a different finish edge.

AI search runs on a background worker to keep the interface responsive. Four-player play is local only.

## Architecture

The project separates game rules, AI search, match state and JavaFX presentation so the model can be tested and benchmarked without the graphical interface.

```mermaid
flowchart TD
    App["App — JavaFX application"] --> Board["BoardView — rendering and input"]
    App --> Match["Match — session and timeline"]
    App --> AI["ComputerPlayer — search"]
    Board --> Position["Position — state and rules"]
    Match --> Position
    AI --> Position
    Position --> Move["Move — pawn or wall action"]
    Experiments --> AI
    Experiments --> Position
    RulesTest --> Position
    RulesTest --> Match
    RulesTest --> AI
```

### Main classes

| Component | Responsibilities |
| --- | --- |
| `Position` | Immutable board state, pawn destinations and jumps, legal walls, BFS distances and path validation, winner detection |
| `Move` | Represents a pawn destination or horizontal/vertical wall anchor |
| `Match` | Configuration, validated move application, undo/redo history, file persistence and replay |
| `ComputerPlayer` | Greedy baseline, minimax/negamax, alpha-beta pruning, evaluation, iterative deepening and transposition table |
| `BoardView` | Scalable canvas, board geometry, move highlights, pawn/wall drawing, pointer-to-board mapping |
| `App` | Application entry point, JavaFX scene, match controls, user feedback and asynchronous AI turns |
| `Experiments` | Seeded headless matches, win-rate summaries, fixed-position search comparisons and weight sensitivity |
| `SystemInfo` | Utility for Java and JavaFX runtime versions |
| `RulesTest` | Dependency-free regression runner for game rules, persistence and AI |

### Repository structure

```text
Artificial-Intelligence-Project/
├── pom.xml
├── nbactions.xml
├── .gitignore
├── README.md
├── docs/
│   ├── setup.png
│   ├── gameplay.png
│   └── match.png
└── src/
    ├── main/
    │   ├── java/
    │   │   ├── module-info.java
    │   │   └── com/mycompany/ai_project/
    │   │       ├── App.java
    │   │       ├── BoardView.java
    │   │       ├── ComputerPlayer.java
    │   │       ├── Experiments.java
    │   │       ├── Match.java
    │   │       ├── Move.java
    │   │       ├── Position.java
    │   │       └── SystemInfo.java
    │   └── resources/com/mycompany/ai_project/
    │       └── game.css
    └── test/java/com/mycompany/ai_project/
        └── RulesTest.java
```

Experiment CSV files can be stored in `experiments/` and the report in `docs/` when the team adds those deliverables. Generated binaries and build outputs should not be committed accidentally.

## Artificial intelligence

### 1. Easy — Greedy shortest path

For each legal pawn move, BFS estimates the distance to the goal. The AI picks a move with the shortest remaining distance, breaking ties randomly. This provides a fast and understandable baseline. A separate Random level is available to the experiment runner and selects uniformly from legal moves.

### 2. Medium — Minimax

Medium applies depth-limited minimax (three plies), evaluating leaf positions with the heuristic below. It models an adversarial opponent and chooses a move with the best backed-up value. It does not use alpha-beta pruning or a transposition table.

### 3. Hard — Alpha-beta and iterative deepening

Hard uses negamax, an equivalent formulation of minimax, enhanced by:

- **Alpha-beta pruning:** avoids subtrees that cannot change the decision.
- **Iterative deepening:** searches progressively deeper, retaining the last completely evaluated result.
- **Move ordering:** prioritizes promising candidates.
- **Transposition table:** caches search information for repeated states.
- **Time budget:** the internal search deadline is 1,850 ms, leaving headroom under the 2,000 ms course requirement.
- **Fallback:** a legal greedy move is available even if no search iteration finishes.

The search includes all legal pawn moves but selects up to four prioritized wall candidates near the pawns per node. This keeps the branching factor manageable; it is selective minimax, not an exhaustive game-tree search. The hard deadline is a design target; timing may vary with hardware and system load.

### Evaluation function

For an active two-player position from the perspective of player P:

```
E(P) = 32 × (opponent BFS distance − own BFS distance)
     +  5 × (own walls − opponent walls)
     +  2 × (own legal pawn moves − opponent legal pawn moves)
```

| Feature | Weight | Rationale |
| --- | ---: | --- |
| Shortest-path distance difference | 32 | Prioritizes reaching the goal and delaying the opponent |
| Remaining-wall difference | 5 | Values wall resources without overpowering progress |
| Pawn mobility difference | 2 | Rewards flexibility and discourages restricted movement |

Winning and losing states receive scores of +100,000 and −100,000 respectively.

The experimentally recorded weight example in the reference implementation shows that increasing the wall weight from 5 to 40 changes the AI's chosen move from `PAWN 0 5` to `PAWN 1 4` in sample position 2 at ply 5. This illustrates how the trade-off between progress and wall conservation can change decisions.

## Experimental evaluation

### Method

- A repeatable random seed is used for headless simulations.
- Each listed pairing consists of 50 games, with player sides alternating.
- Matches are limited to 200 plies; unfinished games count as draws.
- Hard receives the same 1,850 ms internal budget used by the application.
- Easy is the Greedy baseline, so Easy vs Hard also measures Hard vs Greedy.
- Search comparisons use 20 unique positions at fixed depth 4.

### Reference implementation results

| Pairing | First wins | Second wins | Draws | First win % | Second win % |
| --- | ---: | ---: | ---: | ---: | ---: |
| Easy vs Medium | 0 | 50 | 0 | 0% | 100% |
| Easy vs Hard | 24 | 26 | 0 | 48% | 52% |
| Medium vs Hard | 9 | 39 | 2 | 18% | 78% |
| Random vs Hard | 0 | 50 | 0 | 0% | 100% |

| Course strength target | Measured Hard win rate | Outcome |
| --- | ---: | --- |
| At least 90% vs Random | 100% | Met |
| At least 70% vs Greedy | 52% | Not met |

Hard defeated Random reliably and Medium in most games, but the Greedy result fell short of the target. Restricted wall selection and heuristic weighting are candidates for further investigation; the data do not by themselves establish the cause.

### Pruning and iterative deepening

| Fixed-depth method | Mean nodes searched (20 positions) |
| --- | ---: |
| Plain minimax | 2,189.85 |
| Alpha-beta | 218.80 |
| Alpha-beta + transposition table | 213.20 |

The measured node reduction for alpha-beta is approximately 90% compared with plain minimax. Hard reached a mean depth of 8 on the 20 measured positions. The maximum observed Hard move durations in the three Hard match batches were 1,851 ms, 1,852 ms and 1,873 ms, below the two-second limit in these measurements. These results do not guarantee the same timings on every machine.

### Reproduce experiments

```bash
mvn compile
java -Xmx512m -cp target/classes com.mycompany.ai_project.Experiments 50 1850 experiments/full
```

Run an individual pairing or the pruning comparison:

```bash
java -Xmx512m -cp target/classes com.mycompany.ai_project.Experiments 50 1850 experiments/easy-medium pair0
java -Xmx512m -cp target/classes com.mycompany.ai_project.Experiments 50 1850 experiments/easy-hard pair1
java -Xmx512m -cp target/classes com.mycompany.ai_project.Experiments 50 1850 experiments/medium-hard pair2
java -Xmx512m -cp target/classes com.mycompany.ai_project.Experiments 50 1850 experiments/random-hard pair3
java -Xmx512m -cp target/classes com.mycompany.ai_project.Experiments 50 1850 experiments/search pruning
```

The runner generates raw game logs, win-rate summaries, search-comparison data and a weight-change example. Full-budget experiments may take considerable time. Reduced-budget experiments are exploratory and should not replace the required full protocol.

## Testing

The regression test is an executable Java main class, not a JUnit suite. From the repository root, after integrating the test source:

```bash
mvn test-compile
```

On Windows:

```powershell
java -cp "target/classes;target/test-classes" com.mycompany.ai_project.RulesTest
```

On macOS/Linux:

```bash
java -cp "target/classes:target/test-classes" com.mycompany.ai_project.RulesTest
```

The tests cover ordinary movement, jumps, diagonal jumps, wall overlap and crossing, maintaining a valid path, four-player behavior, save/replay, undo/redo, winner lockout and AI legality/timing. Manual GUI checks should include match setup, all three AI levels, valid/invalid wall placement, reset and persistence.

## Contribution workflow

1. Clone the repository and branch from the latest main branch.
2. Place your assigned source and resource files at their exact Maven paths.
3. Review the supplied code, implement meaningful improvements and tests, and update documentation where behavior changes.
4. Build and run the appropriate checks. When a dependency has not yet been integrated, coordinate with its owner.
5. Commit with a descriptive message and open a pull request for team review.
6. Re-run the regression suite and relevant experiments after integration.

Suggested dependency-aware integration order: **Adham → Maged → Mohamed → Marwan → Youssef**. Team members may develop in parallel, but the complete game cannot run until the dependent classes and CSS are all present.

Do not add each member's ZIP folder as a package. Main Java files belong in `src/main/java/com/mycompany/ai_project/`; `game.css` belongs in `src/main/resources/com/mycompany/ai_project/`; the test belongs in `src/test/java/com/mycompany/ai_project/`.

## Submission checklist

- [ ] All source files, assets and this README integrated into the GitHub repository.
- [ ] All members have made meaningful, reviewable contributions.
- [ ] Game and regression tests run after integration.
- [ ] Experiment logs and report reviewed; measured results honestly reported.
- [ ] Team names and student IDs on the project's 6–10 page PDF report.
- [ ] Public or evaluator-accessible 3–5 minute demo video recorded and linked here and in the report.
- [ ] Repository link included in the report.
- [ ] One team member submits one report PDF on the course LMS.

**Deadline:** Thursday, 24 December 2026, 11:59 PM (Cairo time).

## References and originality

- CSE472s Fall 2026 — *Quoridor with Classical AI*, course project specification.
- Russell, S. J. and Norvig, P. — *Artificial Intelligence: A Modern Approach*, 4th edition (classical search, adversarial search and evaluation).
- [OpenJFX](https://openjfx.io/) — JavaFX framework.

The reference implementation and initial documentation were prepared with ChatGPT assistance. Team members must understand, review, validate and accurately disclose this assistance according to the course's originality requirements. The responsibility table identifies assigned work areas; it must not be used to misrepresent authorship of unchanged supplied material.

