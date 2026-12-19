# REMMY armory asset inventory

The combined V10 playtest selects **`v8-sculpt/candidate.zip`** as the provisional approved armory resource pack. It is the only armory pack to activate in that exported profile. The models still require in-game visual review.

## Retained build inputs (not installed together)

| Directory | Purpose |
| --- | --- |
| `v7/` | Historical input for the V8 generator and baseline previews. |
| `v8/` | Input for the refinement chain, and comparison renders. |
| `v8-refined/` | Direct input for the current sculpt generator. |
| `v8-sculpt/` | Current selected game asset archive, source scripts and preview/test files. |
| `legends-sculpt/` | Boss art sources and model reference material, separate from the armory. |

These are intentionally outside `src/main` and not packaged in the mod JAR. Do not activate older review archives alongside the selected pack. Preserve the input chain for reproducibility and keep source references and approved previews. Identical resource bytes may serve distinct Minecraft registry IDs; do not delete those files just because their hashes match.

See [V8 sculpt reproduction notes](v8-sculpt/README.md). Review checkpoints are historical and do not override the combined candidate's current approval status; gameplay and multiplayer acceptance remain pending. Git already stores identical file contents as a shared blob.

Cleanup policy: remove confirmed unused scratch outputs, accidental duplicate packaged mods, stale active resource-pack entries, and obsolete generated assets only after checking their references and build dependencies. No history rewrites or deletions of unique work. Keep one selected armory pack per playtest and verify it by checksum.
