# REMMY V10 combined playtest candidate

This draft integrates #75 (which already contains #74's shared gallery, Legends bosses, laboratory, quests and wildlife) and #76 (outpost scenery). No changes to main or develop. Only use the kit produced by a successful validation run of this exact combined revision; do not substitute a prior artifact. The kit does not include third-party JARs; follow its installation directions and pinned dependency manifest. Both players must use the same revision and dependency versions.

## First pass: fresh singleplayer gallery
1. Create a new Creative Superflat world, cheats on, structures off, Normal difficulty. Run /remmy_gallery and wait for the completion notice.
2. Use /remmy_gallery visit and Tab completion to see named destinations. Inspect all nine dungeons, four town types, four camps, fort, HQ, volcano, casino and lab. See GALLERY.md.
3. Walk the entrances and routes; inspect roofs, new exterior landmarks, stairs, chests, boss placement, and civilian/soldier visuals. Test laboratory anomaly spawns; report clipping, blocked routes, fluid overflow, or empty rooms.
4. Check first-person poses/ADS and boats on water in a suitable test world.

## Second pass: fresh normal Biomes O' Plenty world
Do not reuse existing generated chunks. Locate the themed adventure structures and inspect placements, vegetation clearance, and terrain transitions. Check ships on water, mob spawning and save/reload.

## Third pass: Essentials multiplayer
Use matching profiles and a disposable world. Check that both players see the same structures/entities and can interact with loot, quests, and merchants. Record screenshots, seed, coordinates and any logs.

Automated validation is not a substitute for these client checks. V9 had a forest temple candidate failure on seed 824913; V10 terrain changes are being tested without weakening that test. No stable release claim.
