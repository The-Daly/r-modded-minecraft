# Development standards and roadmap

Updated December 18, 2026. R Modded Extras targets Minecraft 1.21.1, NeoForge 21.1.268 and Java 21 for Sam and Sean's two-player Hexxit-style pack.

## Verified baseline
Commit c7760d7efe5d896c7c597f5a11dcf9d063cc326d passed all 32 required server GameTests, resource checks and production packaging in [run 50326677449](https://github.com/The-Daly/r-modded-minecraft/actions/runs/50326677449). This is not evidence of full-pack compatibility or client playtesting. Keep PR #4 open until acceptance criteria are satisfied.

## Permanent design requirements
- One interconnected survival world: integrate exploration, resources, economy, factions and progression.
- Use original custom assets and equipment for military units; avoid vanilla weapon substitutes.
- Preserve shared Revival Money economy, existing recipes, saved inventories and world data.
- Document every mechanic and recipe in the Patchouli guide.
- Prefer configurable spawn rates, balanced rewards, server-authoritative state and bounded entity counts.
- Maintain dedicated-server safety and two-player synchronization.
- Keep automated tests enabled; package production JAR before adding test sources.

## Cross-mod world integration (planned, not implemented)
Biomes O' Plenty 21.1.0.14, Terralith and Tectonic are in the pack manifest. Audit all biome selectors and terrain checks. Prefer shared biome tags with optional mod-specific entries and safe vanilla fallbacks. Verify towns, camps, forts, volcanoes, creatures, vegetation, patrols, weather and future merchants/battleships in suitable modded habitats. Avoid blanket spawning in unsuitable dimensions or terrain. Check structure spacing, slopes, water depth, navigation and overlap with third-party structures. Test fresh chunks across multiple seeds with pinned companion mods and the full worldgen stack. Existing chunks should not be silently regenerated.

## Next work
1. Audit and implement cross-mod world generation compatibility.
2. Recover and verify the modern in-game weapons expansion from the other development workspace; keep it in the shared Guns module, with distinct ammunition categories, original assets, survival recipes and NPC integration. No completed modern expansion is verified on this branch yet.
3. Expand military equipment and camps, then boardable battleships.
4. Traveling merchants with routes and stock, per-player quests and persistent friendship/reputation with NPC helpers.
5. Balance loot, economy, crafting, combat and spawn rates; check Weather2 interaction.
6. Finish guide coverage, visuals and full-pack performance checks.
7. Two-player acceptance and release.

## Release gates
- Successful CI for the exact candidate revision, with no disabled tests.
- Fresh-seed generation checks with vanilla and modded biomes.
- Identical pinned client/server mod versions; separate client-only dependencies.
- Two-player checks for visuals, controls, cargo, trading, combat, navigation and reconnects.
- Backups, restart persistence, migration and rollback checks on disposable copies.
- No known critical duplication, data loss or world corruption issues.
- Publish exact revision, artifact and test results; merge only after review.

See [EXPEDITION.md](EXPEDITION.md), [MARKET.md](MARKET.md) and [progress/status.json](progress/status.json) for detailed checks.
