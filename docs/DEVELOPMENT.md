# Development standards and roadmap

**Canonical universe:** [Project REMMY](PROJECT_REMMY.md). All future content follows the fictional 2026 setting and progressive integration roadmap; preserve gameplay and existing validation.

Updated December 18, 2026. R Modded Extras targets Minecraft 1.21.1, NeoForge 21.1.268 and Java 21 for Sam and Sean's two-player Hexxit-style pack.

## Branch organization — December 18, 2026

- `main`: stable releases only, after exact-revision CI and two-player acceptance. Do not merge without Sam's approval.
- `develop`: integrated development baseline at the validated `ab2b0af5ad9ca99086eee7a55eba3e0c61af2a5f` (all 144 PR #4 commits preserved). Push and PR validation runs [233](https://github.com/The-Daly/r-modded-minecraft/actions/runs/50402632969) and [234](https://github.com/The-Daly/r-modded-minecraft/actions/runs/50402639020) each passed 50/50 required GameTests with companion mods and 50/50 with the world generation stack.
- `sam/sailing-v1`: preserved historical integration snapshot; PR #4 remains open and unmerged for reference. Do not continue general development there.
- Future work branches from current `develop`, uses narrowly scoped commits and PRs targeting `develop`, and passes the same resource, build and both GameTest stages. Synchronize with develop before integrating; do not merge separate feature branches directly into main.

### Ownership and dependency audit
The 144 commits form a linear chain from main; these are integrated history, not safely separable feature-only branches. No cherry-picks, rebases or removals are needed. Feature branches start from the same combined baseline and should diverge only through new work.

| Branch | Ownership / shared dependencies |
| --- | --- |
| `feature/sailing` | Ships, cargo, equipment, controls, ship assets and ShipTests; coordinate guide and storms. |
| `feature/military-factions` | Patrols, camps, role profiles, saved encounter and officer waves, military assets and tests; coordinate with Guns, shared currency and biome tags. |
| `feature/modern-weapons` | Shared Arsenal, in-game ammunition, assets, recipes and ArsenalTests; coordinate changes with MilitaryModule registration, Marine AI, FactionEquipment and MilitaryClient. |
| `feature/towns-economy` | Towns, markets, pepper trading, Revival Money, MarketTests and TownTests. |
| `feature/worldgen-weather` | Shared biome integration, placement, volcanoes, creature habitats and storms; coordinate with owners of affected structures and ships. |
| `feature/remmy-lore` | Canonical lore, guide integration and conceptual roadmap; coordinate gameplay changes with corresponding owners. |

Create boss/dungeon, mutated-wildlife and other branches when implementation begins. Shared registration, guides, progress tracker, validation configuration and save formats require cross-feature review. Compatibility and visual acceptance remain open. Keep all existing tests and workflow stages; branch-trigger expansions are additive only.

## Verified baseline

See [the current handoff](../HANDOFF.md) for build #261, playtest scope and remaining work. Earlier checkpoints below are historical.

## Permanent design requirements
- One interconnected survival world: integrate exploration, resources, economy, factions and progression.
- Use original custom assets and equipment for military units; avoid vanilla weapon substitutes.
- Preserve shared Revival Money economy, existing recipes, saved inventories and world data.
- Document every mechanic and recipe in the Patchouli guide.
- Prefer configurable spawn rates, balanced rewards, server-authoritative state and bounded entity counts.
- Maintain dedicated-server safety and two-player synchronization.
- Keep automated tests enabled; package production JAR before adding test sources.

## Cross-mod world integration (partially tested)
Biomes O' Plenty 21.1.0.14, Terralith and Tectonic are in the pack manifest. Audit all biome selectors and terrain checks. Prefer shared biome tags with optional mod-specific entries and safe vanilla fallbacks. Verify towns, camps, forts, volcanoes, creatures, vegetation, patrols, weather and future merchants/battleships in suitable modded habitats. Avoid blanket spawning in unsuitable dimensions or terrain. Check structure spacing, slopes, water depth, navigation and overlap with third-party structures. Test fresh chunks across multiple seeds with pinned companion mods and the full worldgen stack. Existing chunks should not be silently regenerated.

## Next work

Follow [the playtest guide](PLAYTEST.md) and [current priorities](../HANDOFF.md). The modern arsenal and patrol waves have landed. Earlier design sections describe original scope and may include completed steps.

## Release gates
- Successful CI for the exact candidate revision, with no disabled tests.
- Fresh-seed generation checks with vanilla and modded biomes.
- Identical pinned client/server mod versions; separate client-only dependencies.
- Two-player checks for visuals, controls, cargo, trading, combat, navigation and reconnects.
- Backups, restart persistence, migration and rollback checks on disposable copies.
- No known critical duplication, data loss or world corruption issues.
- Publish exact revision, artifact and test results; merge only after review.

See [EXPEDITION.md](EXPEDITION.md), [MARKET.md](MARKET.md) and [progress/status.json](progress/status.json) for detailed checks.


## Approved direction for expanded Guns module (Dec 18)
All values below concern Minecraft gameplay only. Starting damage targets before armor: light 2 HP (1 heart), medium 3 HP (1.5 hearts), heavy 6 HP (3 hearts). Scale crafting resource costs upward and batch yields downward by tier. Proposed batch sizes: 16 light, 12 medium, 8 heavy; tune in survival. Weapon-specific fire rate, accuracy, range and cooldown must balance sustained damage. Military drops and Revival Money merchants should supply appropriate ammunition. Preserve original assets and shared Guns module integration. Requested arsenal: M14, AK47, M16, Glock, Desert Eagle, UMP45, AK74U, M249, M60 and RPG; distinct in-game HE and incendiary rocket effects.

Weapons should be long-lived, not disposable. Proposed durability targets in shots: pistols 3000, SMGs 5000, assault rifles 6000, marksman rifles 4000, heavy machine guns 10000, launchers 500. These are provisional; verify repair costs, anvil repairs, Mending and Unbreaking compatibility. Ammo should be the main recurring expense.

## Industrial progression and CC: Tweaked (planned)
Provide sustainable Minecraft gunpowder supply through existing mob farms, military loot and merchants, then fictional in-game crafting or processing and bulk production. Explore Create automation, conveyors, ammunition crafting and sorted storage. Avoid unnecessary grinding; balance throughput and resource costs.

At the CC: Tweaked integration milestone, remind Sam about the centralized turtle command center for Sam and Sean. Plan a simple Lua menu to dispatch mining turtles, assign jobs, monitor fuel/inventory/progress, return and unload, recall units, and manage farms. Explore monitoring Create factory inventory and production. Verify turtles can harvest custom peppers and mine Cinderite, respect tool requirements, and recover safely after chunk unloads or restarts. CC: Tweaked is listed in pack planning; actual installation and compatibility remain unverified.

These additions are design notes only, not implemented features. Preserve the existing CI workflow and do not mark them validated until tested.

## Collectible music discs (planned)
Add configurable custom jukebox songs with original disc artwork, licensed or user-owned OGG audio, six rarity tiers, cross-mod chest loot, record merchants using Revival Money, collection tracking and optional display/achievement rewards. Proposed conditional rarity weights: common 45%, uncommon 30%, rare 15%, epic 8%, legendary 1.9%, mythic 0.1%; tune separately from chest drop probability. Start with 30–50 tracks if rights and assets permit. Test client resource synchronization, jukebox playback and loot compatibility. No implementation yet.

## Modern arsenal implementation checkpoint — 2026-12-18

- Initial modern item registration, tiered ammo, durability and shared cooldowns validated at c51d8145: run 50365588884 passed 33/33 required GameTests in each of the companion and worldgen-stack stages.
- Nine modern weapon recipes, three ammunition recipes, guide coverage and recipe unlocks are present; run 50366025148 at 5735a175 succeeded.
- Light rounds use an additional paper ingredient to distinguish their recipe from legacy Fleet Rounds. Weapon crafting costs are provisional game balance choices.
- Models currently reuse existing custom artwork; unique assets remain outstanding.
- Iron anvil repair eligibility and expanded recipe-output checks are committed through 504c15bb; CI passed in #261. Actual anvil interaction and multiplayer behavior remain unverified.
- Remaining work: unique artwork, launcher gameplay, NPC integration, industrial automation, full-pack and manual playtesting. Do not merge main without approval.

## Planned Minecraft precision-rifle expansion

Sam requested AS50, .308 sniper and .338 Lapua Magnum AWP-style items, all using the existing heavy ammunition tier. Give each original custom assets, distinct handling, scoped views and fictional Minecraft projectile gravity with reticle markings calibrated solely to game physics. No real-world ballistic calibration.

Requested mob-only headshot rule: a valid headshot against a full-health ordinary mob leaves it at half a heart (1 HP); an already injured ordinary mob is defeated. Body shots retain the heavy-ammo baseline. Proposed safeguards pending approval: exclude bosses and players from this special rule, preserve server-side hit validation and friendly faction protections, and test armor interactions. These are design requirements, not implemented features.

## Proposed Minecraft sniper expansion

User-approved concept: AS50, .308 precision rifle and .338 Lapua Magnum AWP-style rifle, using the existing heavy ammunition tier. Distinct custom assets and scoped views with fictional Minecraft projectile gravity and matching game-only reticle markings. No real-world ballistic calibration.

PvE balance rule: a qualifying in-game headshot on a full-health ordinary mob leaves 1 HP (half a heart); an already injured ordinary mob is defeated. Boss mobs are exempt from this special rule and use ordinary balanced damage. Player targets are also excluded from the special PvE rule. Boss classification should support modded bosses and configurable exclusions. Exact scope handling, boss exclusions and interactions with armor and damage immunity require design and tests. Planned only; not implemented.

### Cross-mod boss protection (required)

The sniper PvE finishing rule must exclude bosses from all installed mods, including future additions. Use a shared configurable entity-type protection tag, optional mod-specific entries and supported boss metadata where available. Audit the pinned modpack entity registries and explicitly cover bosses and multipart boss entities; do not rely on maximum health or display names alone. Unclassified entities from unfamiliar mods should default to ordinary damage until reviewed. Test vanilla bosses, representative installed mod bosses, multipart targets, ordinary mobs at full and reduced health, and absent optional mods. Keep the protection list data-driven and document overrides. This is a release requirement, not an implemented guarantee.

## Military visual direction and faction architecture

User supplied visual references for AS50 (black), AWP-style .338 (olive), .308 hunting-style rifle (gray), AK47 (wood/dark metal), UMP45 (charcoal), M14 (dark wood), RPG (brown/olive), M249 (dark gray/camouflage pouch), M60 (black/gray), and modern woodland camouflage uniforms. Create original stylized Minecraft game assets, not copied photographs or functional mechanical models. Distinct silhouettes, inventory icons and held models; wearable player uniforms with helmets, eyewear, vests, pouches, boots and faction patches. First visual faction: Americans. Keep faction identity independent of existing friendly/hostile/neutral dispositions; preserve existing save IDs and behavior. Future factions may define their own palettes, equipment, flags and bases. Shared arsenal remains independent of faction. Planned art and architecture, not implemented.

## Legends & Dungeons (approved design and current draft)

At least 12 original bosses with dedicated naturally generated buildings and tailored arenas, grouped by proposed difficulty:
- Early: Hollow Guardian (forest temple), Goblin King (underground stronghold), Forgotten Pharaoh (desert pyramid).
- Intermediate: Fallen Knight (ruined castle), Frost Matriarch (ice palace), Broodmother (abandoned mine).
- Advanced: Cinder Titan (volcanic fortress), Drowned Admiral (haunted warship), Iron Commander (military bunker).
- Endgame: Ancient Colossus (mechanical city), Storm Sovereign (sky temple), Void Harbinger (sealed sanctuary).

Original models, distinct telegraphed abilities and phases, randomized layouts and secret caches, signature rewards and trophies, merchant dungeon maps, guide unlocks, rare music discs. Optional cross-mod loot pools (Artifacts, Iron's Spells, Create and other installed mods after registry audit), shared Revival Money caches, no mandatory external dependencies or repeatable vault exploits. Proposed total currency ranges per dungeon: 5–15, 15–35, 35–70, 70–120 by tier, subject to economy testing. Suitable vanilla and modded biomes, terrain and overlap checks, solo/two-player balance, persistent encounter state, all bosses and multipart entities protected from sniper PvE finishing rule. Build reusable framework first, then batches of three; no mandatory linear progression. These are design targets, not a blanket implementation claim.

### Architecture progress — Dec 19, 2026

- [x] Nine original production dungeon pieces and matching Superflat gallery exhibits (first nine bosses above); draft [PR #75](https://github.com/The-Daly/r-modded-minecraft/pull/75).
- [x] V4 large estate layouts, upper/lower routes, and 36 extra ordinary supply chests.
- [x] V5 themed exterior scenes and nine additional supply chests; 45 outer rewards total.
- [x] V6 furnished interiors and partitioned rooms, with a distinct motif per dungeon.
- [x] V7 grounded custom ridges, tree roots and platform supports plus salvage-tender depth sampling.
- [x] Architecture V8 building-specific facade, cornice, glazing, roof and exterior trim details for the nine estates. Not the weapon overhaul V8.
- [x] Architecture V9 roadside landmarks, landscape dressing and nine additional supply chests in unused estate space.
- [x] Named Creative/Spectator gallery navigation (23 destinations), with completion marker protection.
- [x] Local simplified block-layout checks: 54 approachable outer supply chests, 36 structure/rotation chunk-placement comparisons. Not real Minecraft collision/fluid testing.
- [x] Architecture V10 main-building silhouette refinements and terrain-aware temple candidate adjustment; local outer chest and chunk layouts still pass.
- [ ] Exact final revision: production compile, server GameTests and worldgen stack. V9 production compile passed; 106/107 server tests passed, forest temple candidate discovery failed on seed 824913. V10 correction and fixture assertions awaiting CI.
- [ ] In-game screenshot review, real terrain / BoP natural generation, lighting, stairs, boss encounter pacing, two-player saves and loot balance.
- [ ] Endgame boss concepts, quest progression, and remaining economy/reward integration.

Military outpost scenery is independently tracked in [PR #76](https://github.com/The-Daly/r-modded-minecraft/pull/76), which passed its full workflow. Keep it separate from HQ development until coordinated integration. Neither PR is a released playtest. See `DUNGEON_SCENERY_V5.md`, `DUNGEON_INTERIORS_V6.md`, `DUNGEON_TERRAIN_V7.md`, `DUNGEON_LANDMARKS_V9.md`, `DUNGEON_SILHOUETTES_V10.md` and `GALLERY.md`.

## Army-scale encounters (approved direction)

Military encounters should feel like organized Minecraft armies. Proposed initial populations: recon 4–6, army patrol 8–12, camp 10–16, fort 20–30, headquarters 30–40, configurable and subject to server performance and solo/two-player balance. Hostile encounter officers may summon bounded reinforcement waves while alive; defeating the commanding officer stops future waves. Use persistent encounter IDs, finite reinforcement budgets, cooldowns, loaded-area and population caps, no spawning inside player bases, no duplicate rewards or infinite farming, and no respawn on reload. Friendly and toll patrol behavior remains intact. Test officer defeat, reload, caps, peaceful mode and multiplayer before activation. Planned, not implemented.

### Military headquarters landmark

Rare large original Minecraft compound with distinctive silhouette, command building, barracks, watchtowers, armory, vehicle-themed decorative yard, communications tower, underground supply vault and faction banners. Treat as a late-game expedition with officer-controlled bounded encounter waves, readable game objectives, optional cross-mod loot and Revival Money, unique trophy and guide entry. Preserve terrain compatibility, structure spacing, persistent completion and multiplayer reward integrity. Architecture and encounter balance require visual and gameplay testing. Planned only.

### Optional roaming patrol officers

Not every roaming patrol has an officer. Officer presence should visibly signal a more challenging Minecraft encounter. Ordinary patrols can roam without officers; officer-led patrols are a distinct, less common variant with bounded reinforcement eligibility. Preserve friendly and toll behavior, and make officer probability configurable independently of population. Fixed headquarters may require officers. Planned only; supersedes any earlier mandatory patrol officer composition.

## Project REMMY command patrol playtest

Use a disposable Overworld save. Enable both `expandedPatrols` and `reinforcementsEnabled` for newly generated hostile command patrols. Both default off. Keep normal mob and patrol spawning enabled.

1. Compare a regular patrol, a toll squad and a hostile officer squad. Only the hostile officer with a visible eligible target should summon help. Blind the officer or break sight to interrupt calls.
2. Sam and Sean engage from opposite sides. Check for a shared allowance of eight arrivals, up to four per call and at least 600 ticks between successful calls. The first call can occur immediately on a 40-tick AI check.
3. Check the 64-block local box radius and cap of 24 living soldiers including stationed units. Block available ground or crowd the area. Failed placements should cost nothing. New arrivals must stay at least 24 blocks from both players.
4. Reload during cooldown. Confirm the remaining allowance and timer persist. Defeat the officer and verify calls stop while existing troops remain until their normal departure. Check that permanent HQ records survive roaming cleanup.
5. Restore both defaults. Verify legacy patrols, shared tolls and marching still work.
