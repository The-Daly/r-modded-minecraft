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
| 64 | 240 | Forest temple — Hollow Guardian |
| 124 | 240 | Goblin stronghold — Goblin King |
| 184 | 240 | Desert pyramid — Forgotten Pharaoh |
| 64 | 300 | Ruined castle — Fallen Knight |
| 124 | 300 | Ice palace — Frost Matriarch |
| 184 | 300 | Abandoned mine — Broodmother |
| 64 | 360 | Volcanic fortress — Cinder Titan |
| 124 | 360 | Haunted warship — Drowned Admiral |
| 184 | 360 | Military bunker — Iron Commander |
| 270 | 270 | Remy's Big Slot House |

All use the actual production piece including boss/loot placement (Normal difficulty). The ground-floor exhibits use max(flat ground, min build Y + 10); the stronghold and mine use max(flat ground, min build Y + 24) as their surface, with raised grass pads exposing a cross-section; enter via scaffolding at the shaft head. The haunted warship is in a display-only bounded basin at max(flat ground + 4, min build Y + 5). Casino floor uses max(flat ground, min build Y + 8). Fly in Creative to see raised exhibits. These artificial supports are not natural world generation changes. Manual Minecraft inspection remains outstanding; the gallery is not evidence of natural frequency or multiplayer behavior.

## Laboratory
The laboratory is at x270 z360, entrance floor Y=max(flat ground, min build Y+8). Uses the actual LabSite production piece and its greenhouse, research chests, and anomalies. Enter on Normal difficulty with mob spawning enabled. This location is included alongside the Legends district. No normal biome generation changes from gallery placement.

## Standing requirement
Every new building, dungeon and structure variant must join the gallery via its actual placement code and documented coordinates in the same feature PR. Future structures must add their own exhibits when integrated. Keep normal generation independent.

## Concept A architecture check
New gallery worlds now instantiate the same Concept A pieces as new normal-world starts. Existing saved structure starts keep the previous serialized layout. Inspect each of the nine locations for the new silhouette and details, then walk the original entrance and check boss/loot access. Use a fresh normal Biomes O’ Plenty world to check forest, volcanic, snowy, dry, upland and ocean placement separately; gallery coordinates do not demonstrate biome compatibility.

### Architecture V3 — distinct routes

All nine exhibits above use the current production piece constructors (Architecture=3); their locations and bounds remain unchanged. Create a fresh gallery to see V3. Forest approach curves into a circular shrine, castle has an asymmetric keep, ice palace a crossed cathedral nave, volcanic fortress a tiered forge complex, bunker an L-shaped operations building with service basement, goblin stronghold a winding underground hall, mine a rail junction and brood chamber, pyramid an extended processional approach, and ghost ship separate raised fore/aft deckhouses. The two additional exploration supply chests per dungeon are separate from the existing secret caches. Test normal BoP generation separately; the gallery is not evidence of natural generation compatibility.
