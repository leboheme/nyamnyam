# Nyam Nyam — Agent Guidance

## Project Overview

See [README.md](README.md) for the project and build entry points.

## Documentation Ownership

Keep each fact in one source of truth. When a decision changes, update its owner and link to the relevant section from other documents.

| Document | Owns |
| --- | --- |
| [README.md](README.md) | Build, launch and distribution |
| [GAME_DESIGN.md](docs/GAME_DESIGN.md) | Player-facing rules and agreed design |
| [CHARACTERS.md](docs/CHARACTERS.md) | Playable characters, shared stats and character kits |
| [CREATURES.md](docs/CREATURES.md) | Creature families, species behavior and legacy references |
| [ARCHITECTURE.md](docs/ARCHITECTURE.md) | Module boundaries, simulation lifecycle and behavior ownership |
| [REMAKE_DIRECTION.md](docs/REMAKE_DIRECTION.md) | Implemented authoring, content, gameplay integration and input contracts |
| [PROTOTYPE.md](docs/PROTOTYPE.md) | Validation scope, test procedures and evidence |
| [ART_GUIDE.md](docs/ART_GUIDE.md) | Visual scale and art production |
| [IDEAS.md](docs/IDEAS.md) | Uncommitted proposals |
| [LEGACY_GAME_DESIGN.md](docs/LEGACY_GAME_DESIGN.md) | Historical campaign reference |

Distinguish provisional implementation limits from general design rules.

### Where to start

- For gameplay changes, read the relevant design rule and architecture boundary first.
- For rooms, controls or gameplay integration, start with the technical contract. Check the validation guide for existing evidence.
- When creating or editing Aseprite art, follow the [sprite sheet export procedure](README.md#collect-aseprite-sheets) for the editor or CLI, then run `make export-assets`.
- Use the legacy reference for historical behavior on `master`. Verify current behavior against the code on `revamp`.

## User Preferences

- Work on one explicitly requested task at a time.
- Prefer understanding and preserving existing behavior before refactoring.
- For a shared gameplay or AI contract (including terrain queries, actor perception and combat events), name the class and method, say whether it is being added or replaced, and describe the current and proposed inputs, result, rules and affected callers. Obtain explicit agreement on that change before editing it. Approval of creature behavior or terrain precalculation covers only that work.
- An explicitly requested extraction of an existing behavior into a reusable state can proceed directly when it preserves the gameplay and query contracts. Passing the creature's existing tuning into the extracted state is part of that extraction.
- Before editing a creature brain or AI state, identify the existing terrain, perception and movement projection methods needed for the requested behavior. Follow the [AI query boundary](docs/ARCHITECTURE.md#decisión-y-percepción). If an existing query suffices, use it. If one is missing, propose its contract as described above.
- Follow existing Java, LibGDX, and project naming conventions.
- Keep code and identifiers in English.
- Do not create, delete, rename, or rewrite tests unless explicitly asked.
- Do not commit changes without explicit authorization.
- Do not run the application just to inspect logs; ask the user to run it and provide logs when manual runtime verification is needed.
- Do not assume a library, method, asset, or map object exists. Verify it first.
- Avoid speculative abstractions and unused helper methods.
- When adding player-facing text, edit the source bundles in `design/export/data/i18n/`, not their generated copies in `assets/data/i18n/`. Use the existing bundles instead of hardcoded strings; see [runtime assets](README.md#build-runtime-assets).
- The user values the build/learn process; explain important design or architectural choices without overloading the task.

## Build and Verification

Prefer the narrowest relevant compile check after a change. Run the full build when a change crosses modules, affects assets, or changes build configuration.

## High-Level Architecture

Read the [architecture guide](docs/ARCHITECTURE.md) for module boundaries, simulation order and guidance on where to put new behavior.

Use the [actor design criteria](docs/ARCHITECTURE.md#cómo-elegir-dónde-implementar-una-regla) when deciding where a gameplay change belongs.

- Which actor makes the decision, and which component already owns the state?
- Can the factory express a species difference by adding an optional capability?
- Can the receiver interpret the impact directly? Does the caller need a result or just need to notify local components?
- What ordering or coordination across actors requires a shared system?
- What concrete need justifies a new interface, strategy or layer of delegation?
- After a shared contract replacement is approved, which callers need migrating? Does anything still require the old API?

## Level and Asset Authoring

Do not modify `.tmx` files unless the user explicitly requests it.

Follow the [world authoring and compilation contract](docs/REMAKE_DIRECTION.md#catálogos-de-mundo-y-compilación).

## Input and State Changes

See the [input contract](docs/REMAKE_DIRECTION.md#controles-y-consola).

## Change Protocol

1. Read the relevant screen, runtime, actor/component, and authoring code before editing.
2. Identify whether the requested behavior belongs in `GameScreen`, `RunRuntime`, `RoomRuntime`, an actor, a component, or level data.
3. Prefer a data-driven level or enum change when the behavior already has a corresponding content hook.
4. Run `git diff --check` and the narrowest relevant Gradle compile check.
5. Report runtime verification separately when the application was not launched.

For AI changes, review the diff before completion for direct terrain or perception access from brains and states. Check for `RoomPlatformMap`, `TerrainQueries`, `CollisionWorld`, and indirect access through `RuntimeExecutionContext`. Flag existing violations outside the requested change.

## Done Criteria

- The requested behavior is implemented in the existing architectural boundary.
- Existing player-facing rules remain intact unless the task explicitly changes them.
- New user-facing text is localized.
- New assets are loaded by the appropriate `MediaManager` group.
- Tiled map names and properties match the code-side contracts.
- `git diff --check` passes.
- Relevant compilation passes, or any environment/build limitation is clearly reported.
