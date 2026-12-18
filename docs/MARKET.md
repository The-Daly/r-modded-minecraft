# Sam and Sean's market test

Use a fresh test profile on both clients and a backed-up test server with Minecraft 1.21.1 and NeoForge 21.1.268. Replace the old rmodded JAR, keeping just one copy. Install these companion mods on all three instances.

- [More Creeps and Weirdos Revival 1.0.1 beta](https://www.curseforge.com/minecraft/mc-mods/more-creeps-and-weirdos-revival/files/7326453) supplies the item morecreeps:money. Without it, the pepper offers are skipped. Keep it installed once traders have saved offers.
- [Patchouli](https://modrinth.com/mod/patchouli) 1.21.1-93-NEOFORGE supplies the field guide. With a full inventory, make room and reconnect to receive it.

## Farm and trade

Each pepper restores 5 hunger points and 6 saturation, the same as bread. Normal healing follows Minecraft's hunger and natural regeneration rules. Eating at full hunger still activates the buff. Bell peppers also provide Regeneration.

| Pepper | Effect | Extra seed source | Peppers sold for 1 Money | Money for 1 seed |
|---|---|---|---:|---:|
| Bell | Regeneration 6s | Grass | 6 | 2 |
| Jalapeño | Speed 25s | Grass | 5 | 3 |
| Frost | Water Breathing 30s | Stray | 4 | 4 |
| Ghost | Invisibility 15s | Phantom | 3 | 6 |
| Volcano | Fire Resistance 30s | Blaze | 2 | 8 |

Grass broken by a player without shears has a 5% chance of dropping one of the two starter varieties. Player kills of the listed mobs have a 1 in 8 chance. Crafting recipes from the prototype are still enabled. Adult farmers and wandering traders offer the listed base rates. Each offer has 12 uses before it sells out. Farmer restocking and player discounts follow normal villager rules.

## Two-player acceptance

1. Each player should receive one guide and see all ten seed recipes. Reconnect and check for duplicates.
2. Plant the five crops together, watch the growth stages and harvest. Eat each when hungry and compare against bread.
3. Sell to a farmer, pass the payout to the second player and combine it with Money from Revival. Buy seeds and spend Money with a Revival NPC.
4. Visit a wandering trader together. Save, restart and check that stock and payouts persist without duplicate offers.

## Developer checks

Run gradle build first. For the server tests put both companion JARs in run/mods and run gradle -I tests/check.gradle runEconomyTest. This isolates test sources from the release build. The automated players cannot verify client visuals or a real network session.

Run python tools/live.py and open http://127.0.0.1:8765/ on that computer. The dashboard reads docs/progress/status.json every five seconds. Update the checks after verification and run python tools/progress.py to rebuild the downloadable snapshot.

## Lucky Pepper

Every fully grown pepper crop rolls once for its fruit. The two weights are 43 for a Lucky Pepper and 1,957 for the ordinary fruit, giving exactly 2.15% per harvest. The seed drops separately. Immature plants never award a Lucky Pepper. Each harvest is independent.

This rare golden fruit uses the vanilla regular golden apple food properties, including Regeneration II for 5 seconds and Absorption I for 2 minutes. It has no seed, crafting recipe or merchant offer.

## Town shops

With Revival installed, each newly generated town has two stationary vendors at opposite ends of the main street. The lime-striped booth buys all five crops for `morecreeps:money` and sells seeds. The blue-striped booth takes the same item for all purchases. Ordinary villagers retain their usual trades. Stock is shared per booth. Each new Minecraft day, reopening the booth resets stock and selects that day's named special.

| Blue stall | One Money buys | Imports | Enchanted books | Alternating specials |
|---|---|---|---|---|
| Orchard | 4 bread | Mangrove and bamboo | Feather Falling III (10) | Dewstep Boots (18), Orchard Pruner (16) |
| Timber | 16 arrows | Cherry and jungle logs | Power IV (12) | Briar Volley (28), Foxfire Bow (24) |
| Foundry | 9 iron nuggets | Blackstone and red nether bricks | Protection IV (16) | Cinderfang (44), Bastion Plate (48) |
| Archive | 6 lapis | Prismarine and quartz | Fortune III (20), Mending (32) | Stormcaller (56), Skybreaker (64) |

For the two-player check, have the first player sell six Bell Peppers and give the resulting Money to the second. Purchase the first blue offer. Buy the named special, then confirm the other player sees it sold out after reconnecting. Reopen the shop after dawn and compare the replacement against the field guide. Check access from the street in each orientation. These stalls generate only in new town chunks. Back up your world before updating.
