# Legends & Dungeons — Architecture V3

Sam approved the nine Concept A targets and Detail Kit A signage and requested individually distinct, larger, non-courtyard floor plans. V3 is the first production geometry revision for that feedback, not the final art pass. It retains piece bounding boxes and gallery locations so existing saves and generation constraints are preserved. Old saved starts retain Architecture=0/1/2. New starts serialize Architecture=3.

| Dungeon | V3 route and silhouette |
|---|---|
| Forest temple | Bent approach, partial circular shrine, stepped sanctuary and side ruin with giant tree |
| Goblin hold | Existing scaffold entry, rock ribs and winding hoard galleries |
| Pharaoh pyramid | Twin pylons, side temples, extended approach, offset interior chambers |
| Ruined castle | Isolated gatehouse, tall asymmetric keep, uneven towers and western wing |
| Ice palace | Cross-shaped nave and transept, buttresses, dominant spire, relic wings |
| Abandoned mine | Track junction, side workings, irregular nest |
| Volcanic fortress | Tiered forge, smelter and chimney, four enclosed lava viewports |
| Warship | Sterncastle, forward deckhouse, side boarding and raised decks |
| Bunker | L-shaped command building, detached depot, sunken service route, small mast |

Two exploration supply chests per dungeon use vanilla thematic loot pools; existing boss/secret cache loot tables, persistent boss anchor locations, generation rules, and gallery integration remain intact. Existing tests now verify new geometry and the additional chest block entities, retaining cache, boss, lava, path, save and boarding assertions. The offline block replay is approximate; server GameTests and Minecraft visual review remain required. Current bounds remain intentionally conservative (43x43 for surface structures); much larger monuments, additional floor elevations, custom Detail Kit A signage textures and detailed material dressing remain follow-up work.
