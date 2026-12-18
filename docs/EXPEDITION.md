# Volcano expedition

Use the [market setup](MARKET.md) on a new test world. Replace the previous rmodded JAR on both clients and the server. The test build includes the earlier market, Lucky Pepper and guide features.

## Find a volcano

Use a default Overworld with structures enabled. In a disposable world with cheats, run `/locate structure rmodded:volcano`. Structures generate in new chunks. On seed 170126 the vanilla Overworld generator accepted a candidate near X -1192, Z -2136. This is a candidate from the generator test. The actual location can change with terrain and biome mods.

Check both entrances on the east and west sides. Follow the blackstone steps up the inside wall. Look for smoke at the rim and glowing ore in the lower walls and floor. Bring an iron pickaxe or better. Cinderite Ore smelts or blasts into an ingot. Three ingots and two sticks make a diamond-tier pickaxe. The dropped ingot and pickaxe resist fire. The player still needs protection around lava.

## Creature checks

- Use `/summon rmodded:boomling` in a clear test area. Approach in survival and listen for a fuse. Step more than 2.5 blocks away or break line of sight before 1.5 seconds elapse to interrupt it. Check for damage to players and intact blocks. The creature can spawn inside the structure bounds in daylight.
- Use `/summon rmodded:troll` at night. Check the walking animation, melee reach and shared health. A damaged troll recovers one heart every two seconds after a five-second break from attacks by living entities. Burning suppresses recovery.

## Before the first merge

Both players should visit the same newly generated volcano, climb to the rim, trade items and rejoin after a server restart. Verify textures, recipe pages, smoke, creature spawning and animation on both clients. Record each successful feature in docs/progress/status.json. Each row contains the feature name, stage from zero to four, and next check. Run `python tools/progress.py` to regenerate the dashboard. Local live mode uses `python tools/live.py` and http://127.0.0.1:8765/. The standalone HTML checks GitHub main once per minute once this file is published.

## Sailing playtest

Gather wool to unlock the Sloop. Obtain a Sloop to learn the Galleon recipe, which also needs a chest, two Cinderite ingots, wool, planks and a stick. Place each vessel in open water. Sneak and use the Galleon to open its cargo hold.

Check the helm from both clients. Trade driver and passenger roles, cross chunk boundaries and reconnect. Verify that the sails face forward, the deck stays dry, riders have a clear view and the last cargo slot retains its contents. Compare speed with a vanilla boat on the same straight course. Record these results before treating either ship as multiplayer verified.
