# Battleships

A Battleships game and a bot in Kotlin. The recruiters copy the bot's source
into their tournament engine, so the bot is the product. The local game exists
to play one match against it and write the match log.

- Task statement (Polish): `docs/TASK.md`. Re-read it before deciding anything
  about rules, the contract or the log format.
- Tournament contract: `src/main/kotlin/jd/mg/ships/tournament/api/Bot.kt`,
  package `jd.mg.ships.tournament.api`, provided by the recruiters.
- Sample match log: `docs/games_log.log` (the task links it as
  `ships-game-20261119-195948.log`). It is the reference for the log format.

## Hard constraints

- Never edit `Bot.kt`. Keep its package, type names and signatures exactly.
- The bot class is public, has a public no-arg constructor, and holds state for
  one match only (the tournament creates a new instance per match).
- Bot code depends only on `Bot.kt` and the Kotlin stdlib: no libraries and no
  imports from the local engine. Keep it in its own package so the README can
  name the exact files to copy.
- No experimental or very recent language features in bot code. The
  tournament engine's Kotlin version is unknown.
- Over 500 ms on a move loses the match. Aim for under 50 ms in the worst case
  and keep a test that measures it.
- Three invalid moves in a row lose the match. The bot shoots only at positions
  it received in `chooseShot` and places only ships that satisfy the rules.
- The local engine never trusts a bot. It validates bounds, overlap, shared
  edges (touching corners is allowed), repeated shots, the retry after an
  invalid move, the three-strike loss and the time limit.
- The log matches the sample exactly: file name `ships-game-yyyyMMdd-HHmmss.log`,
  every line starts with `HH:mm:ss.SSS`, written from player 1's perspective,
  `enemy-ship` lines after `game-over`.

## Deliverables

- `README.md`: how to run, the bot's fully qualified class name, and the source
  files needed to run it.
- `AI_USAGE.md`: the agent's name and one or two examples, each with the
  prompt, how the result was checked, and what was accepted or changed.
- Exactly one `ships-game-*.log` in the project root, from a real run.

## Commands

```bash
./gradlew build   # compile and run all tests
./gradlew test
./gradlew run     # one match, writes ships-game-*.log
```

The JDK comes from the Gradle toolchain (`jvmToolchain` in `build.gradle.kts`).

## Architecture

One Gradle module. Directories follow packages in full
(`src/main/kotlin/jd/mg/ships/...`, the same under `src/test/kotlin/`).

| Package | Role | May use |
|---|---|---|
| `jd.mg.ships.tournament.api` | recruiters' contract, never edited | — |
| `jd.mg.ships.bot` | the product: the bot | the contract and `kotlin.*` only |
| `jd.mg.ships.game` | local engine: rules, board, match loop, event port | the contract |
| `jd.mg.ships.log` | match log from player 1's view | `jd.mg.ships.game`, the contract |
| `jd.mg.ships` (`Main.kt`) | composition root | everything |

- The engine never uses `jd.mg.ships.bot`; it sees bots only as `Bot`. It keeps
  its own ship geometry, so the referee checks the bot independently.
