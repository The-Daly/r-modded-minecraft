# Legends dungeon architecture — Concept A

Approved by Sam on Dec 19, 2026: all nine original architecture designs are the primary direction. See art-review/legends-sculpt/DUNGEON-CONCEPT-A.jpg. New starts use Concept A by default; previous saved starts retain the original layout for compatibility. No alternate selectable flavor.

This implementation is the two block-scale architectural passes, including enlarged land footprints, not a claim of image-identical reproduction. It adds the distinctive silhouette, facade, layered materials and gallery features to every actual production piece. The second pass adds 43×43 bounding footprints to six land dungeons, higher silhouettes, separate side wings, upper galleries and additional routes. Full furnishing, interior accessibility, terrain transitions and exact client visual review remain follow-up. Boss anchors, loot caches, hidden markers, biome registration and gallery coordinates are retained.

| Dungeon | Main visual additions |
|---|---|
| Forest temple | Rooted ancient tree, stone colonnades, layered entrance and roofed rear gallery |
| Goblin stronghold | Timber-supported balconies, warm lighting, gold throne facade and shaft portal |
| Desert pyramid | Blue/gold processional approach, royal entrance, columns and sandstone ornament |
| Ruined castle | Higher crenellated towers, gatehouse, hall arches and red accents |
| Ice palace | Crystal spires, white tracery, ice colonnade and blue approach |
| Abandoned mine | Raised timber walkways, nest details, timber headframe and old rail approach |
| Volcanic fortress | Tall glowing basalt towers, layered gate and solid magma accents |
| Haunted warship | Stern gallery, hull ribbing, layered torn sails, soul lights |
| Military bunker | Concrete layered command block, raised watch structures, antenna and tinted windows |

All changes are clipped to existing piece bounds and current chunks; no new flowing lava. New tests assert a distinctive block for each actual piece after serialization and placement. Run both standard and terrain GameTests; then inspect all nine in the singleplayer gallery with /remmy_gallery. Do not claim image-level fidelity or publish a playtest ZIP before exact CI/client review.

## Natural biome placement
Explicit optional Biomes O’ Plenty 1.21.1 biome IDs are verified against the upstream BOPBiomes registry. Existing vanilla and common tags are retained as compatibility fallbacks. The haunted warship remains ocean-only, since BOP does not register a dedicated overworld ocean in this registry, with the existing depth/water checks unchanged. Forest temple favors lush old woods, stronghold darker forests and hills, pyramid arid terrain, castle uplands, ice palace snowy regions, mine rocky forests and cliffs, fortress volcanic land, bunker open grasslands. Placement still obeys terrain and height checks. Verify frequency and correct landscape on fresh normal worlds; the gallery intentionally bypasses natural biome placement.

## Vanilla detail and custom-art approval
Use stair blocks and slabs as trim, trapdoors as wood panels, chiseled bookshelves as shelving, pots, barrels, lanterns, lecterns, windows and restrained palette shifts as furniture/architecture rather than filler. The current pass adds these vanilla details. Do not add new artwork before Sam sees and approves it. Proposed original artwork: carved leaf guardian sigils, goblin hoard standards, Egyptian-inspired fictional glyph reliefs, fallen knight pennants, frost crest, mine warning placards, forge rune plates, ghost ship crest and faded fictional REMMY B-07 signs/screens.
