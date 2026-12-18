# Project REMMY playtest

Use a new CurseForge custom profile for Minecraft Java 1.21.1, NeoForge 21.1.268 and Java 21. Keep your usual profile and saves separate. This kit covers the custom mod and the companion versions used by CI. It does not install Minecraft, the loader or a dedicated server.

## Windows setup

1. Extract the entire remmy-playtest ZIP to an empty folder. Open that folder in File Explorer, type powershell in its address bar and press Enter.
2. Review Stage.ps1, then run `.\Stage.ps1`. This downloads the eight pinned dependencies from their publishers and verifies SHA-512. It creates a new folder here and never edits a game profile. For a smaller separate baseline without terrain mods use `.\Stage.ps1 -CoreOnly`.
3. If scripts are blocked, keep your security settings. Use the links in dependencies.json to download each listed file manually and compare with `Get-FileHash .\filename.jar -Algorithm SHA512`. Include the custom JAR from this ZIP.
4. In CurseForge use Open Folder on the new profile. Copy the JAR files from the staged mods folder directly into the empty profile mods folder. Expect nine JARs for terrain or three for core. Never combine both sets or stack old copies. Use the same set and kit revision on both PCs and the test server.
5. Start the game. Check the Mods screen for R Modded Extras. Create a fresh Creative world with commands enabled, Normal difficulty and seed 170126. Use a separate save for each set. The seed is a test input. Distances vary.

## First 15 minutes

- Check for the field guide on first join. Read Controls and survival, then Letters left behind. Reconnect and check that you did not receive a second guide.
- Run `/locate structure rmodded:town`. Use the coordinates to travel in Creative. Check the stalls, roofs, roads and chests. Repeat with `/locate structure rmodded:outpost` and `/locate structure rmodded:volcano`. Watch for floating buildings, buried doors, missing textures or severe lag.
- For a quick journal check run `/loot give @s loot rmodded:chests/archive` with inventory space. Repeat as needed. A book is random. Read both pages and hand it to Sean. The other tables are orchard, timber, forge, field_supplies and naval_armory. This command creates supplies, so keep it in the test save.
- Use the creative search for peppers, a Sloop and a Galleon. Plant seeds, board on open water and load a named item into cargo. Leave the world, reload and verify the item and passengers' ability to reboard.
- Try survival trading and ordinary patrols together. Keep expanded patrols and reinforcements off for the first run. For a separate officer test see docs/DEVELOPMENT.md in the repository. Back up the closed world before changing server configuration.

If a launch fails, keep logs/latest.log and the newest crash report. Record the revision from revision.txt, profile, seed, coordinates and what both players were doing. Try the core setup in a fresh profile. Never reopen the terrain save with missing mods. Client rendering, performance and multiplayer still need hands-on checks.
