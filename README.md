# R Modded Minecraft

**Sam and Sean** — [Current handoff](HANDOFF.md) · [Playtest setup](docs/PLAYTEST.md) · [Branch rules](AGENTS.md). Use `develop` for integrated work.

**Canonical universe:** [Project REMMY](docs/PROJECT_REMMY.md). All future content follows the fictional 2026 setting and progressive integration roadmap; preserve gameplay and existing validation.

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

## Current test build

See [expedition checks](docs/EXPEDITION.md) and [market setup](docs/MARKET.md) for test dependencies and commands. Run `python tools/live.py` and open http://127.0.0.1:8765/ for the roadmap and pack picker. The release JAR contains all custom modules. Replace older versions instead of stacking them.
