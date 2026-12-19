# Architecture V9 — landmarks and approaches

New architecture=9 starts add small, distinctive points of interest in unused estate space. Serialized starts with Architecture=8 or earlier retain their previous layouts. Existing production-piece bounds, gallery reservations, terrain placement predicates, boss entities, secret caches and spawn weights are unchanged.

| Exhibit | Landmark | New supply chest (piece-local x,y,z) |
|---|---|---|
| Forest temple | Ruined aqueduct, pilgrim trail, rooted trees and south arch | -42,1,16 |
| Goblin stronghold | Collapsed wagon rest, timber shelter, broken stockade | -6,1,39 |
| Desert pyramid | Eroded column court, blue frieze, obelisks | -36,1,45 |
| Ruined castle | Roadside smithy, ruined gate and overgrown verge | -18,1,59 |
| Ice palace | Frozen expedition monument, irregular crystal clusters | -23,1,55 |
| Abandoned mine | Timber loading trestle, rail platform, exposed ore | 11,1,39 |
| Volcanic fortress | Open foundry ruin, basalt chimney, solid magma accents (no new lava) | 42,1,13 |
| Haunted warship | Weathered foredeck crane, cargo and railing details | 35,4,2 |
| Military bunker | Abandoned civil works shelter, roof vents, utility mast | -28,1,51 |

Nine new chests reuse existing ordinary site loot tables; not additional bosses or boss rewards. Balance remains subject to playtest. All new structures are placed by the existing production pieces and therefore automatically included in a newly generated gallery. Foundations are clipped to the reserved piece and chunk; unaffected land outside authored features is retained. No new flowing lava or water sources.

## Validation

- Simplified block-layout preview: all 54 outer supply chests have reachable adjacent squares and clear lids. This is not actual Minecraft navigation, collision, light or fluid simulation.
- V8/V9 comparison: all previously placed positive-Y blocks unchanged for the nine preview seeds; new paths alter only the ground surface in existing footprints.
- 36 full versus chunk-split block comparisons on simulated uneven ground match (nine pieces × four seed/rotation variants).
- Nine existing serialization GameTests now additionally verify V9 supply chest, loot table presence, clear lid and supporting floor. Exact V9 workflow pending.
- V8 production compile and resources passed; runtime tests were still pending at time of change.

Manual verification: look at each landmark from the ground, check paths and chests in fresh Superflat, then locate the same structures in normal Biomes O' Plenty terrain. Test two-player loot and persistence. No new release or merge requested.
