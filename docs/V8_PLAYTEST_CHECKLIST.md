# Next REMMY playtest — V8 integration
**Scope:** Sam provisionally approved the V8 candidate artwork on Dec 19. Further weapon art overhaul is deferred; native client appearance and performance are not yet accepted. No release zip yet.

## Build and distribution gate
- Use the exact successful integration CI artifact and its revision, never the older #67 JAR.
- Pair it with the V8 sculpt resource pack from PR #70; enable that resource pack instead of V6. Keep the existing verified 1.21.1/NeoForge manifest, dependencies and profile separate from old saves.
- Use `tools/assemble_v8_playtest.py` in check-only mode first. It checks the artifact revision, required classes, pack format and options; it cannot test the real client.
- Do not merge or package additional unvalidated feature branches blindly.

## Creative superflat, local singleplayer
- Create clean Creative Superflat world with structures off, cheats on, Normal difficulty; run `/remmy_gallery`.
- Inspect randomized town styles, civilian variants, doors/roads, outposts and HQ, volcano entrance/ascent and summit.
- Inspect each V8 item in inventory, first-person and third-person; normal/slim skins, both arms, recoil, sight alignment, see-through scope, switch items. Test knife and smoke/grenades separately.
- Check ship float, mount/dismount and cargo in the gallery water.
- Confirm scientist is less intrusive and no unwanted greeting.
- `/locate structure rmodded:laboratory` belongs in a normal world, not the gallery.

## Normal world, Biomes O' Plenty and Essentials multiplayer
- Sam hosts or Sean hosts with the identical mod/resource pack versions; validate shared client rendering, save/reconnect.
- Explore fresh chunks in several biome types, including forest. Check town clearing/terrain transitions and random layouts.
- Find camps/HQ and volcano, check spawns and loot; confirm utility items are not held simultaneously while idle.
- Find labs; inspect journal loot and entrance; see whether peddlers and vendor requests work, trade currency, check that friendship is per-player. Track mutated wildlife separately from normal Creeps natural spawn counts.
- Sail in open water and with a passenger and save/reload.
- Record screenshots, seed/coordinates, client logs, and bug severity. Do not mark two-player acceptance until both clients have tested.

## Separate work still to integrate
Battleships and separate scope/launcher implementation need ancestry/conflict review. Existing nine Legends dungeons, casino, lab and V8 are integrated in this candidate; no new dungeon redesign until Sam approves concepts. Optional ocean scale tuning and new pepper/seed/ship art are not blockers for this focused test unless Sam chooses to include them. Do not override the new recoil or town gallery code with an older branch.

## Legends gallery review
- In the same `/remmy_gallery` world, visit nine actual dungeon pieces at x64,124,184 and z240,300,360. See docs/GALLERY.md for names and raised entrances. Enter each arena, inspect boss and loot, face/front/back/side, walk/attack and armor clipping; compare against the approved boss art sheet. Use Creative and Normal difficulty. Dungeon redesigns are proposals only until approved.
- Laboratory at x270 z360 and casino at x270 z270. Confirm all exhibits exist without overlaps.
