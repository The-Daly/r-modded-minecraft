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

## Ship equipment

Hold Shift and right-click the hull with a chest. A Sloop takes two chests (54 slots). A Galleon starts with one permanent hold and takes five more (162 slots). Filled slots slow forward travel.

Stand beside the ship. Right-click a chest empty-handed, or Shift-use a stick on the hull to cycle through installed gear. Shift-use an empty hand to operate your selection. Shift-use an axe to recover it. Empty and close chests first.

Shift-use a crafting table or furnace to install it. Select it like a chest. Furnace progress saves with the ship. Empty it and let the fuel burn out before removal. A lantern gives riders night vision after dark.

Fit a banner to fly your colors. An iron block halves incoming hull damage again. Install a fishing rod for a one-in-four chance of extra cod when fishing aboard.

Fit a dispenser as a forward cannon. Shift-use gunpowder with an iron nugget in inventory. It fires straight ahead up to 32 blocks, hits one non-player creature and reloads in four seconds. Keep pets clear.

Fit a cartography table. Shift-use an empty map to chart nearby buried treasure once per minute in the Overworld. Failed searches keep the map.

Fit a bed. At night, all non-spectator players in the Overworld must gather by the ship and use its selected bed within 15 seconds to skip to dawn. This leaves your respawn point alone.

## Storm playtest

In a separate test world, summon `rmodded:twister` on flat ground or `rmodded:waterspout` above open water. Check both clients for a rotating funnel, 30-second lifetime, roof protection and Slow Falling. Compare a vanilla boat with both sailing ships. Swap drivers and verify that passengers stay seated, the boat rises no more than about 2.5 blocks, and cargo survives. Compare nearby blocks before and after.

Natural rolls happen once per minute per non-spectator in the rainy Overworld, sampling a loaded column 36 blocks away. Thunder is required over land. Eligible columns have a 2.5% land or 3.5% water chance by default. Set either chance to zero in rmodded-weather-server.toml to disable that type. Nearby funnels suppress additional spawns. Storms stay in place and expire when unloaded.

## Field guide release check

Run `python tools/check_guide.py` after adding any recipe. Each new mechanic needs a guide entry covering inputs, actions, limits and recovery. Use Patchouli key references for remappable controls. Open Controls and survival on both clients, rebind Use on one client and compare. Inspect the last lines of each page, both seed recipes per crop, furnace and blasting outputs, and all ship fittings.

## Towns and salvage

Use a fresh area of the Overworld. Look for gentle ground in plains, sunflower plains, snowy plains, savanna, meadow, forest, birch forest or taiga. In a test world use `/locate structure rmodded:town`. Generation samples a candidate per 28-chunk region, excludes nearby vanilla village starts and rejects steep or submerged sites. The percentages below apply after site selection. Existing chunks keep their terrain.

| Town | Share | Landmark | Supply chests | Bonus per chest |
|---|---:|---|---:|---:|
| Orchard Market | 45% | Striped canopy, wheat or carrots | 1 | 8% |
| Timber Camp | 35% | Fire circle and spruce yard | 1 | 12% |
| Cinder Foundry | 15% | Paired smokestacks and anvil | 2 | 35% |
| Verdigris Archive | 5% | Copper pavilion and enchanting table | 2 | 55% |

Each bonus adds one diamond, golden apple or saddle with equal odds. Check that both players see the same contents after opening a chest and reconnecting. Confirm that the residents can leave their buildings, the doors open onto paths and local supplies fit the town. Inspect the outer edges for abrupt terrain, trees or clashes with other mods. These are vanilla villagers with local professions. Quests and friendship are separate milestones.

## Military patrols

In a backed-up test world, use two survival clients on a town street or an open plain. The Overworld checks once per minute per area (14% in a town, 8% outside by default). Change either probability or the toll in `rmodded-military-server.toml`. Peaceful difficulty, disabled mob spawning or disabled patrol spawning prevents new patrols. A squad needs loaded, dry ground and clear space at least 24 blocks from players. Squads leave at their destination or after five minutes.

- Teal Harbor Watch greet you. Red Fleet attack visible players within 24 blocks (36 for snipers). Gold Caps give 15 seconds to pay when they see you inside 12 blocks. A missed deadline applies for that patrol, so keep your distance afterward.
- Stand within 16 blocks of each other. After the demand, use a main-hand stack of at least three Revival Money (default) on one marine. Verify the price comes out once, both players receive confirmation, and the second player can use another marine without paying again.
- Split up and reconnect before the same squad leaves. Verify safe passage still holds. A new squad makes its own demand. Check that attacking a guard breaks protection for the attacker alone.
- Verify that uniforms render, squads navigate real town stalls, traders stay safe and there is no extra charge when both clients interact at once.

## Marine uniforms and military camps

Check newly generated plains, dry inland flats, woodland edges and taiga. In a test world use `/locate structure rmodded:outpost` for either size. A candidate rolls a fort one time in eight before terrain checks. Forts need twice the width of flat ground and can be rarer in practice. Use non-Peaceful difficulty with mob spawning enabled when exploring new chunks for guards.

- Compare a patrol from the front, side and back. Its members cycle through four uniforms. Check straps, pouches, rolled bedding, hat brims and matching helmet and badge colors on both clients.
- Check that guards return to their posts after combat and survive unloading. Teal uses muskets, red has snipers and blunderbusses, and gold fields flintlocks. Red and gold units have a 12% base main-hand drop chance. Uniform accessories are cosmetic.
- Small sites have two tents, two sentries, a faction flag and one supply chest. Red Fleet forts have a gate, four towers, seven sentries, three supplies and two armory caches. Each armory cache rolls an enchanted armor item, a custom gun, ammunition, throwables and valuables. Test chest access and reloads with both players.

## Guns and field gear

The guns module ships inside the R Modded jar. Pick up iron to unlock all eleven recipes. The Guns and field gear chapter shows each grid. One coal, one iron ingot and one gunpowder make twelve shared Fleet Rounds. Keep them in the main inventory or hotbar. Each Use fires once, with a cooldown shared across guns. Check the Harrier pistol and Sentinel rifle from both players' perspectives. Compare a dropped weapon to its crafted equivalent and check smoke, civilian cover, shared passage and block preservation in a test world.
