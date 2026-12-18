# Sam and Sean's first test world

This branch adds the first pepper prototype to e2f07d3. The remaining gameplay modules are placeholders. Existing model layers are art assets. There are no spawnable custom mobs or ships yet.

## Before starting

1. Run `python tools/check_peppers.py` with Pillow installed. Use Java 21 and Gradle 8.14 to run `gradle clean build`.
2. Start a disposable Minecraft 1.21.1 world with NeoForge 21.1.268 and the resulting rmodded JAR on the dedicated server and both clients. Keep your main save separate.
3. Combine beetroot seeds with one ingredient anywhere in the crafting grid. These temporary recipes make testing possible before merchant and loot integration.

| Ingredient | Pepper | Effect | Seconds |
|---|---|---|---:|
| Red dye | Bell | Regeneration | 6 |
| Lime dye | Jalapeño | Speed | 25 |
| Snowball | Frost | Water breathing | 30 |
| Phantom membrane | Ghost | Invisibility | 15 |
| Magma cream | Volcano | Fire resistance | 30 |

4. Plant each seed on hydrated farmland under daylight. Check all four stages with bone meal. Both players should see identical growth. Breaking an immature plant should return one seed. A ripe plant should also give one pepper.
5. Convert one fruit into two seeds. Eat another at full hunger and verify the effect and duration. Reconnect and check that remaining plants persist. Review server and client logs for missing textures, loot or recipe errors.

## Pack rollout

Open `docs/progress/index.html` locally. Picks stay in that browser. Export the selection to share it. It is a planning list, not a launcher import. Resolve required dependencies recursively and verify file versions and sides before installing. The original scan can report network failures as unavailable projects.

Start with JEI, Jade and Lootr plus required libraries. Check that both players can loot the same dungeon chest independently. Pick terrain and structure mods on disposable seeds before creating a permanent world. Test Small Ships, Superb Warfare and Weather2 separately before combining them with custom ships, military and weather. Verify storms and weapons around a test build.

See [the expedition checklist](EXPEDITION.md) for current progress stages and test instructions.
