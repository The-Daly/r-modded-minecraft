# REMMY inspection world

Use a **new** singleplayer Creative Superflat world, structures off, cheats on, Normal difficulty. Run `/remmy_gallery` once and wait for the ready message. The gallery uses the actual town, camp and volcano placement code, rather than approximating buildings with samples. It generates one chunk per server tick. Stop only after the ready message; if interrupted, use a fresh world. Keep ordinary Biomes O' Plenty worlds separate and use `/locate structure rmodded:town`, `rmodded:outpost`, and `rmodded:volcano` there.

| x | z | Exhibit |
|---|---|---|
| 64 | 64 | Orchard |
| 166 | 64 | Timber |
| 268 | 64 | Forge |
| 370 | 64 | Archive |
| 64, 102, 140, 178 | 134 | Four field camp layouts |
| 216 | 134 | Fort |
| 270 | 150 | Headquarters |
| 477 | 64 | Volcano |

Use the ground Y displayed in chat, plus 8 for a Creative aerial view; the volcano starts higher than default Superflat ground. The gallery is a design tool, not a biome-spawning or multiplayer test. Do not use it in an existing world with buildings at these locations. For future iterations create a new gallery from the new build before testing normal generation.

## Legends & Dungeons and casino district

| x | z | Exhibit |
|---|---|---|
| 90 | 540 | Forest temple — Hollow Guardian |
| 235 | 540 | Goblin stronghold — Goblin King |
| 380 | 540 | Desert pyramid — Forgotten Pharaoh |
| 90 | 685 | Ruined castle — Fallen Knight |
| 235 | 685 | Ice palace — Frost Matriarch |
| 380 | 685 | Abandoned mine — Broodmother |
| 90 | 830 | Volcanic fortress — Cinder Titan |
| 235 | 830 | Haunted warship — Drowned Admiral |
| 380 | 830 | Military bunker — Iron Commander |
| 270 | 270 | Remy's Big Slot House |

All use the actual production piece including boss/loot placement (Normal difficulty). The ground-floor exhibits use max(flat ground, min build Y + 16); the stronghold and mine use max(flat ground, min build Y + 24) as their surface, with raised grass pads exposing a cross-section; enter via scaffolding at the shaft head. The haunted warship is in a display-only bounded basin at max(flat ground + 7, min build Y + 8). Casino floor uses max(flat ground, min build Y + 8). Fly in Creative to see raised exhibits. These artificial supports are not natural world generation changes. Manual Minecraft inspection remains outstanding; the gallery is not evidence of natural frequency or multiplayer behavior.

## Laboratory
The laboratory is at x270 z360, entrance floor Y=max(flat ground, min build Y+8). Uses the actual LabSite production piece and its greenhouse, research chests, and anomalies. Enter on Normal difficulty with mob spawning enabled. This location is included alongside the Legends district. No normal biome generation changes from gallery placement.

## Standing requirement
Every new building, dungeon and structure variant must join the gallery via its actual placement code and documented coordinates in the same feature PR. Future structures must add their own exhibits when integrated. Keep normal generation independent.

## Concept A architecture check
New gallery worlds now instantiate the same Concept A pieces as new normal-world starts. Existing saved structure starts keep the previous serialized layout. Inspect each of the nine locations for the new silhouette and details, then walk the original entrance and check boss/loot access. Use a fresh normal Biomes O’ Plenty world to check forest, volcanic, snowy, dry, upland and ocean placement separately; gallery coordinates do not demonstrate biome compatibility.

### Architecture V3 — distinct routes

All nine exhibits above use the current production piece constructors (Architecture=10); the coordinates above replace V3. Create a fresh gallery to see V10. Forest approach curves into a circular shrine, castle has an asymmetric keep, ice palace a crossed cathedral nave, volcanic fortress a tiered forge complex, bunker an L-shaped operations building with service basement, goblin stronghold a winding underground hall, mine a rail junction and brood chamber, pyramid an extended processional approach, and ghost ship separate raised fore/aft deckhouses. The two additional exploration supply chests per dungeon are separate from the existing secret caches. Test normal BoP generation separately; the gallery is not evidence of natural generation compatibility.

### Architecture V4 — larger estates

Each exhibit now has extra wings and four more supply chests. The district uses 145-block center spacing so the expanded pieces do not overlap; the gallery uses solid raised pads for surface sites and a deeper ship basin. Inspect connecting paths, stair landings, side chambers and original boss/cache locations. Natural placement still uses themed biome tags with larger terrain sampling. Use the next validated playtest kit for manual inspection.

### Architecture V5 — environmental storytelling
All nine production dungeon exhibits add a themed roadside or surface landmark with one additional ordinary supply chest. The existing V4 gallery reservations and structure bounds remain unchanged. The hold and mine now show surface expedition scenes as well as their underground routes. See `DUNGEON_SCENERY_V5.md`.

### Architecture V6 — occupied and abandoned interiors
The same nine exhibits now furnish their expanded rooms with unique archives, mess halls, display galleries, foundries, burial chambers, laboratory benches, mining workstations and ship interiors. Existing bounds, boss rooms and gallery coordinates do not change. See `DUNGEON_INTERIORS_V6.md`.

### Architecture V7 — grounded scenery
New starts retain V6 interiors and support V4/V5 landscape ridges, tree roots and pads down to existing solid ground or the saved piece boundary. The haunted warship samples the salvage tender's water depth as well as the main hull. No gallery coordinate changes.

### Named gallery navigation
After the ready message, use `/remmy_gallery visit forest_temple` (Tab suggests all exhibit IDs). Other examples: `goblin_stronghold`, `haunted_warship`, `camp_1`, `hq`, `volcano`, `start`. Visits require a completed singleplayer Superflat gallery and Creative or Spectator. Arrivals are placed above the exhibit so you can fly down and inspect it. The generation command also detects the completion marker at the terrain top, preventing unintended rebuilding.

### Architecture V8 — exterior detailing
All nine production dungeon exhibits use the new building-specific exterior trim, windows, eaves, roof details and lanterns. Gallery coordinates, named visits and structure bounds are unchanged. Create a fresh gallery to see V8.


### Architecture V9 — landmarks and approaches
The nine existing production-piece exhibits now include themed smaller landmarks, weathered paths, terrain dressing and one additional ordinary supply chest each. Their existing reservations and identifiers are unchanged. See `DUNGEON_LANDMARKS_V9.md` for the local (piece-relative) destinations; use a fresh Creative Superflat gallery. Normal biome placement and boss IDs are unchanged.

### Architecture V10 — main silhouettes
Fresh exhibits now include asymmetrical elder foliage, distinctive roof silhouettes, taller spires, volcanic crown, pyramid cap, bunker roof utilities, mine headframe, rocky hold entrance and layered ship rigging. No change to gallery layout or boss rewards. See `DUNGEON_SILHOUETTES_V10.md`.
