# Project REMMY — repository development instructions

Before modifying a file, inspect current branch heads and read [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) and [docs/PROJECT_REMMY.md](docs/PROJECT_REMMY.md). These instructions implement Sam's standing request to route new features to the appropriate development branch automatically.

## Required branch routing
- `main`: stable releases only. Never commit directly, merge or release without Sam's explicit authorization.
- `sam/sailing-v1`: historical integrated backup. Never repurpose, delete, rebase, force-push or commit new development there.
- `develop`: integration and shared development infrastructure. Feature changes enter through reviewed PRs targeting develop, not main.
- `feature/sailing`: ship mechanics, cargo, equipment, ship visuals and related tests.
- `feature/military-factions`: soldiers, patrols, factions, camps, officer encounters, HQs and related tests.
- `feature/modern-weapons`: shared Minecraft arsenal, in-game ammunition, recipes, original assets and related tests.
- `feature/towns-economy`: towns, markets, currency, pepper cultivation/trading/progression and related tests. Coordinate pepper lore with REMMY.
- `feature/worldgen-weather`: biome compatibility, structures, volcanoes, weather and shared spawning integration.
- `feature/remmy-lore`: canon, environmental storytelling and lore/guide integration.
- For a new coherent system without an existing owner (e.g. bosses/dungeons or mutated wildlife), create a descriptive `feature/*` branch from the current develop head before implementing. Do not create a branch just for bookkeeping or blindly duplicate dependent commits.

## Safe procedure
1. Determine the owning feature before editing. Inspect existing branch heads and changes; use the existing owning branch or create one from current develop. Preserve concurrent work. If the owning branch is behind develop, integrate the newest develop safely without rewriting history; resolve conflicts intentionally or report blockers.
2. Keep change sets coherent. For coupled features, coordinate the dependent PRs or use a clearly named cross-feature branch from develop, with dependencies documented. Never scatter partial changes that cannot compile or cherry-pick dependent historical code blindly.
3. Preserve all existing tests, assets, saves, workflows and compatibility. Add tests where appropriate. Validate the exact pushed revision through the resource checks, production build and both server GameTest stages. Never disable tests to get a pass.
4. Open PRs against develop, record actual results and blockers, and keep documentation accurate. Don't claim visual, gameplay or multiplayer compatibility from CI alone. Do not merge main, delete branches, rewrite history or overwrite unrelated work.
5. Keep Sam and Sean informed of exact branch, commit, PR and validation status.

## Required Superflat Gallery coverage
Every new modded building, dungeon, structure and structure variant must be added to the `/remmy_gallery` Creative Superflat inspection world in the same feature PR. Reuse the production placement piece (no lookalike rebuild), reserve nonoverlapping coordinates, and document the exhibit, Y/terrain accommodations and access in `docs/GALLERY.md`. Preserve normal biome/worldgen placement. Include below-ground or water display accommodations for shallow flat presets and tests where appropriate. For separately developed features, coordinate their gallery additions before integration. Do not mark the gallery visually accepted until inspected in Minecraft.