- Contract types are used directly on both sides; there is no mapping layer.
- Two abstractions only: `MatchListener` (engine port, implemented by the log)
  and `ShotStrategy` (the bot's extension point for another shooter).
- Everything in `jd.mg.ships.bot` is `internal` except `AdmiralBot`.
- `ArchitectureTest` enforces the "May use" column.

Bot code must compile on an old Kotlin compiler (`Bot.kt` needs at least 1.4).
This overrides the general Kotlin rules for `jd.mg.ships.bot`:

- No `sealed interface`, `fun interface`, `value class`, `data object`,
  `enum.entries` (use `values()`), `..<` (use `until`), guard conditions in
  `when`, `buildList`, `kotlin.time`, `@OptIn`, and no `max`/`min`/`maxBy`/`minBy`
  on collections (write the loop).
- Read `shot.sunkShip` into a local `val` before the null check.

## Code style

- Kotlin official code style.
- No comments or KDoc. Names and small functions carry the meaning; the bot's
  strategy is explained in the README instead.
- Model the domain with types: data or value classes for coordinates and ships,
  sealed types with an exhaustive `when` (no `else`) for variants.
- `val` and read-only collections by default; `private` or `internal` unless a
  type is deliberately public API.
- Invariants use `require`/`check` with a message. No `!!` outside tests.
- Error handling: typed `catch` clauses when a failure is translated or
  rethrown; `runCatching` only when the failure becomes a value and never
  around suspend calls; never swallow `Exception` silently.
- Randomness and time are injected (`Random`, a clock) so engine and bot runs
  are reproducible in tests with a fixed seed.

## Testing

- JUnit 5 through `kotlin("test")`. Fast unit tests, no sleeps.
- Cover: placement rules (bounds, overlap, shared edge vs. corner), shot
  validation, retry and three-strike loss, sunk detection, the exact log line
  format, and the bot over many seeded matches (never an invalid move, always
  within the time limit, finishes every match).
- A bug fix comes with a test that reproduces the bug.

### TDD

Behaviour is built test-first. The step's test list comes from the plan.

1. Write the tests. Expected values come from the plan, the sample log or the
   task statement, never from running the code under test.
2. Run the narrowest test command and see them fail for the expected reason.
3. Write the simplest code that passes, then refactor while green.
4. Commit tests and code together: one green commit per step, so every commit
   builds.

- Never weaken, skip or delete a test to get green. If a planned test looks
  wrong, stop and report it.
- Fake only real boundaries: scripted bots, a fixed clock, a seeded `Random`.
- Not test-first: Gradle setup, `Main.kt` wiring, docs, and guards that inspect
  existing code (architecture, timing).

## Working principles

These bias toward caution over speed. For trivial tasks, use judgment.

### 1. Think before coding

- State your assumptions explicitly. If uncertain, ask.
- If multiple interpretations exist, present them; don't pick silently.
- If something is unclear and neither `docs/TASK.md`, `Bot.kt`, the sample log
  nor the code answers it, name what's unclear and ask before implementing.
  Don't fill the gap with a plausible default.
- Always ask when the task leaves a point open in the game rules, the
  tournament's behavior (what counts as an invalid move, what the 500 ms
  covers) or the log format. Give the options and your recommendation.
- Don't ask what the repo can answer: read the file, check the type, run the
  build.
- If a simpler approach exists, say so. Push back when warranted.
- For a non-trivial change, write a short plan first and wait for approval.
  Before citing a file or type in a plan, check that it exists on disk.

### 2. Simplicity first

- No features beyond what was asked, no abstractions for single-use code, no
  configurability that wasn't requested.
- No error handling for impossible scenarios.
- If you write 200 lines and it could be 50, rewrite it. Would a senior
  engineer call this overcomplicated? Then simplify.

### 3. Surgical changes

- Touch only what the request needs. Don't reformat or refactor adjacent code.
- Match the existing style.
- Remove imports, variables and functions that your change made unused.
  Mention other dead code instead of deleting it.
- Every changed line should trace back to the request.

### 4. Verify proportionately

- Outside the TDD loop, write the whole change first, then verify once with the
  narrowest command that covers it, usually `./gradlew build`.
- When a check fails, fix the cause. Never loosen an assertion, skip a test or
  raise a limit just to get green.
- Report the commands that ran and their result. Never imply that unrun checks
  passed.

## Git

- Commit messages: `type(scope): Summary` with `feat`, `fix`, `test`,
  `refactor`, `docs` or `build`. One logical change per commit.
- Generated match logs are not committed, except the one deliverable log.

<!-- Working principles adapted from forrestchang/andrej-karpathy-skills (MIT). -->
