# Project REMMY | Sam and Sean’s handoff, December 18, 2026

**Start on upstream develop.** The next milestone is a two-player test of the integrated build. [Playtest instructions](docs/PLAYTEST.md) · [Download kit](https://github.com/The-Daly/r-modded-minecraft/actions/runs/50407698983/artifacts/17275756496) · [Validation #261](https://github.com/The-Daly/r-modded-minecraft/actions/runs/50407698983)

Gameplay checkpoint `fb2bf292fb346b5c35b37eea45f65fb42f1383fe` passed 52/52 required GameTests with companion mods and again with the terrain stack. Both kit staging modes passed on Linux using cached dependencies. Windows downloads, rendering, two-player behavior and the full planned mod list remain unverified.

## Already integrated

| Work | Where to look |
| --- | --- |
| Five pepper crops, Lucky Pepper, four town styles, markets, daily restocking and shared Revival Money | peppers, towns, MarketTests and TownTests |
| Sloop and Galleon, cargo, fittings and recovery, twisters and waterspouts | ships, weather and their tests |
| Seven creatures, volcanoes, Cinderite, habitat tags and structure placement checks | creatures, volcano, towns and military |
| Shared arsenal, nine modern weapons, three ammo tiers, crafting, durability and repair eligibility | guns, ArsenalTests and the Patchouli guide |
| Friendly, toll and hostile squads, camps, forts, saved faction and role data, seven roles, opt-in expanded patrols and officer waves | military, CampTests and PatrolTests |
| 18 two-page journals across six chest types, linked family letters, mutation sightings, confidential accounts and the R-17 mystery | [PR #5](https://github.com/The-Daly/r-modded-minecraft/pull/5), JournalTests and Letters left behind |
| Live arrival test, capacity recheck, saved cooldown and permanent encounter safeguards | [PR #6](https://github.com/The-Daly/r-modded-minecraft/pull/6) |
| Windows staging helper, pinned hashes, three-JAR core and nine-JAR terrain sets | [PR #7](https://github.com/The-Daly/r-modded-minecraft/pull/7), tools/Stage.ps1 |

The 144 commits through `ab2b0af5` are already ancestors of develop. PR #4 is an open historical snapshot targeting main. Leave it and sam/sailing-v1 alone. PRs #5–7 merged into develop. No other open PRs were visible at handoff. Recheck before editing.

## Pick up here

1. Sam and Sean should use the same kit on a disposable save. Try the terrain set first. Check guide delivery, journal page fit and sharing, town paths, trades, patrol behavior, ship cargo after reload, missing textures and server performance. Record build, seed, coordinates, logs and reproduction steps for any failure.
2. Test officer waves separately using the checklist at the end of [DEVELOPMENT](docs/DEVELOPMENT.md). Both switches default off. Verify shared limits, blocked ground, officer defeat and restart persistence before changing defaults.
3. While waiting for playtest feedback, a useful independent task is original artwork for existing modern items. Check current models first. Several reuse provisional art. Coordinate with military before changing shared registration or loadouts.
4. Boss framework and first boss (Dec 19, `feature/legends-dungeons`): `LegendBoss` handles the arena leash and reset, boss bar, phases, saved state and per-player rewards. The Hollow Guardian guards forest temples, with a secret cache under a loose block. The Goblin King (`feature/legends-goblin-king`, stacked) rules an underground stronghold under a scaffold shaft; he takes a quarter damage while his gremlins live. The Forgotten Pharaoh (`feature/legends-pharaoh`, stacked) haunts desert pyramids: Sand Curse, husk servants, and a close-range life drain that rewards guns. The early trio is complete; the intermediate trio has begun with the Fallen Knight (`feature/legends-fallen-knight`, stacked; ruined castles). The Frost Matriarch (`feature/legends-frost-matriarch`, stacked) rules ice palaces; her Ice Lance needs line of sight, so cover dodges it. The Broodmother (`feature/legends-broodmother`, stacked) nests in abandoned mines; her temporary webs clear themselves and her spiderlings heal her. Early and intermediate trios are complete. Known CI flake: structure GameTests place arenas about 200 blocks from the test grid at y 70-100, where they may occasionally overlap other tests (seen once each in `coverandsmoke` and `townplans`, both passing on rerun); a shared far-away test origin would fix it; the advanced trio has begun with the Cinder Titan (`feature/legends-cinder-titan`, stacked; volcanic fortresses in badlands). The Drowned Admiral (`feature/legends-drowned-admiral`, stacked) commands haunted warships in deep ocean; his anchor drags kiting players in. The Iron Commander (`feature/legends-iron-commander`, stacked on the spawn eggs) holds military bunkers with real M249 bursts (cover stops them) and flare-marked artillery. Nine bosses done, all with spawn eggs; the endgame trio (Ancient Colossus, Storm Sovereign, Void Harbinger) remains. Other roadmap work is in PRs #8-#14 and #16-#18.
5. Still planned are the remaining eleven bosses, automation and collectible discs. The journals hint at discoveries. They do not implement those systems.

Follow [AGENTS.md](AGENTS.md) for branch ownership and [PROJECT_REMMY.md](docs/PROJECT_REMMY.md) for canon. Preserve existing IDs, tests, saves and the unresolved seed leak. Update the tracker and this handoff as work lands.

## Historical reference only

Older plans below are preserved for context. Current branch rules and status above take precedence.

- **Minecraft 1.21.1 + NeoForge 21.1.268.** We chose this over 26.3 because most Hexxit-style mods (YUNG's, When Dungeons Arise, Create, Mowzie's Mobs, Iron's Spells) only exist on 1.21.1. That means a **new 1.21.1 NeoForge profile** in CurseForge.
- Build: ModDevGradle `2.0.151`, Java 21, Gradle 8.14. `gradle compileJava` works on the empty scaffold.
- Mod id `rmodded`. Every display name is a placeholder: the players want to name the mobs themselves, so names will live in `assets/rmodded/lang/en_us.json`.

## Done
- Project scaffold (`build.gradle`, `settings.gradle`, `gradle.properties`, `neoforge.mods.toml`).
- `tools/gen_models.py`: one Python spec generates both
  `src/main/java/com/rmodded/client/model/GeneratedLayers.java` and the textures in
  `src/main/resources/assets/rmodded/textures/entity/`. It covers 8 creature models (gremlin, boomling, gnome (forest and magma
  textures), troll, ember wisp, gargoyle, pepper merchant) and 2 ships (sloop, galleon). Re-run it after changing the spec.

## Original design notes (historical; see current status above)
1. **Volcano structure** (custom `Structure` + one `StructurePiece`, generated column by column in `postProcess`).
   - Concave cone 100–130 blocks tall, base radius about 50. The shell is 9 blocks thick at the bottom and 5 at the top. The crater is open.
   - Hollow chamber inside, with a 2-thick spiral ledge up the inner wall (one turn per about 22 blocks of rise).
   - Two entrance tunnels at the base, sloping down to the chamber floor.
   - Lava-lake bowl at the bottom, with an ore-rich floor and lower walls. Ores come from block tags `rmodded:volcano_rare_ores` and
     `rmodded:volcano_common_ores`. Those tags include *optional* `#c:ores/zinc`, `#c:ores/tin` and similar, so other mods' ores spawn there too.
     The mod also adds its own new ore, Cinderite.
   - Magma streaks on the outside, and campfires on hay bales on the crater rim for smoke. No flowing lava outside, so there's no fire spread.
   - Uses structure `spawn_overrides` for volcano mobs. Spawn rule: any light level inside a volcano, normal monster rules elsewhere.
2. **Creatures** (7 hostile or neutral, plus the merchant):
   - Gremlin: fast; can steal a food item, which it drops when killed.
   - Boomling: small explosion that never breaks blocks (`ExplosionInteraction.NONE`).
   - Forest Gnome: neutral, throws pebbles.
   - Magma Gnome: hostile; throws fiery pebbles that ignite entities only, never blocks.
   - Troll: big, slow, heals itself.
   - Ember Wisp: flies, ranged attack.
   - Gargoyle: flies; turns into a statue in daylight.
   Overworld spawns go through NeoForge `add_spawns` biome modifiers.
3. **Ships**: Sloop (extends `Boat`, 3 seats, faster) and Galleon (extends `ChestBoat`, 5 seats, permanent 27-slot hold expandable to 162 slots, needs Cinderite to craft).
   Both get extra forward speed, never break from falling, and take less damage. The renderer uses the same transform as living entities (front is -Z) plus a water-mask patch.
4. **Peppers**: Bell, Jalapeño, Frost, Ghost and Volcano, as 4-stage crops (like beetroot). Each has its own eating effect. Seeds come from grass through a global loot modifier, from mobs, and from the merchant.
5. **Pepper Merchant**: an `AbstractVillager` that doesn't move, standing in a generated booth structure. He buys peppers for **Money (morecreeps:money)** and sells seeds, a Volcano map, ships and other items.
6. **Twisters and waterspouts**: a rare, build-safe entity that spawns in thunderstorms (waterspouts also spawn in rain over water). It's visual particles only and never touches blocks.
   It lifts and spins entities. It gives players Slow Falling. Vanilla boats only get lifted about 2.5 blocks, so they don't break. **Important:** it must apply forces on the *client* for the
   local player and their boat, because those are client-authoritative.
7. A Patchouli guide book (`rmodded:guide`) that every player gets on first join.
8. Data files (lang, models, recipes, loot, tags, biome modifiers, structure and structure_set JSON), plus a config (twister chances).

## Modpack (checked on Modrinth for 1.21.1 NeoForge)
JEI, Jade, AppleSkin, Mouse Tweaks, Sodium, Iris, FerriteCore, ModernFix, EntityCulling, ImmediatelyFast,
Terralith, Tectonic, Biomes O' Plenty, YUNG's API and Better Dungeons/Mineshafts/Strongholds/etc., When Dungeons Arise,
Dungeons and Taverns, Create, Mowzie's Mobs, Artifacts, Iron's Spells, Waystones, Sophisticated Backpacks, Simple Voice Chat,
Weather Storms & Tornadoes (Weather2, configured with block grabbing OFF, player grabbing OFF, rare storms),
Steve's Carts (`creeperhost-presents-steves-carts`), Tropicraft, BiblioCraft Legacy (+ Bibliowoods), Pam's HarvestCraft 2 Trees,
CC: Tweaked (mining turtles), Patchouli, and a quarry mod (`quarry` or `additional-enchanted-miner`, still to choose).
Shaders: Complementary Reimagined (with the low preset), plus MakeUp Ultra Fast as the light option.
More Creeps and Weirdos Revival 1.0.1 beta supports NeoForge 1.21.1. Use morecreeps:money for every pepper trade.

## Original requests from Sam and Sean (historical; partially implemented)
The players are **Sam** and **Sean**.

**Do first when work resumes:** build a page with a progress bar and a *selectable* mod list in three columns:
(1) mods we're building ourselves, (2) recommended mods, (3) an extras list on top of that. Target 80 mods at minimum, 260 at most.

Requests:
- **A guide book for every custom mod.** Easy to follow, shows every recipe, explains what each item does. Patchouli, given on first join.
- **Go beyond what we asked for.** Mash up ideas from community mods, make them unique, and explain everything in game.
- **Towns with NPCs:** traveling merchants, and townsfolk who give quests and can become friends who then help the player.
  Town design should borrow from roleplay and town-structure mods, but stay unique to this pack.
- **A military faction with battleships:** enemy forces and ships you can fight, board, and loot guns from. Look for an existing 1.21.1 mod for this first.
- **Easy-to-use guns.**
- **Team setup:** 6 agents in total, each mod developer paired with an artist (asset) assistant.
- **Don't get stuck on one feature.** Example: get the volcano to a solid version that looks like Hexxit, then move on.

## Project layout (set up for parallel work)
- `src/main/java/com/rmodded/<module>/`: one package per module (`core`, `volcano`, `creatures`, `ships`, `weather`,
  `military`, `peppers`, `towns`, `guide`). Each package has a `XxxModule.init(modBus, container)`, called from `RModded`.
  A module creates its **own** DeferredRegisters. Client code goes in `@EventBusSubscriber(value = Dist.CLIENT)` classes inside the module.
- `src/main/modules/<module>/`: that module's `assets/` and `data/`. The `mergeModuleResources` Gradle task merges them:
  lang keys are merged (a duplicate key is a build error), tag `values` are unioned, and any other file that exists in two modules is a build error.
- `tools/models/<spec>.py`: model specs (`creatures`, `ships`, `npcs`). Run `python3 tools/gen_models.py [spec]` to generate
  `client/model/gen/<Class>.java` and the textures.
- The creative tab automatically lists every `rmodded:` item.
- Verified: `gradle build` passes and the jar contains the merged resources.

## Original team plan (historical)
Three developer + artist pairs, each pair in its own git worktree and branch, merged into `main` by the coordinator:
- **Pair A: Volcanoes & Creatures** (`volcano`, `creatures`, spec `creatures.py`)
- **Pair B: Ships, Weather & Military** (`ships`, `weather`, `military`, spec `ships.py`): ships, twisters and waterspouts, easy guns, an enemy navy with battleships
- **Pair C: Peppers, Towns & Guides** (`peppers`, `towns`, `guide`, spec `npcs.py`): peppers, Money (morecreeps:money), the merchant booth,
  towns with quest and friend NPCs, traveling merchants, and the Patchouli guide for every module
- **Coordinator:** the progress page, the selectable mod list (80–260 mods), merging, and the server pack.
- **User request:** show the progress bars every 2 minutes while work is running.
