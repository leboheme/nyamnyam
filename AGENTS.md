# Nyam Nyam — Agent Guidance

## Project Overview

Nyam Nyam is a LibGDX Java game with desktop and HTML targets. The game uses an actor and component runtime. See the [migration history](docs/JSON_RUNTIME_MIGRATION.md#referencia-historica) for the original campaign.

The player-facing design reference is [`docs/GAME_DESIGN.md`](docs/GAME_DESIGN.md).

## Documentation Ownership

Keep each fact in one source of truth and link to it from other documents instead of copying it. Use `docs/GAME_DESIGN.md` for design decisions, `docs/PROTOTYPE.md` for current scope and validation, and `docs/REMAKE_DIRECTION.md` for the implemented authoring/runtime contract. When a decision changes, update its owner and replace conflicting or duplicated descriptions elsewhere with a reference. Distinguish provisional implementation limits from general design rules.

## User Preferences

- Work on one explicitly requested task at a time.
- Prefer understanding and preserving existing behavior before refactoring.
- Prefer composition and small behavior strategies over inheritance for gameplay. Give each species its own decisions and compose capabilities that another species can actually reuse. When changing an existing hierarchy, assess whether its shared behavior is a real capability; avoid adding unused abstractions.
- Keep gameplay in the actor runtime. Read [JSON_RUNTIME_MIGRATION.md](docs/JSON_RUNTIME_MIGRATION.md) for the migration history and [REMAKE_DIRECTION.md](docs/REMAKE_DIRECTION.md) for the authoring and runtime contract.
- Before adding or changing a shared gameplay or AI API, including internal perception queries, behavior contracts, and combat events, explain its proposed inputs, outputs, and rules to the user and obtain explicit agreement. Do not infer API approval from approval of a creature's behavior or a broader feature.
- Follow existing Java, LibGDX, and project naming conventions.
- Keep code and identifiers in English.
- Do not create, delete, rename, or rewrite tests unless explicitly asked.
- Do not commit changes without explicit authorization.
- Do not run the application just to inspect logs; ask the user to run it and provide logs when manual runtime verification is needed.
- Do not assume a library, method, asset, or map object exists. Verify it first.
- Avoid speculative abstractions and unused helper methods.
- When adding player-facing text, use the existing i18n property bundles instead of hardcoded strings.
- The user values the build/learn process; explain important design or architectural choices without overloading the task.

## Build and Verification

Useful commands:

```bash
./gradlew core:compileJava
./gradlew build
```

The project uses Java 17 and LibGDX. The desktop launcher is under `desktop/`; the shared game logic is under `core/`; the browser target is under `html/`.

Prefer the narrowest relevant compile check after a change. Run the full build when a change crosses modules, affects assets, or changes build configuration.

## High-Level Architecture

### Application and screens

- `CoreGame` is the LibGDX application entry point.
- `ScreenManager` changes between splash, loading, intro, menu, help, store, game, and end screens.
- `AbstractScreen` provides shared screen and asset-lifecycle behavior.
- `MediaManager` owns per-screen asset loading, unloading, music, sounds, fonts, and texture atlases.
- `ActivityEngine` and `ActivityManager` isolate platform services such as ads, analytics, rewarded video, and rating prompts.

### Gameplay runtime

- `GameScreen` coordinates input, HUD, pause, defeat and room transitions.
- `RunRuntime` coordinates camera, rendering, input and area simulation.
- `AreaRuntime` simulates an area. Actors and their components own gameplay behavior.
- `RunState` owns run health and floors. `GameStatus` carries screen state and profile data used by the menu and store.

Keep platform-independent gameplay in `core`. Actors communicate gameplay outcomes through the runtime. Screen navigation belongs to the screen layer.

## Level and Asset Authoring

Edit Tiled maps under `art_files/stages/rooms/world_01/` and run `make compile-room` to produce the world assets. See the [authoring contract](docs/REMAKE_DIRECTION.md) for layers, materials, dimensions and validation.

Texture atlases, fonts, and sounds are grouped by screen under `assets/data/`. Add new assets to the relevant `MediaManager` group and ensure they are unloaded with that screen.

## Input and State Changes

`RunRuntime` consumes gameplay input from the keyboard and `GamePad`. Keep held actions distinct from one-shot menu actions. Use `GameStatus.setGameState()` for play, pause and defeat transitions.

## Change Protocol

1. Read the relevant screen, runtime, actor/component, and authoring code before editing.
2. Identify whether the requested behavior belongs in `GameScreen`, `RunRuntime`, `AreaRuntime`, an actor, a component, or level data.
3. Prefer a data-driven level or enum change when the behavior already has a corresponding content hook.
4. Run `git diff --check` and the narrowest relevant Gradle compile check.
5. Report runtime verification separately when the application was not launched.

## Done Criteria

- The requested behavior is implemented in the existing architectural boundary.
- Existing player-facing rules remain intact unless the task explicitly changes them.
- New user-facing text is localized.
- New assets are loaded by the appropriate `MediaManager` group.
- Tiled map names and properties match the code-side contracts.
- `git diff --check` passes.
- Relevant compilation passes, or any environment/build limitation is clearly reported.
