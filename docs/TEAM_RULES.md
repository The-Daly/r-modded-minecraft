# Team rules (all agents)

- Target: **Minecraft 1.21.1, NeoForge 21.1.268, Java 21**. Mod id `rmodded`, base package `com.rmodded`.
- Decompiled vanilla + NeoForge sources for API lookups: `/tmp/claude-0/s/572341863833/scratchpad/src`
  (`net/minecraft/...`, `net/neoforged/...`). Check signatures there instead of guessing.
- Each pair works in **its own git worktree and branch**. Only touch your own module packages
  (`src/main/java/com/rmodded/<module>/`), your own resource folders (`src/main/modules/<module>/`), your own model spec
  (`tools/models/<spec>.py`), and the generated classes for that spec (`client/model/gen/<Class>.java`).
  Do NOT edit `RModded.java`, `core/`, `build.gradle`, `gradle.properties`, or another pair's files.
- Module entry point: `XxxModule.init(IEventBus modBus, ModContainer container)` is already called from `RModded`.
  Create your module's own `DeferredRegister`s there. Use `@EventBusSubscriber(modid = RModded.MODID)` for game events, and
  `@EventBusSubscriber(modid = RModded.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)` for renderers and layers.
  A module's server config goes in its own file: `container.registerConfig(ModConfig.Type.SERVER, SPEC, "rmodded-<module>-server.toml")`.
- Resources: `src/main/modules/<module>/assets/rmodded/...` and `.../data/...`. The language file is
  `src/main/modules/<module>/assets/rmodded/lang/en_us.json`; the build merges every module's lang and tag files.
  Any other file that exists in two modules breaks the build, so keep file names unique to your feature.
- Display names are placeholders. The players (**Sam** and **Sean**) will rename things later, so keep every display name in lang files.
- **Developers** write the Java and all JSON (blockstates, models, loot tables, recipes, tags, worldgen, biome modifiers).
  **Artists** write PNGs and model specs only. Texture paths: items `textures/item/<id>.png` (16x16), blocks
  `textures/block/<id>.png` (16x16), entities `textures/entity/<name>.png` (generated from specs by `tools/gen_models.py`).
  A missing texture only shows as purple and black, so developers don't wait on artists.
- Model specs: run `python3 tools/gen_models.py <spec>` from the worktree root. Keep the existing part names (`head`, `body`, `right_arm`,
  `left_arm`, `right_leg`, `left_leg`, `right_wing`, `left_wing`, `tail`, ship parts) and the `layer` names, because developer code
  refers to them. You may add new parts.
- Guide book (Patchouli, book id `rmodded:guide`): every module documents itself. Put your category in
  `src/main/modules/<module>/assets/rmodded/patchouli_books/guide/en_us/categories/<module>.json` and your entries in
  `.../en_us/entries/<module>/*.json`. Keep it easy to read, and show every crafting recipe with a `patchouli:crafting` page.
  Pair C owns `book.json` and the landing page.
- **Build:** developers run `gradle build` in their worktree (only one gradle at a time per worktree). Artists don't run gradle.
- **Commits:** commit often to your branch with `git add <your paths>` (never `git add -A` from an artist), and end every message with:
  `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`
  `Claude-Session: https://claude.ai/code/session_01BWBx1Xonv7pkRoX2V7BL7K`
  If git reports `index.lock`, wait a few seconds and retry. **Do not push and do not merge.** The coordinator merges into main.
- **Don't get stuck.** Get each feature to a solid, working version, commit it, then move on to the next. Polish at the end.
  Go beyond the brief where it's fun: draw on ideas from well-known community mods and mash them together, but keep
  everything original (no copied names, art or code from other mods).
- Builds must not damage player builds: no block griefing from our mobs, weather, or explosions.
