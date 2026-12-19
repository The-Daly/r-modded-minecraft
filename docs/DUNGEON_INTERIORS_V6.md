# Architecture V6 — inhabited history

Purpose-built rooms inside V4 expanded districts, following V5 surface scenery. All details are deterministic, local to the saved piece and current chunk. Old serialized starts retain their previous version. No additional loot, entities, bosses or block IDs. No changes to natural placement or gallery reservations.

| Dungeon | Room features |
|---|---|
| Forest | Archive reading desks, upper collection, restoration workshop and plant specimens |
| Castle | Banquet hall, hearth, upstairs study, partitioned barracks and storage |
| Ice | Frost inlays, crystal displays, cloister divider and observation benches |
| Fortress | Forge workstations, raised foundry control table, cooling chamber |
| Pyramid | Offerings, inlays and partitioned secondary burial chamber |
| Bunker | Surface dispatch and medical room, lower research benches, stairwell edge rail |
| Hold | Goblin communal mess, hearth and treasure sorting area |
| Mine | Foreman desk, timber stock, partitioned equipment workshop |
| Ship | Mess table, captain's chart room, cargo details |

Validation: local generated block maps found clear lids and a reachable adjacent square for the 45 existing V4/V5 supply chests; underground surface entry modeled separately. All 36 combinations of nine structures and four rotations matched between whole-piece and reverse-X chunk-by-chunk simulated placement. The simulator ignores true Minecraft block state, fluid ticks, lighting, collision shapes, biome terrain and AI. Existing GameTests now assert one signature interior block per dungeon after start serialization and check V5 supply chest lids. These tests still require the actual server workflow. Inspect actual visuals and natural Biomes O' Plenty worlds before release.
