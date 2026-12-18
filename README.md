# R Modded Minecraft

A Hexxit-style modded Minecraft pack for **Sam** and **Sean**, with our own custom mod, **R Modded Extras**.

- Minecraft **1.21.1**, **NeoForge 21.1.268**
- Custom mod source: `src/` (mod id `rmodded`)
- Model and texture generator: `tools/gen_models.py`
- Current status and design notes: [`HANDOFF.md`](HANDOFF.md)

## Build
Needs Java 21.
```bash
gradle build
```
The mod jar ends up in `build/libs/`.
