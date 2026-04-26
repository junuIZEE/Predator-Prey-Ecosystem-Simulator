# Predator-Prey Ecosystem Simulator

A 2D agent-based simulation of wolves, rabbits, and grass on a fixed grid.
Built in Java with JavaFX for the CS-212 (Object Oriented Programming) semester
project at NUST SEECS.

The goal is to demonstrate that complex, realistic global behaviour — in this
case the cyclical population swings described by the Lotka-Volterra equations —
can emerge from very simple local rules applied to many independent agents.
Rabbits move randomly, eat grass, and reproduce when well-fed. Wolves scan a
small neighbourhood for the nearest rabbit, step toward it, and reproduce when
they have eaten enough. Nothing about the population cycles is hard-coded; they
fall out of the agent rules.

## Features

- 2D toroidal grid (configurable dimensions; defaults to 80×80)
- Three entity types: rabbits, wolves, and regrowing grass
- Heritable, mutatable traits — `visionRange`, `reproductionThreshold`,
  `maxAge` — passed from parent to offspring with a small random perturbation,
  enabling emergent natural-selection-like behaviour
- Real-time JavaFX rendering with a colour-coded grid (green = grass,
  tan = bare, yellow = rabbit, red = wolf) drawn on a `Canvas`
- Live JavaFX `LineChart` of rabbit and wolf populations with a rolling window
- Start / Pause / Step / Reset controls and live-tunable sliders for speed,
  grass regrowth, mutation rate, default trait values, and initial populations
- CSV export of the full per-tick history (counts, grass coverage, average
  trait values) for analysis in Excel / Python / R / GNUplot

## Requirements

- **JDK 21 or newer** (developed and tested on OpenJDK 25)
- **Apache Maven 3.8+** to build and run

On Fedora:

```
sudo dnf install maven
```

JavaFX itself is fetched as a transitive Maven dependency — no separate SDK
installation is required.

## Build and run

From the project root:

```bash
mvn javafx:run
```

This compiles the project and launches the GUI in one step.

To build a runnable jar:

```bash
mvn clean package
```

The jar is written to `target/predator-prey-simulator-1.0.0.jar`.

## Headless smoke test

For quick parameter tuning without launching the UI, the project ships a
small headless harness that prints population counts every ~50 ticks:

```bash
mvn -q -DskipTests compile
java -cp target/classes com.predprey.SimulationSmokeTest 2000 42
```

Arguments: `<totalTicks> <seed>` (both optional).

## Project layout

```
src/main/java/com/predprey/
├── App.java                       JavaFX entry point
├── model/
│   ├── Animal.java                abstract base class
│   ├── Rabbit.java                prey behaviour
│   ├── Wolf.java                  predator behaviour with vision-based hunting
│   ├── Species.java               enum of {RABBIT, WOLF}
│   ├── Cell.java                  one tile (grass + occupant)
│   ├── Grid.java                  2D Cell array, toroidal coord wrapping
│   ├── World.java                 facade animals interact through
│   └── Traits.java                heritable, mutatable trait bundle
├── sim/
│   ├── Simulation.java            tick loop and snapshot history
│   ├── SimulationParameters.java  every tunable knob
│   ├── PopulationSnapshot.java    immutable per-tick stats record
│   └── CsvExporter.java           writes history to a CSV file
└── ui/
    ├── MainView.java              top-level scene assembly
    ├── GridRenderer.java          Canvas-based grid renderer
    ├── PopulationChart.java       JavaFX LineChart wrapper
    ├── ControlPanel.java          buttons + parameter sliders
    └── SimulationLoop.java        AnimationTimer that paces the simulation
```

## Architecture

The codebase deliberately separates the simulation domain from the UI:

- `model/` and `sim/` know nothing about JavaFX. They can be unit-tested or
  driven by a headless harness (see `SimulationSmokeTest`).
- `ui/` is the only package that imports JavaFX. It pulls state out of the
  simulation each tick and renders it.
- `World` is a facade: animals do not poke at the `Grid` or each other
  directly; they call high-level methods like `findEmptyAdjacent`,
  `findNearestPrey`, and `moveTo`. This keeps the agent rules legible and
  contained.
- Births are *deferred*: when an animal reproduces during a tick the newborn
  is buffered into `pendingBirths` and only added to the master animal list at
  the end of the tick. This guarantees a newborn never gets to act on the
  same tick it was born.

### OOP concepts demonstrated

| Concept       | Where to look                                                      |
|---------------|--------------------------------------------------------------------|
| Inheritance   | `Animal` → `Rabbit`, `Wolf`                                        |
| Polymorphism  | `Animal.act(World)` is dispatched to the subclass implementation   |
| Abstraction   | `Animal` exposes lifecycle hooks; `World` hides the Grid           |
| Encapsulation | All state in `Animal`, `Cell`, `Grid` is `private` with accessors  |
| Composition   | `Animal` *has-a* `Traits`; `Cell` *has-a* `Animal` occupant        |
| Immutability  | `Traits` is final and `mutated()` returns a fresh copy             |

## Tunable parameters

All parameters live in `SimulationParameters`. The defaults below are tuned to
reliably produce stable Lotka-Volterra cycles across a wide range of seeds on
an 80×80 grid (verified across seeds 1, 7, 42, 100, 999, 12345 for ≥2000 ticks).

| Parameter                        | Default | Notes                                  |
|----------------------------------|---------|----------------------------------------|
| Grid                             | 80×80   | toroidal wrap                          |
| Initial rabbits                  | 200     |                                        |
| Initial wolves                   | 40      |                                        |
| Initial grass coverage           | 0.5     | fraction of cells grassed at start     |
| Grass regrowth rate              | 0.05    | per-cell probability per tick          |
| Rabbit initial energy            | 10.0    | starting reserve at spawn              |
| Rabbit step energy cost          | 0.6     |                                        |
| Rabbit energy from grass         | 5.0     |                                        |
| Rabbit reproduction threshold    | 12.0    | inheritable                            |
| Rabbit max age                   | 50      | inheritable                            |
| Wolf initial energy              | 20.0    | starting reserve at spawn              |
| Wolf step energy cost            | 2.5     |                                        |
| Wolf energy from rabbit          | 7.0     |                                        |
| Wolf reproduction threshold      | 45.0    | inheritable                            |
| Wolf vision range                | 2       | cells (Chebyshev), inheritable         |
| Wolf max age                     | 60      | inheritable                            |
| Mutation rate                    | 0.05    | ±5% jitter on each inherited trait     |
| Ticks per second                 | 15      | UI pacing only                         |

## Notes for graders

- The simulation logic is fully deterministic given a seed; resetting reseeds
  with `System.currentTimeMillis()` so each run is fresh.
- `mvn javadoc:javadoc` generates HTML API documentation in
  `target/site/apidocs/`.
- The CSV export columns are documented in
  `com.predprey.sim.CsvExporter#HEADER`.

## License

Academic submission, NUST SEECS, CS-212 BESE-16B, Spring 2026.
