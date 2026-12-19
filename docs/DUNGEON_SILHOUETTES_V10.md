# Architecture V10: main structure silhouette pass

Only new starts receive the V10 crown layer. Saved architecture versions and the production gallery reservations remain unchanged. No new bosses, loot or flowing fluids.

| Site | Main silhouette treatment |
|---|---|
| Forest temple | mossy shrine eaves, asymmetrical persistent elder canopy |
| Ruined castle | broken battlements, pointed tower roof, keep ridge |
| Ice palace | twin crystalline pinnacles and central spire |
| Volcanic fortress | solid basalt crown, tall chimney and roof ribs |
| Desert pyramid | carved courses, raised capstone and pylons |
| Military bunker | modern ventilation housings, utility roof details |
| Goblin stronghold | craggy entrance, timber lintel |
| Abandoned mine | taller headframe and suspended winch |
| Haunted warship | layered torn sails, overhead spars and bowsprit |

Some existing roof and trim blocks are intentionally replaced. The V9 outer landmarks and reward locations remain. Local code-derived layout tests found 54/54 external supply chests approachable; previously unobstructed chest lids remain free; 36/36 full vs split chunk simulations match on uneven terrain. Nine runtime fixture assertions added to existing serialization tests.

V9 CI compiled and validated resources, with 106/107 server GameTests passing; templeoverworldsite could not find a candidate on seed 824913. V10 increases the central slope tolerance from four to eight blocks and selects a feasible terrain-aware anchor near the median, at most three blocks from center. Broad site cliff, water and terrain restrictions are retained. Explicit vanilla pine taiga and jungle family biome entries complement the existing optional forest and BoP tags. The seed-based test remains strict. Exact V10 CI pending; actual Biomes O' Plenty generation and in-game visuals still need manual testing. No release, merge or new playtest ZIP.
