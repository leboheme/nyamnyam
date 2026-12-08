# Nyam Nyam — Agent Guidance

## Project Overview

See [README.md](README.md) for the project and build entry points.

## Documentation Ownership

Keep each fact in one source of truth. When a decision changes, update its owner and link to the relevant section from other documents.

| Document | Owns |
| --- | --- |
| [README.md](README.md) | Build, launch and distribution |
| [GAME_DESIGN.md](docs/GAME_DESIGN.md) | Player-facing rules and agreed design |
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
- Use the legacy reference for historical behavior on `master`. Verify current behavior against the code on `revamp`.

## User Preferences

- Work on one explicitly requested task at a time.
- Prefer understanding and preserving existing behavior before refactoring.
- Before adding or changing a shared gameplay or AI API, including internal perception queries, behavior contracts, and combat events, explain its proposed inputs, outputs, and rules to the user and obtain explicit agreement. Do not infer API approval from approval of a creature's behavior or a broader feature.
- Before editing a creature brain or AI state, identify the existing terrain, perception, or motion projection methods it will use. Follow the [AI query boundary](docs/ARCHITECTURE.md#decisión-y-percepción) and propose any missing query for explicit approval. Approval of a terrain precalculation does not approve an AI query that consumes it.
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

Prefer the narrowest relevant compile check after a change. Run the full build when a change crosses modules, affects assets, or changes build configuration.

## High-Level Architecture

Read the [architecture guide](docs/ARCHITECTURE.md) for module boundaries, simulation order and guidance on where to put new behavior.

## Level and Asset Authoring

Do not modify `.tmx` files unless the user explicitly requests it.

Follow the [world authoring and compilation contract](docs/REMAKE_DIRECTION.md#catálogos-de-mundo-y-compilación).

## Input and State Changes

See the [input contract](docs/REMAKE_DIRECTION.md#controles-y-consola).

## Change Protocol

1. Read the relevant screen, runtime, actor/component, and authoring code before editing.
2. Identify whether the requested behavior belongs in `GameScreen`, `RunRuntime`, `AreaRuntime`, an actor, a component, or level data.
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
