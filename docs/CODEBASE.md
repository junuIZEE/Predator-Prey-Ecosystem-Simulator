# Predator-Prey Ecosystem Simulator — Codebase Walkthrough

This document is a top-to-bottom explanation of every part of the codebase: what each
class does, how the pieces fit together, what happens during a single simulation
tick, why the design is the way it is, and what trade-offs were considered along the
way. It is intended as a companion to the source — read it once and then dip back
into it whenever a class or a flow is unclear.

---

## Table of contents

1. [What this project is](#1-what-this-project-is)
2. [The big picture](#2-the-big-picture)
3. [Project layout and build](#3-project-layout-and-build)
4. [The domain model — `com.predprey.model`](#4-the-domain-model)
5. [The simulation engine — `com.predprey.sim`](#5-the-simulation-engine)
6. [The user interface — `com.predprey.ui`](#6-the-user-interface)
7. [The headless smoke test — `com.predprey.SimulationSmokeTest`](#7-the-headless-smoke-test)
8. [Lifecycle walkthroughs](#8-lifecycle-walkthroughs)
9. [Cross-cutting concerns](#9-cross-cutting-concerns)
10. [OOP concepts demonstrated](#10-oop-concepts-demonstrated)
11. [Notable design decisions and trade-offs](#11-notable-design-decisions)
12. [Known limitations and future work](#12-known-limitations)
13. [Glossary](#13-glossary)

---

## 1. What this project is

The Predator-Prey Ecosystem Simulator is a 2-D agent-based simulation written in
Java with a JavaFX user interface. It models three things on a fixed-size square
grid:

- **Grass**, a passive resource that occupies a cell or doesn't, and that has a
  small per-tick probability of regrowing on bare cells.
- **Rabbits**, prey agents that move randomly, eat grass for energy, reproduce
  when their energy reserves are high enough, and die of starvation or old age.
- **Wolves**, predator agents that hunt nearby rabbits using a vision range,
  reproduce when well-fed, and die of starvation or old age.

The interesting claim of the project is that **Lotka-Volterra-style oscillating
population cycles emerge from these simple local rules without ever being
programmed in directly**. The famous predator-prey differential equations
describe the *global* dynamics of populations; here we describe the *local*
behaviour of individual agents and observe the global cycles fall out for free.
This is a small concrete instance of a much bigger idea — *emergence in complex
systems* — and it's the reason the project is interesting beyond its OOP-course
context.

A second emergent property is **trait evolution**. Each animal carries a small
bundle of heritable, mutable traits (rabbit reproduction threshold and max age;
wolf vision range, reproduction threshold, and max age). Offspring inherit their
parent's trait values jittered by a small random factor. Animals whose traits
happen to fit the current environment leave more descendants, so the population
mean of every trait drifts over thousands of ticks — a small but visible
demonstration of natural selection.

The total Java source code is around 2,500 lines, organised into three
deliberately separated layers: the simulation domain model, a thin engine that
drives a tick loop on top of it, and a JavaFX user interface that visualises and
controls everything. None of the model or engine packages import any JavaFX
class, so the entire simulation is fully runnable from a `main()` method without
any UI — the headless smoke test exploits exactly this.

---

## 2. The big picture

```
                       ┌───────────────────────────────────┐
                       │           JavaFX UI               │
                       │  (com.predprey.ui, com.predprey)  │
                       │                                   │
                       │  • App, MainView                  │
                       │  • GridRenderer (Canvas)          │
                       │  • PopulationChart, TraitChart    │
                       │  • ControlPanel + sliders/cards   │
                       │  • SimulationLoop (AnimationTimer)│
                       └─────────────┬─────────────────────┘
                                     │ pulls state from
                                     ▼
                       ┌───────────────────────────────────┐
                       │       Simulation engine           │
                       │      (com.predprey.sim)           │
                       │                                   │
                       │  • Simulation (tick loop)         │
                       │  • SimulationParameters (knobs)   │
                       │  • PopulationSnapshot (records)   │
                       │  • CsvExporter (output)           │
                       └─────────────┬─────────────────────┘
                                     │ owns and drives
                                     ▼
                       ┌───────────────────────────────────┐
                       │         Domain model              │
                       │      (com.predprey.model)         │
                       │                                   │
                       │  • Animal (abstract) ──► Rabbit   │
                       │                       └► Wolf     │
                       │  • Cell, Grid (toroidal)          │
                       │  • World (facade)                 │
                       │  • Traits, Species                │
                       └───────────────────────────────────┘
```

Three layers, each with a single responsibility, and the dependency arrow only
points downward. The model package knows about no other package; it could be
extracted into a standalone library and used in any environment. The simulation
package depends only on the model. The UI package depends on both, but model and
sim depend on nothing in `ui` — a `Simulation` instance can be built and stepped
in a JUnit test or a CLI tool with no window opened.

This separation isn't decorative. It makes the simulation deterministic and
testable (the smoke test exists precisely because of it), and it means the
visualisation is interchangeable — a future contributor could replace JavaFX
with a web front-end or a terminal-art renderer without touching a single line
of `model/` or `sim/`.

The whole thing runs **single-threaded on the JavaFX Application Thread**. There
are no background threads, no `Platform.runLater`, no thread pools, and no
locks. The `AnimationTimer` fires on the JFX thread, the simulation steps run
inline, and the renderer paints the result. This makes everything easy to reason
about — there is no scenario in which you can observe a half-updated world.

---

## 3. Project layout and build

```
Predator-Prey-Ecosystem-Simulator/
├── pom.xml                                  Maven build descriptor
├── README.md                                user-facing setup + run guide
├── docs/
│   └── CODEBASE.md                          (this document)
├── src/
│   └── main/
│       ├── java/
│       │   └── com/predprey/
│       │       ├── App.java                 JavaFX entry point
│       │       ├── SimulationSmokeTest.java headless main() for parameter tuning
│       │       ├── model/
│       │       │   ├── Animal.java          abstract base for living agents
│       │       │   ├── Cell.java            single tile (grass + occupant)
│       │       │   ├── Grid.java            2D Cell[][] with toroidal wrap
│       │       │   ├── Rabbit.java          prey: random walk, eat grass, breed
│       │       │   ├── Species.java         enum {RABBIT, WOLF}
│       │       │   ├── Traits.java          heritable, mutable trait bundle
│       │       │   ├── Wolf.java            predator: vision-based hunting
│       │       │   └── World.java           facade exposed to animals
│       │       ├── sim/
│       │       │   ├── CsvExporter.java     dumps history to CSV
│       │       │   ├── PopulationSnapshot.java per-tick stats record
│       │       │   ├── Simulation.java      tick loop and history
│       │       │   └── SimulationParameters.java tunable knobs
│       │       └── ui/
│       │           ├── ControlPanel.java    sidebar (buttons + sliders + cards)
│       │           ├── EditableSlider.java  custom slider with inline edit
│       │           ├── GridRenderer.java    Canvas painter (rect + pixel paths)
│       │           ├── MainView.java        scene assembly
│       │           ├── PopulationChart.java live LineChart of populations
│       │           ├── SimulationLoop.java  AnimationTimer that paces ticks
│       │           ├── StatCard.java        title-over-value readout card
│       │           └── TraitEvolutionChart.java live LineChart of avg traits
│       └── resources/
│           └── com/predprey/ui/
│               └── dark.css                 dark theme with rounded corners
└── target/                                  Maven build output (gitignored)
```

### Build details

The project uses **Maven 3.9+** and targets **JDK 21** (compiled with
`--release 21`, run on JDK 21 or newer including JDK 25). JavaFX is a Maven
dependency rather than a system install — the `org.openjfx:javafx-controls` and
`javafx-graphics` artifacts at version 23.0.1 are pulled in transitively, with
the per-OS native classifiers selected automatically. This means the same `git
clone` builds on Linux, macOS (Intel and Apple Silicon), and Windows with no
edit to the POM.

Three Maven plugins are interesting:

- **`maven-compiler-plugin`** — boring, just compiles to JDK 21 bytecode.
- **`org.openjfx:javafx-maven-plugin`** — provides `mvn javafx:run`, which
  launches the app with the right `--module-path` and `--add-modules` flags
  derived from the dependency tree. The plugin is configured with
  `<options>-Xmx2g</options>` so very large grids (up to 5000×5000 ≈ 25 million
  `Cell` objects, ~800 MB of object headers) don't OOM with the default heap.
- **`maven-javadoc-plugin`** — generates the HTML API documentation.

The `dark.css` file lives under `src/main/resources/com/predprey/ui/`, which
means after compilation it is copied to the same package path inside the jar
and `App.start()` can load it via `getClass().getResource("/com/predprey/ui/dark.css")`.

---

## 4. The domain model

The `com.predprey.model` package defines what *exists* in the simulated world:
animals, cells, the grid, and the trait bundles animals carry. It is the
foundation everything else builds on, and it has no dependencies outside the
JDK.

### 4.1 `Species` — enumerated species

```java
public enum Species { RABBIT, WOLF }
```

A two-value enum for runtime species checks. We use an enum instead of `instanceof`
because (a) it's faster, (b) it lets the renderer and the chart switch on
species without importing the concrete subclasses, and (c) it documents the
fact that we explicitly limit the model to two species in scope. Adding a third
species (the project's stretch goal) would require adding an enum constant
*and* a concrete `Animal` subclass; the enum makes the touch points easy to
audit.

### 4.2 `Traits` — heritable, mutable trait bundle

Each animal carries a `Traits` object. The class is final and effectively
immutable: every field is `final` and there are no setters; the only way to get
a different `Traits` value is via `mutated(...)`, which returns a fresh
instance.

The three traits are:

- `visionRange` — Chebyshev distance (in cells) within which a wolf can see
  prey. Rabbits don't use this (they get a default of 0).
- `reproductionThreshold` — energy level at or above which the animal will
  attempt to reproduce on its next tick.
- `maxAge` — age (in simulation ticks) at which the animal dies of old age.

The mutation method:

```java
public Traits mutated(Random random, double mutationRate) {
    return new Traits(
        jitter(visionRange, random, mutationRate),
        jitter(reproductionThreshold, random, mutationRate),
        jitter(maxAge, random, mutationRate)
    );
}

private static double jitter(double value, Random random, double rate) {
    double factor = 1.0 + (random.nextDouble() * 2.0 - 1.0) * rate;
    return value * factor;
}
```

Each trait is independently jittered by a uniform random factor in
`[1 − rate, 1 + rate]`. With `rate = 0.05`, every offspring inherits each
trait scaled by something in `[0.95, 1.05]`. This is a multiplicative
mutation; the alternative additive form (`value + delta`) would be easier to
reason about for a fixed perturbation magnitude but harder to make
scale-invariant across the wildly different unit scales of the three traits
(vision ~2, max age ~60).

Importantly, `Traits` itself does not know what a "default" or a "child" is —
it just exposes the math. The decision of whether to mutate happens in
`Rabbit.tryReproduce` and `Wolf.tryReproduce`.

The `maxAge` field is typed `double` rather than `int` even though aging
happens in integer steps. This is intentional: with multiplicative mutation,
constraining to integers would either round bias the distribution (e.g. always
round-to-zero) or quantize evolution coarsely. The age comparison
`age >= traits.getMaxAge()` auto-promotes the int to a double, so a trait of
60.7 means "die at age 61" — perfectly well-defined.

### 4.3 `Animal` — the abstract base class

`Animal` is the heart of the OOP design. It is an abstract class (not an
interface) because every animal shares a substantial amount of state and a
dozen helper methods, and Java interfaces can't carry mutable state. Only the
two species-specific behaviours, `act(World)` and `getSpecies()`, are abstract.

Common state carried by every animal:

| Field            | Type     | Purpose                                                    |
|------------------|----------|------------------------------------------------------------|
| `x`, `y`         | `int`    | Current grid position                                      |
| `energy`         | `double` | Energy reserve; decays per tick, gained by eating          |
| `age`            | `int`    | Tick counter                                               |
| `traits`         | `Traits` | Final reference to the inherited trait bundle              |
| `alive`          | `boolean`| Tombstone flag — set false by `kill()` only                |

Why `boolean alive` instead of "remove from list immediately"? Because animals
are processed sequentially within a tick, and an animal might be killed by
another animal *during* the current tick (a wolf eats a rabbit before that
rabbit's `act()` is called). If the kill removed the rabbit from the master
list right then, the iterator the simulation is walking would either skip
elements or throw `ConcurrentModificationException`. Instead, kills set
`alive = false`, the act loop checks `if (a.isAlive())` before each call, and
**a single sweep at the end of the tick** removes all tombstones and merges in
all newborns. This is `World.commitTick()`.

The lifecycle helpers — `incrementAge`, `changeEnergy`, `setEnergy`, `kill`,
`hasStarved`, `hasDiedOfOldAge`, `setPosition` — are all small, named, and
focused. They exist so subclasses don't poke at fields directly; that
encapsulation keeps the place where energy is mutated easy to find.

### 4.4 `Rabbit` — prey behaviour

```java
@Override
public void act(World world) {
    SimulationParameters p = world.getParameters();

    incrementAge();
    changeEnergy(-p.getRabbitEnergyPerStep());

    if (hasStarved() || hasDiedOfOldAge()) { kill(); return; }

    eatGrassHere(world, p);
    moveRandomly(world);
    tryReproduce(world, p);
}
```

This is the entire rabbit decision loop. Each tick a rabbit:

1. **Ages** by one tick.
2. **Pays a small energy cost** for existing.
3. **Checks if it should die** of starvation or old age. If so, `kill()` it and
   return — the dead body is swept later.
4. **Eats grass on its current cell** if any — this drops the cell's grass
   state (through `Grid.setGrass(x, y, false)`, which keeps the running grass
   counter in sync) and adds a configurable energy boost.
5. **Moves to a random empty Moore-neighbour** (one of the eight
   king's-move-adjacent cells) by asking `World.findEmptyAdjacent`. If every
   neighbour is occupied the rabbit just stays put.
6. **Tries to reproduce.** If energy is at or above the inherited
   reproduction threshold and an adjacent cell is empty, the rabbit splits its
   energy in half, places a child with a *mutated* copy of its traits in the
   empty cell, and the child is buffered into `World.pendingBirths` to act on
   the *next* tick.

The eat-then-move order is important. If we moved first and then ate, a rabbit
that eats grass would only ever be eating "where it just stepped" — easier for
the grass to be consumed by the previous occupant. Eating-then-moving lets
each cell of grass be eaten by at most one rabbit per tick, then ensures
rabbits keep exploring.

Rabbits' movement is **purely random** — there is no predator-avoidance
heuristic. This is a deliberate simplification; adding fear-based motion
(rabbits flee adjacent wolves) is straightforward but would change the
character of the dynamics dramatically and is outside the proposal scope.

### 4.5 `Wolf` — predator behaviour

The wolf decision loop mirrors the rabbit's, but step 5 is replaced with a
two-stage hunt:

```java
boolean hunted = huntStep(world, p);
if (!hunted) {
    moveRandomly(world);
}
```

`huntStep` returns `true` if the wolf successfully made a directed move toward
prey (whether or not it ate something), and `false` if there was no prey
visible. When `false`, the wolf falls through to random movement so it doesn't
just sit still in an empty patch.

Inside `huntStep`:

1. Read the wolf's `visionRange` trait, round to an integer ≥ 1, and pass it to
   `World.findNearestPrey(x, y, range, Species.RABBIT)`. That method scans a
   `(2·range + 1)²` Chebyshev neighbourhood and returns the nearest live
   rabbit, or `null` if none.
2. If no prey is visible, return `false`.
3. Compute a single-step direction toward the prey via `Grid.stepTowardX/Y`.
   These return `-1`, `0`, or `+1` along each axis, picking the toroidally
   shorter direction.
4. Look at the target cell:
   - If it contains a live rabbit, **eat it**: kill the rabbit, take its cell
     (the `setOccupant(this)` call overwrites the dead occupant reference, so
     no explicit clearOccupant is needed on the target), gain
     `wolfEnergyFromRabbit` energy, return `true`.
   - If it contains another wolf, **abort and return `false`** so the caller
     falls back to random movement. (An earlier version returned `true` here,
     which made wolves freeze staring at unreachable prey in dense packs.)
   - If it's empty, just move there normally via `World.moveTo`.

Because the wolf's vision range is itself a heritable trait, selection
pressure can act on it: a wolf with too-short vision misses prey and starves;
a wolf with too-long vision spends energy chasing prey it can't catch quickly
enough. Over many generations the population's mean vision drifts toward
whatever value works best in the current environment — exactly the kind of
emergent natural selection the project is trying to demonstrate.

### 4.6 `Cell` — a single tile

`Cell` is intentionally tiny. It carries:

- Two `final int` coordinates (its own position).
- A `boolean hasGrass` flag.
- A nullable `Animal occupant` reference.

The "one agent per cell" rule means `occupant` is either `null` or a single
animal — never a collection. This was a deliberate scope choice: it simplifies
the renderer (one shape per cell), simplifies the agent rules (no
within-cell competition), and is sufficient to produce stable Lotka-Volterra
cycles. The classic NetLogo wolf-sheep model uses the same convention.

`Cell.setGrass(boolean)` is **package-private**, not public. This is the
enforcement mechanism for the running grass counter described in the next
section: external callers cannot mutate grass directly; they must go through
`Grid.setGrass(x, y, bool)`, which atomically updates both the cell and the
counter. Inside the package, `Grid` has the access it needs.

### 4.7 `Grid` — the spatial container

`Grid` owns a `Cell[][]` plus the bookkeeping that the cell array can't do on
its own. It exposes:

- `getWidth()`, `getHeight()` — the dimensions, fixed at construction.
- `getCell(x, y)` — fetches a cell, **with toroidal wrap-around**: any integer
  coordinate is valid, with `wrap(v, m) = ((v % m) + m) % m`.
- `wrapX(int)`, `wrapY(int)` — the wrap helper exposed publicly so animals
  can normalise positions before passing them around.
- `getNeighbors(x, y)` — the 8-cell Moore neighbourhood (excluding centre).
- `getCellsInRange(x, y, range)` — every cell within Chebyshev distance
  `range`, used by wolf vision.
- `chebyshevDistance(x1, y1, x2, y2)` — toroidally-aware king's-move distance.
- `stepTowardX/Y(from, to)` — the signed single-step direction along the
  shorter toroidal path, used by wolves moving toward prey.
- `setGrass(x, y, hasGrass)` — the only supported way to mutate grass; updates
  the running `grassCount`.
- `getGrassCount()` — the running count, O(1).

**Why toroidal?** Animals living at an edge would otherwise be advantaged or
disadvantaged compared to interior animals (fewer neighbours to compete with,
or a "wall" they can be cornered against). Wrapping eliminates these
geometric artifacts and keeps the dynamics spatially homogeneous, which is
both more interesting to watch and closer to how Lotka-Volterra models are
formulated mathematically.

**Why a running grass counter?** `Simulation.recordSnapshot` runs at the end
of every tick and needs to know how many grass cells exist (for the chart and
the CSV). Counting by scanning every cell is O(width × height) per tick —
fine at 80×80 but a 25-million-cell scan at 5000×5000. Instead, `Grid.setGrass`
maintains a counter incremented on `false→true` and decremented on `true→false`,
which is O(1) per cell change and O(events) per tick instead of O(grid).

### 4.8 `World` — the facade exposed to animals

`World` is the agent-facing API. Animals don't poke at the `Grid` directly or
walk a `List<Animal>` themselves; they ask the `World` to do high-level
things:

| Method                               | What it does                                                     |
|--------------------------------------|------------------------------------------------------------------|
| `getGrid()`                          | the underlying `Grid`                                            |
| `getParameters()`                    | the live `SimulationParameters`                                  |
| `getRandom()`                        | the shared seeded `Random` source                                |
| `getAnimals()`                       | unmodifiable view of the live animal list                        |
| `placeAnimal(Animal)`                | put an animal on its starting cell (used at world init)          |
| `scheduleBirth(Animal)`              | buffer a newborn for inclusion at end of tick                    |
| `moveTo(Animal, x, y)`               | move an animal to a target cell, succeeding only if empty        |
| `findEmptyAdjacent(x, y)`            | a randomly-chosen empty Moore-neighbour, or `null`               |
| `findNearestPrey(x, y, range, sp)`   | nearest live animal of a species in vision range                 |
| `commitTick()`                       | sweep dead animals, merge buffered births                        |

Two non-trivial behaviours buried in this facade:

1. **`findEmptyAdjacent` shuffles the neighbour list** before scanning. If we
   always returned the first empty neighbour in north-west-to-south-east
   order, animals would systematically reproduce and move in a preferred
   direction, biasing the dynamics. Shuffling makes it isotropic.

2. **Births are deferred.** `scheduleBirth(newborn)` adds the newborn into a
   `pendingBirths` list, *not* the master `animals` list. At the end of the
   tick, `commitTick()` first sweeps every dead animal off the grid and out
   of the master list, then merges in all the pending births. This guarantees
   newborns don't get to act on the same tick they were born — a classic bug
   in naïve agent-based simulations where reproduction can chain
   ("explosion" effects where a single tick produces many generations).

The animal list is exposed via `Collections.unmodifiableList`. Internal
mutation paths (`commitTick`, `placeAnimal`) write to the underlying list
directly; external callers (the renderer, the simulation snapshotting) get a
read-only view that throws `UnsupportedOperationException` on accidental
modification.

---

## 5. The simulation engine

The `com.predprey.sim` package is a thin shell that turns the model into a
running simulation: it builds a fresh `World` from parameters, advances it one
tick at a time, records statistics into a rolling history, and provides one
small file-output utility. It depends only on `com.predprey.model` and the
JDK.

### 5.1 `SimulationParameters` — the knobs

A plain mutable bean. Every tunable in the simulation lives here as a private
field with a public getter and setter. The fields are organised into logical
sections by inline comments:

- **Grid:** `gridWidth`, `gridHeight`.
- **Initial populations:** `initialRabbits`, `initialWolves`, `initialGrassCoverage`.
- **Grass:** `grassRegrowthRate`.
- **Rabbit economy:** `rabbitInitialEnergy`, `rabbitEnergyPerStep`,
  `rabbitEnergyFromGrass`, `rabbitReproductionThreshold`, `rabbitMaxAge`.
- **Wolf economy:** mirror of rabbit, plus `wolfVisionRange`.
- **Genetics:** `mutationRate`.
- **Pacing:** `ticksPerSecond`.

Two convenience methods, `defaultRabbitTraits()` and `defaultWolfTraits()`,
build a fresh `Traits` instance from the corresponding fields. These are used
by `Simulation.spawnInitialAnimals` so the *first* generation has trait values
matching the parameter defaults; from that point on, mutation takes over.

The class has no thread-safety machinery. The UI is the only writer (sliders
fire change events on the JavaFX thread), the simulation is the only reader,
and they run on the same thread, so plain field reads and writes are correct.

### 5.2 `PopulationSnapshot` — an immutable per-tick record

A final class with nine `final` fields and getters: tick number, rabbit count,
wolf count, grass cell count, and the five trait averages. There are no
setters; the only way to get a snapshot is via the constructor, which
`Simulation.recordSnapshot` uses.

Why immutable? Snapshots are added to the history list and read by both the
chart code and the CSV exporter. If any consumer mutated a snapshot the
others would see corrupted data on their next read. Making the snapshot
immutable removes the entire class of bug.

### 5.3 `Simulation` — the tick driver

This is the central orchestrator. It owns:

- A reference to the `SimulationParameters`.
- A `World` (rebuilt from scratch on every reset).
- A `currentStep` tick counter.
- A `history` list of `PopulationSnapshot`s (with an `unmodifiableList` view
  exposed to callers).
- A `seed` for the world's random source.

The constructor seeds and immediately resets. `reset()` is the heart of world
construction:

```java
public void reset() {
    this.world = new World(parameters, seed);
    this.currentStep = 0;
    this.history.clear();
    seedGrass();
    spawnInitialAnimals();
    recordSnapshot();
}
```

`seedGrass` walks every cell and sets it to grass with probability
`initialGrassCoverage`. `spawnInitialAnimals` builds a shuffled list of every
cell coordinate, then places `initialRabbits` rabbits and `initialWolves`
wolves into the first cells of the shuffled list. This guarantees no two
animals start on the same cell, and the population is uniformly randomly
distributed across the grid. `recordSnapshot` then takes the very first
snapshot (tick 0, before any `step()`), so the chart and stat cards have
data to display the moment the user opens the app.

The tick loop is small and worth quoting in full:

```java
public void step() {
    List<Animal> snapshot = new ArrayList<>(world.getAnimals());
    Collections.shuffle(snapshot, world.getRandom());

    for (Animal a : snapshot) {
        if (a.isAlive()) {
            a.act(world);
        }
    }
    world.commitTick();
    regrowGrass();

    currentStep++;
    recordSnapshot();
}
```

Six small steps:

1. **Snapshot the animals**, so newborns scheduled during the tick don't act
   on this tick (they're not in the snapshot copy).
2. **Shuffle the snapshot**, so iteration order doesn't bias outcomes (no
   "north-west animals always go first").
3. **Iterate**, skipping anything killed earlier in the same tick by another
   animal.
4. **Commit**: dead bodies are swept off the grid, buffered births are added
   to the master animal list. After this point, the world is consistent.
5. **Regrow grass.** A simple per-cell Bernoulli trial against
   `grassRegrowthRate`. Note this comes *after* the animal phase, so a rabbit
   that ate this tick won't immediately see the grass regrow under it.
6. **Record a snapshot.** Counts populations and trait sums (one pass over
   the live animal list), reads `grid.getGrassCount()` (O(1)), and pushes a
   `PopulationSnapshot` onto `history`.

`recordSnapshot` is careful with empty populations: if rabbits have gone
extinct, it records `0` for the rabbit average traits rather than dividing by
zero. The chart and stat cards know to display these zero values as `--`.

### 5.4 `CsvExporter` — output to disk

A tiny static-only utility. The `export(history, file)` method writes a UTF-8
CSV with a fixed header and one row per snapshot. The header is exposed as a
`public static final String HEADER` constant so other code (and graders!) can
verify the column layout without reading the body of the writer.

The columns are deliberately denormalised — each row carries both the raw
counts and the trait averages — so a single export can be loaded into Excel,
Python, R, or GNUplot without joins. Numeric columns use `%.4f` precision,
which is well below the noise floor of the simulation's stochastic dynamics.

---

## 6. The user interface

The UI lives in `com.predprey.ui` (and the application entry point at
`com.predprey.App`). The package depends on JavaFX, on the simulation engine,
and on the model. It pulls state out of `Simulation` and `World` once per
visual frame and never writes back into the model itself — only into the
parameters bundle.

### 6.1 `App` — JavaFX entry point

```java
public class App extends Application {
    @Override
    public void start(Stage stage) {
        SimulationParameters parameters = new SimulationParameters();
        Simulation simulation = new Simulation(parameters, System.currentTimeMillis());
        MainView view = new MainView(simulation);

        Scene scene = new Scene(view.getRoot(), 1280, 820);
        scene.getStylesheets().add(getClass().getResource("/com/predprey/ui/dark.css").toExternalForm());
        stage.setScene(scene);
        stage.setTitle("Predator-Prey Ecosystem Simulator");
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.show();
    }

    public static void main(String[] args) { launch(args); }
}
```

Six lines of meaningful code. Everything interesting is in `MainView`. Note
that the seed is `System.currentTimeMillis()` — every fresh launch produces
different dynamics; for reproducible experiments the user can override this
on Reset.

### 6.2 `MainView` — scene assembly

`MainView` is the glue that wires together the simulation, the loop, and
every UI component. It owns:

- The `Simulation`.
- A `Canvas` and its `Pane` wrapper (the `canvasHolder`).
- A `GridRenderer`.
- A `PopulationChart` and a `TraitEvolutionChart`.
- A `ControlPanel`.
- A `SimulationLoop`.

The layout is a `SplitPane` with the canvas on the left and a `VBox` on the
right; the `VBox` stacks the population chart, the trait chart, and a scrolled
control panel. The split divider starts at 58% so the canvas gets the bulk of
the horizontal space.

The interesting pieces:

- **Canvas resizing.** `Canvas` is not natively resizable in JavaFX, so we
  bind its `width`/`height` to the wrapper `Pane`'s dimensions and add
  listeners that re-render on resize. The renderer is constructed *before*
  the listeners are attached so the listener bodies cannot dereference a null
  field.
- **Button wiring.** `wireButtons()` attaches handlers to the four buttons
  that `ControlPanel` exposes. Start/Pause toggles the loop and updates the
  button text. Step calls `loop.stepOnce()` only when paused. Reset stops the
  loop, reseeds with the current wall-clock time, calls `simulation.reset()`,
  clears both charts, captures fresh trait baselines, and re-renders. Export
  pops a `FileChooser` and calls `CsvExporter.export`.
- **The `onTick` callback.** `MainView::onTick` is passed to the
  `SimulationLoop` constructor; the loop calls it after every tick (or burst
  of ticks). It re-renders the canvas, appends the latest snapshot to both
  charts, and refreshes the stat cards.

### 6.3 `SimulationLoop` — the AnimationTimer pump

The heart of the UI's pacing. `JavaFX`'s `AnimationTimer.handle(now)` fires
on every screen refresh (60Hz on most monitors, 144Hz on high-refresh
displays). The simulation, however, is supposed to tick at a user-configured
rate of 1–144 ticks/second. The loop does the time accounting:

```java
private void pump(long now) {
    double tps = Math.max(0.1, simulation.getParameters().getTicksPerSecond());
    long interval = (long) (1_000_000_000L / tps);
    if (lastTickNanos == 0) {
        lastTickNanos = now;
        onTick.run();
        return;
    }

    int ticksThisFrame = 0;
    while (now - lastTickNanos >= interval && ticksThisFrame < MAX_TICKS_PER_FRAME) {
        simulation.step();
        lastTickNanos += interval;
        ticksThisFrame++;
    }
    if (now - lastTickNanos > interval * MAX_TICKS_PER_FRAME) {
        lastTickNanos = now;
    }
    if (ticksThisFrame > 0) {
        onTick.run();
    }
}
```

Three clever bits:

1. **The accumulator pattern.** Rather than firing on every frame and hoping,
   the loop maintains `lastTickNanos` and runs as many ticks as fit in the
   elapsed wall-clock interval. This means the simulation rate stays stable
   regardless of display refresh rate.
2. **`MAX_TICKS_PER_FRAME = 8`.** Protects against the death spiral where a
   slow tick causes the next frame to need many more ticks, which causes that
   frame to be even slower, etc. Capping at 8 means the worst-case frame
   does at most 8× the per-tick work, no matter what.
3. **Re-anchor after a stall.** If the wall clock has run far ahead of
   `lastTickNanos` (the user dragged the window, the JVM paused for GC), we
   reset the anchor so the loop doesn't try to catch up by running thousands
   of ticks in a single frame.

The `onTick` callback is invoked **once per frame** — even if multiple
simulation ticks happened this frame, only one render happens, because
intermediate frames would be invisible anyway.

`stepOnce()` is the manual-step path used by the Step button; it runs exactly
one tick and one repaint.

### 6.4 `GridRenderer` — Canvas painter

`GridRenderer` draws the world onto a `Canvas`. It has two render paths,
chosen at runtime based on grid size:

- **Rect path** (`renderRects`): used when the grid has at most
  `FAST_PATH_CELLS = 250 000` cells (i.e. 500×500 or smaller). Draws each
  cell as a `fillRect` and each animal as a `fillOval` inset by 10% of the
  cell size so the grass colour shows around it. Sharp, supports the circle
  visual.
- **Pixel path** (`renderPixels`): used above the threshold. Allocates a
  cached `WritableImage` sized exactly `gridWidth × gridHeight`, fills an
  `int[]` buffer with one ARGB value per cell (cell colour, then animal
  colour overwriting), pushes it via a single
  `PixelWriter.setPixels(...)` call, then draws the image scaled to fit the
  canvas with `setImageSmoothing(false)` for crisp pixels.

The pixel path is two orders of magnitude faster than per-cell `fillRect`
calls at multi-million-cell sizes. It loses the inset-circle aesthetic, but
at that zoom each cell is sub-pixel anyway and the user just sees coloured
dots.

The image and buffer are cached and reallocated only when the grid dimensions
change (which only happens on Reset after a grid-size slider edit).

Colour constants live at the top of the file. Grass is `#365a1f`, bare is
`#7a5d36`, rabbits are `rgb(255, 247, 0)` (bright yellow), and wolves are
`rgb(255, 0, 0)` (pure red). The same yellow and red appear on the population
chart's lines, so a glance at either tells you which species is which without
reading the legend.

### 6.5 `ControlPanel` — the right-hand sidebar

The largest UI class by line count, but its job is mechanical: build a
vertical column of sections, each containing buttons, stat cards, or
sliders. In order:

1. **Action buttons:** Start/Pause, Step (top row); Reset, Export CSV (bottom
   row).
2. **Status section:** the 2×2 `populationGrid` of `StatCard`s — TICK,
   GRASS CELLS, RABBITS, WOLVES.
3. **Trait averages section:** the 2×3 `traitGrid` — R. REPRO, R. MAX AGE,
   W. VISION, W. REPRO, W. MAX AGE (and one empty slot).
4. **Pacing section:** the speed `EditableSlider` (1–144 ticks/sec).
5. **Live parameters section:** five sliders that write back into the
   parameters bundle in real time — grass regrowth, mutation rate, default
   rabbit reproduction threshold, default wolf reproduction threshold,
   default wolf vision.
6. **Initial conditions section:** three sliders that take effect only on
   the next Reset — grid size, initial rabbits, initial wolves.

The control panel is **passive**: it exposes the buttons via getters (so
`MainView` can attach action handlers) and exposes one method,
`updateStats(snapshot)`, that refreshes every stat card from the latest
`PopulationSnapshot`. It does not know about the simulation directly; the
loop and the stat updates are entirely `MainView`'s concern.

### 6.6 `EditableSlider` — slider with inline numeric edit

A small custom component so the user can read the exact slider value and edit
it precisely. Each `EditableSlider` is a `VBox` of:

- A header `HBox` containing the parameter name (left) and the current value
  (right) — the value is a `Label` styled with the `value-label` CSS class.
- A standard JavaFX `Slider` underneath.

The value `Label` is bound to the slider's value property via a custom
`StringBinding` that calls `String.format(format, value)`, so it always shows
the current value. Double-clicking the label hides it and reveals a sibling
`TextField` (managed-flag toggle) pre-filled with the current value. Pressing
Enter or letting focus leave parses the input, clamps it to
`[slider.min, slider.max]`, and writes the result into the slider. Pressing
Escape cancels. If the parse fails, the slider is unchanged.

The `DoubleSetter` callback fires on every slider value change, regardless of
whether the change came from a drag, a programmatic set, or a successful text
edit. This is what writes back into `SimulationParameters`.

### 6.7 `StatCard` — title-over-value card

A trivial component: a styled `VBox` containing a small grey title `Label`
above a larger monospace value `Label`. `setValue(text)` updates the value;
the title is set at construction. Used for the population and trait grids in
the control panel.

The styling lives entirely in `dark.css` under the `.stat-card`,
`.stat-title`, and `.stat-value` selectors — rounded corners, dark
background, subtle 1px border.

### 6.8 `PopulationChart` — the live counts chart

A wrapper around a JavaFX `LineChart<Number, Number>` with two series,
"Rabbits" and "Wolves". Each series is appended to in `append(snapshot)`,
which records `(snapshot.step, snapshot.count)`. Both series are trimmed to
the most recent `WINDOW_SIZE = 500` data points so the X-axis stays a
rolling window — important so JavaFX doesn't have to re-render thousands of
points on every refresh.

The series are styled to match the grid colours: yellow for rabbits, red for
wolves. This is done via per-chart CSS scoping: the chart node is given the
style class `population-chart`, and `dark.css` selectors like
`.population-chart .default-color0.chart-series-line { -fx-stroke: #fff700; }`
target only this chart's series. The trait chart has its own
`trait-chart` class with a different palette and doesn't conflict.

`clear()` is called on Reset; it empties both series and the chart re-ranges
its axes from the next append.

### 6.9 `TraitEvolutionChart` — the live trait chart

Sits below the population chart in the same `VBox`, so the two charts share
the same X-axis units (tick number) and visually align time-wise. It plots
five series — wolf vision, wolf reproduction threshold, wolf max age, rabbit
reproduction threshold, rabbit max age — but **normalised against the
parameter defaults captured at world reset**.

Why normalised? Raw values would push the five series onto wildly different
vertical bands (vision ~2, max age ~60, reproduction threshold ~12–45) and
fractional drift would be invisible. Dividing each by its baseline puts every
series near `y = 1`, so a value of 0.95 means "5% lower than the starting
default" and the chart visualises evolutionary drift directly.

`captureBaseline(params)` snapshots the current default values from the
parameters bundle. It's called at construction (so the first run uses the
defaults at app start) and again on every Reset (so the baseline matches the
just-rebuilt world).

`append(snapshot)` skips writing a series if the underlying population is
zero (which would mean dividing by zero in the snapshot's own averaging
already produced a zero), so extinct species don't drag the chart line down
to zero.

The series legend is small (5 items, small font, tight spacing) so it fits
on one row at the typical right-column width. Series names are abbreviated:
"W. vision", "W. repro", "W. age", "R. repro", "R. age".

### 6.10 `dark.css` — theming

The CSS file styles every JavaFX node the app uses. Highlights:

- The root colour palette uses `-fx-base` and `-fx-background` so JavaFX's
  built-in nodes (alert dialogs, scrollbars, etc.) automatically pick up the
  dark theme.
- Buttons have an 8px background radius, a hand cursor, and a hover/pressed
  state (slight lighter/darker tint).
- Sliders have a dark `track` and a circular `thumb`; the thumb lights up on
  hover.
- Charts have a `#232323` background with a 10px radius, a slightly darker
  plot background (`#1a1a1a`) with rounded corners, muted axis tick labels,
  and a subtle translucent legend background.
- Per-chart series colours are scoped under `.population-chart` and
  `.trait-chart` to avoid collision.
- `.stat-card`, `.stat-title`, `.stat-value`, and `.value-label` are custom
  classes used by `StatCard` and `EditableSlider`.

The CSS is loaded once in `App.start()` via
`scene.getStylesheets().add(...)`. Nothing live-reloads — to see CSS changes,
restart the app.

---

## 7. The headless smoke test

`com.predprey.SimulationSmokeTest` is a `main()` class that lives in
`src/main/java` (despite the "Test" in its name — it's not a JUnit test). It
exists for one reason: to let parameter tuning happen without the GUI in the
loop. The complete simulation engine runs in its `main`, prints population
samples every ~50 ticks, and reports peak counts and any extinction events.

Two arguments, both optional: total ticks (default 1500) and seed (default
42). Run it after `mvn compile`:

```
java -cp target/classes com.predprey.SimulationSmokeTest 2000 42
```

The smoke test is invaluable for parameter tuning: when the defaults were
being dialled in, dozens of seeds were run for thousands of ticks each to
verify both species reliably survive. It would be impractical to do that
through the GUI.

---

## 8. Lifecycle walkthroughs

### 8.1 Application startup

1. JVM launches `App.main`, which calls `Application.launch(args)`.
2. JavaFX initialises and calls `App.start(stage)` on the JavaFX Application
   Thread.
3. A fresh `SimulationParameters` is constructed with all default values.
4. A `Simulation` is built with `parameters` and a wall-clock seed; its
   constructor calls `reset()` immediately, which:
   - Builds a new `World` (and a new `Grid`, allocating every `Cell`).
   - Seeds grass on each cell with probability `initialGrassCoverage`.
   - Spawns `initialRabbits + initialWolves` animals on shuffled-random cells.
   - Records the tick-0 snapshot.
5. A `MainView` is built. This is the moment the entire UI tree is created:
   `Canvas`, `Pane`, `GridRenderer`, `PopulationChart`, `TraitEvolutionChart`,
   `ControlPanel`, `SimulationLoop`. The button handlers are attached. The
   initial snapshot is appended to both charts. The grid is rendered for the
   first time.
6. The `Scene` is created at 1280×820, the stylesheet is loaded, and the
   stage is shown.

The user now sees: a populated grid on the left (a sea of green grass
speckled with yellow rabbits and red wolves) and a chart-and-stats sidebar
on the right showing tick 0 values. The simulation is **paused** — the loop
is created but not started. The user must click "Start" to begin ticking.

### 8.2 A single simulation tick

The user clicks Start. `loop.start()` runs, which calls
`AnimationTimer.start()`. The next vertical sync triggers
`AnimationTimer.handle(now)`, which calls `pump(now)`. On the first frame,
`lastTickNanos` is 0, so the loop just anchors the clock and runs `onTick`
(which renders and updates the chart).

On the next frame, enough wall-clock time has passed for at least one tick.
The loop calls `simulation.step()`:

1. The current `world.getAnimals()` list is copied into a new
   `ArrayList<Animal> snapshot`. Newborns from previous ticks that are
   already in the master list will be in this snapshot; newborns scheduled
   *during* this tick will not.
2. `snapshot` is shuffled with the world's `Random`.
3. The loop iterates `snapshot`. For each animal that's still alive:
   - **Animal.act(world)** is called. The implementation depends on the
     subclass:
     - `Rabbit.act`: ages, pays step energy, dies if applicable, eats grass
       on the current cell (calling `Grid.setGrass` to atomically clear it
       and decrement the grass counter), tries to move to a random empty
       neighbour, tries to reproduce by splitting energy and scheduling a
       newborn with mutated traits.
     - `Wolf.act`: ages, pays step energy, dies if applicable, scans the
       Chebyshev neighbourhood of size `visionRange` for the nearest live
       rabbit. If found, moves one step toward it, eating it on arrival
       (`occ.kill()`, take the cell, add `wolfEnergyFromRabbit` energy). If
       not found (or blocked by another wolf), falls through to random
       movement. Then tries to reproduce.
4. After all animals have acted, `world.commitTick()`:
   - Walks `animals` backward, clearing the cell occupant for any tombstone
     animal and removing it from the list.
   - Adds every animal in `pendingBirths` to `animals`, then clears
     `pendingBirths`.
5. `regrowGrass()` walks every cell. Each bare cell rolls a uniform random;
   if it's below `grassRegrowthRate`, the cell becomes grass (which calls
   `Grid.setGrass` and increments the grass counter).
6. `currentStep` increments.
7. `recordSnapshot()` walks `world.getAnimals()` once to compute species
   counts and trait sums, reads `grid.getGrassCount()` in O(1), and
   constructs an immutable `PopulationSnapshot` which is appended to
   `history`.

The loop's `pump` then calls the `onTick` callback exactly once for this
frame (even if multiple ticks were processed):
- `GridRenderer.render(world)` paints the canvas. This either runs the rect
  path or the pixel path depending on grid size.
- `PopulationChart.append(snapshot)` adds (step, rabbits) and (step, wolves)
  data points; trims old points if the window is full.
- `TraitEvolutionChart.append(snapshot)` adds normalised trait points.
- `ControlPanel.updateStats(snapshot)` refreshes every stat card.

The next frame repeats from step 1, and so on.

### 8.3 What happens when the user drags a slider

Slider value-change listeners are wired in `EditableSlider`'s constructor
via `slider.valueProperty().addListener(...)`, which calls the supplied
`DoubleSetter` callback. For example, the grass-regrowth slider's callback is
`params::setGrassRegrowthRate`.

Because the simulation reads parameters fresh from `world.getParameters()` on
every animal action, **live parameters take effect on the very next tick**.
The user can drag the regrowth slider and immediately see grass grow back
faster.

The "Initial conditions" sliders (grid size, initial rabbits, initial wolves)
also write to the parameter bundle immediately, but the world has already
been built — those values only matter during `Simulation.reset()`, so the
user has to click Reset to see them take effect.

### 8.4 Reset, Step, and Export

- **Reset** stops the loop, sets the start-pause button label back to
  "Start", reseeds with the current wall-clock time so the next run is
  fresh, calls `simulation.reset()` to rebuild the world, clears both
  charts, captures fresh trait baselines for the trait chart, appends the
  new tick-0 snapshot, refreshes the stat cards, and re-renders.
- **Step** is enabled regardless but only does anything when the loop is
  paused — `loop.stepOnce()` runs exactly one `simulation.step()` and one
  `onTick`, which is useful for slow-motion debugging.
- **Export CSV** opens a JavaFX `FileChooser` (which momentarily blocks the
  JFX thread; the loop pauses for as long as the chooser is open). On
  selection it calls `CsvExporter.export(simulation.getHistory(), file)` and
  shows an `Alert` reporting how many rows were written.

---

## 9. Cross-cutting concerns

### 9.1 Threading model

Single-threaded. Everything happens on the JavaFX Application Thread:
parameter slider events, the `AnimationTimer.handle` callback, the
simulation tick, the canvas rendering, the chart updates, the stat-card
updates, and the file-chooser dialog.

This has two large benefits:

1. **No locks, no races, no `Platform.runLater`.** A complete tick happens
   atomically from the perspective of any other code in the app, because
   nothing else is running.
2. **The renderer always sees a consistent world.** It is simply impossible
   for the renderer to fire halfway through a tick.

The cost is that any single tick must finish in less than the frame budget
(~16ms at 60Hz), or the UI feels sluggish. At 80×80 with ~500 animals
that's trivial. At 5000×5000 the grass-regrowth pass alone takes longer than
a frame, so the effective tick rate drops accordingly — but the UI itself
stays responsive because `MAX_TICKS_PER_FRAME` caps the per-frame budget.

### 9.2 Determinism

Given the same `SimulationParameters` and the same seed, the simulation
produces exactly the same dynamics every time it runs. This is because:

- All random decisions go through `world.getRandom()`, the single seeded
  `Random` instance.
- The animal list iteration order is shuffled but with the same seed-derived
  sequence.
- Births are deferred and dead-sweeps happen in deterministic order.

Determinism makes the smoke test useful (you can rerun a regression with the
same seed), and lets the user reproduce interesting runs they spot in the
GUI by noting the seed.

The only non-determinism in the GUI loop is the wall-clock pacing — slow
frames cause variable numbers of ticks per frame — but this only affects
*when* ticks happen, never *what* they do.

### 9.3 Memory model

The dominant memory cost at large grid sizes is the `Cell[][]` array. Each
`Cell` is roughly 32 bytes (object header + two ints + a boolean + an
animal reference, padded). At 5000×5000 that's about 800 MB — which is why
the Maven plugin sets `-Xmx2g`.

The animal list is comparatively cheap: each animal is ~80 bytes, and even
at 5000×5000 there are usually only tens of thousands of animals (the
density is sparse). The `pendingBirths` list never holds more than one tick's
worth.

The renderer's pixel path allocates one `WritableImage` and one `int[]`
buffer at the grid's pixel dimensions; both are cached and reused across
frames, reallocated only when the grid is resized.

The chart's data series are bounded by `WINDOW_SIZE = 500` points each
(2 + 5 = 7 series total = 3,500 points) — fixed cost regardless of how long
the simulation runs.

### 9.4 Performance and scalability

For the default 80×80 grid with ~500 agents:
- Per-tick cost is dominated by the animal loop: ~500 act calls, each
  doing a few cell lookups and one or two RNG draws. Total: under 1 ms.
- Per-frame render cost: ~6,400 fillRect + ~500 fillOval = ~7,000 draw
  calls. Negligible.

At 500×500 (the rect/pixel threshold) the renderer is still in the rect
path with ~250,000 fillRects per frame — borderline. Above that the pixel
path takes over and per-frame render cost drops to a single
`PixelWriter.setPixels` and a single `drawImage`, both O(grid).

At 5000×5000 (25M cells):
- Grass regrowth iterates every cell — 25M random draws per tick. Modern
  hardware does this in 25–50 ms.
- Snapshot iterates every animal (typically tens of thousands) — fast — and
  reads `grid.getGrassCount()` in O(1).
- Pixel path render is one giant memory transfer and a downscale — fast.

The largest practical bottleneck at extreme sizes is `Simulation.spawnInitialAnimals`,
which currently allocates a `List<int[]>` of every cell coordinate to shuffle
for spawn locations. At 5000×5000 that's ~600 MB of throwaway garbage on a
single Reset. It works under the 2 GB heap but causes a noticeable GC pause.
A future fix is to use random sampling with collision rejection when
populations are sparse (the typical case at huge grids).

---

## 10. OOP concepts demonstrated

This is a CS-212 (Object Oriented Programming) project, so the codebase is
deliberately structured to make every major OOP concept visible to a
student or a grader. A quick map:

| Concept                | Where to look                                                      |
|------------------------|--------------------------------------------------------------------|
| **Inheritance**        | `Animal` is abstract; `Rabbit` and `Wolf` extend it.               |
| **Polymorphism**       | The simulation calls `a.act(world)` on `Animal` references; the JVM dispatches to `Rabbit.act` or `Wolf.act` at runtime. |
| **Abstraction**        | `Animal` declares `act` and `getSpecies` abstract — subclasses must define species-specific behaviour. `World` is a facade that hides the `Grid` and the master animal list behind a small high-level API. |
| **Encapsulation**      | All state in `Animal`, `Cell`, `Grid`, `World`, `SimulationParameters`, etc. is `private`. Read access via getters; write access only through methods that maintain invariants (e.g. `Grid.setGrass` keeps the grass counter in sync). `Cell.setGrass` is package-private to enforce that nothing outside the model package can corrupt the counter. |
| **Composition**        | `Animal` *has-a* `Traits`. `Cell` *has-a* nullable `Animal` occupant. `World` *has-a* `Grid` and a `List<Animal>`. `Simulation` *has-a* `World` and a `List<PopulationSnapshot>`. |
| **Immutability**       | `Traits` is final and exposes only `mutated()`, which returns a fresh instance. `PopulationSnapshot` has only final fields and getters. |
| **Enums**              | `Species` enumerates the legal animal types; `Animal.getSpecies()` returns it. |
| **Generics**           | The chart classes use `XYChart.Series<Number, Number>`. `List<Animal>` and `List<PopulationSnapshot>` are everywhere. |
| **Functional interfaces** | `EditableSlider.DoubleSetter` is a tiny functional interface used as a callback for slider value changes. The simulation's `onTick` is a `Runnable`. |
| **Resource management** | `CsvExporter.export` uses try-with-resources for the `BufferedWriter`. |

The point of these isn't just to tick boxes for grading — they make the code
genuinely better. Sealing `Cell.setGrass` package-private isn't a textbook
exercise; it's the only reason the grass counter can't drift. Making
`Traits` immutable means a parent and a child cannot accidentally share a
reference and mutate each other.

---

## 11. Notable design decisions

### One agent per cell, not multiple

The "one occupant per cell" rule was chosen at the project's outset for
three reasons:

1. **Simpler renderer.** One animal per cell means one shape per cell. With
   multiple occupants we'd need to either pile shapes (visually busy) or
   draw a different glyph (loses information).
2. **Simpler agent rules.** Movement and reproduction need only check "is
   the target cell empty?" rather than "is the target cell at capacity?".
3. **Sufficient for emergence.** The classic NetLogo wolf-sheep model uses
   the same rule and produces clean Lotka-Volterra cycles.

The trade-off is that population density is capped at one animal per cell,
which can artificially limit explosion phases. This shows up as flat tops
on the population chart at peak densities.

### Toroidal grid, not bounded

Bounded grids create edge effects (animals at corners have fewer neighbours)
that distort the dynamics. Toroidal wrap gives every cell exactly the same
neighbourhood, so the spatial dynamics are homogeneous everywhere on the
grid.

The cost is a slightly more complex distance metric (`Grid.chebyshevDistance`
takes the minimum of forward and backward wrap distances), but that's
encapsulated in `Grid` and animals don't have to think about it.

### Shuffle iteration order each tick

Without shuffling, the simulation would systematically advantage animals
processed earlier in the iteration. Top-row animals would always get to
eat grass and reproduce before bottom-row animals; they'd consume resources
first and their offspring would find more empty cells. Over thousands of
ticks this would create persistent positional bias.

Shuffling per tick removes this entirely. The cost is one `Collections.shuffle`
per tick — O(n) with small constants, negligible.

### Deferred births

When an animal reproduces, its offspring is buffered into `World.pendingBirths`
and only added to the master animal list at the end of the tick by
`commitTick`. The newborn doesn't act on the tick it was born.

If we let newborns act immediately, a parent could reproduce, the child
could then immediately reproduce, the grandchild could reproduce, etc. — a
single tick could produce many generations. This is unrealistic and creates
chaotic explosion dynamics.

### Energy-splitting reproduction

When an animal reproduces, its current energy is halved and the child gets
the other half. This naturally limits reproduction frequency: after
reproducing, the parent is below its threshold and must accumulate energy
again before the next reproduction.

The alternative of "fixed cost, fixed initial energy for child" is also
common in agent-based models; energy splitting was chosen because it makes
the energy budget closed (no energy is created or destroyed by reproduction
alone) and it produces stable cycles in our parameter space.

### Heritable, mutable traits

Each animal carries its own `Traits` instance, inherited from its parent
with a small random mutation. This is the foundation of the trait
evolution stretch goal. A simpler design would have all animals of a
species share a single global trait set; it would be one less object per
animal but would foreclose evolution entirely.

### Smoke test in `src/main/java`, not `src/test/java`

The `SimulationSmokeTest` class has a `main()` and is intended to be run by
hand for parameter tuning, not by JUnit. Putting it in `src/test/java`
would mean `mvn compile` doesn't build it; users would need
`mvn test-compile` and a longer classpath. Putting it in `src/main/java`
makes the README's run command work straight after a fresh `mvn compile`.

The cost is that the class ends up in the production jar — but it's a few
KB and never runs unless explicitly invoked.

---

## 12. Known limitations and future work

### Wave direction bias

`World.findNearestPrey` iterates the cells-in-range deterministically and
uses strict `<` comparison, which means among multiple equidistant prey the
wolf always picks the one in the `(-x, -y)` direction (top-left). This is a
small but systematic bias that, compounded over thousands of ticks,
produces visible diagonal traveling waves in the population pattern.
Randomising the tie-break (or shuffling the cells-in-range list) would
make wave direction isotropic.

### Big-grid spawn shuffle

`Simulation.spawnInitialAnimals` allocates a `List<int[]>` of every cell
coordinate to shuffle for spawn placement. At 5000×5000 that's ~600 MB of
throwaway garbage on each Reset. Random sampling with collision rejection
would be O(animals) instead of O(cells) when populations are sparse, which
is the typical case at huge grids.

### Grass regrowth scan

Even with the running counter, grass regrowth still iterates every cell each
tick to roll its independent Bernoulli trial. This is O(grid) per tick. A
geometric-distribution sampler that "skips ahead" to the next regrowth event
could turn this into O(events), which would be a 20× speedup at the default
5% regrowth rate.

### No predator avoidance

Rabbits move uniformly randomly even with wolves adjacent. Adding a small
flee-from-wolves component to rabbit movement would change the dynamics
character (longer cycles, larger amplitude) and is a natural extension.

### No spatial features

The grid is uniform. Adding "obstacles" (impassable cells), "rivers" (cells
that affect movement cost), or "forests" (cells that affect vision) would
make the spatial dynamics much richer. This was listed as a stretch goal in
the proposal but is not in scope for the current build.

### Single render path for animals

In the pixel path the renderer paints each animal as a single pixel. At
mid-range grid sizes (say 600–1500 cells/side) it would be nice to draw
animals as 2×2 or 3×3 pixel blocks so they're visible against the grass.
A tiered renderer with three thresholds could do this.

---

## 13. Glossary

- **Tick** — one discrete time step of the simulation. Every animal acts
  exactly once per tick.
- **Chebyshev distance** — the king's-move distance on a grid:
  `max(|dx|, |dy|)`. Cells one Chebyshev step away form the 8-cell Moore
  neighbourhood.
- **Moore neighbourhood** — the eight cells immediately surrounding a
  central cell (including diagonals). Contrast with the 4-cell von Neumann
  neighbourhood (only orthogonal).
- **Toroidal grid** — a grid where the left and right edges are connected,
  and the top and bottom edges are connected. Topologically a torus. Used
  here to eliminate edge effects.
- **Lotka-Volterra equations** — a pair of differential equations that
  describe predator-prey population cycles in continuous-time non-spatial
  models. Our simulation produces qualitatively similar cycles via
  discrete-time spatial agent dynamics.
- **Agent-based modelling (ABM)** — a simulation paradigm where global
  behaviour emerges from many independent agents following simple local
  rules. Our project is a small instance.
- **Emergence** — global patterns that aren't explicit in the local rules.
  The cycling of populations and the drift of average traits in this
  project are both emergent.
- **Tombstoning** — marking an object as deleted (via a flag) but not
  removing it from a collection until a later sweep, to avoid mutating the
  collection during iteration. Used here for animal deaths within a tick.
- **PixelWriter** — JavaFX API for writing pixel data into a `WritableImage`
  in bulk, much faster than per-pixel calls. Used by the renderer's fast
  path.
- **AnimationTimer** — JavaFX API that fires a callback once per screen
  refresh on the JavaFX Application Thread. Used here to drive the
  simulation loop.

---

*End of walkthrough. If something here is wrong, outdated, or unclear,
treat the source as authoritative — this document is a guide to the source,
not a substitute for it.*
