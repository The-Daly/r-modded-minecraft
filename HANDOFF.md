> Current verified baseline: commit `c7760d7efe5d896c7c597f5a11dcf9d063cc326d`, GitHub Actions run [50326677449](https://github.com/The-Daly/r-modded-minecraft/actions/runs/50326677449): all 32 required GameTests passed and production JAR uploaded. Nine feature categories are tracked. Real two-player and full-modpack verification remain open. See [expedition checklist](docs/EXPEDITION.md) and [development standards](docs/DEVELOPMENT.md).

**Canonical universe:** [Project REMMY](docs/PROJECT_REMMY.md). All future content follows the fictional 2026 setting and progressive integration roadmap; preserve gameplay and existing validation.

# R Modded Extras: handoff notes (paused)

The custom mod for the "R modded Minecraft" pack. It's being made for a 2-player server that runs on the owner's PC.

## Decisions made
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
