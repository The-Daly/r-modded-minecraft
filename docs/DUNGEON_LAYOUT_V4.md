# Legends & Dungeons V4: approved scale and environment pass

Production architecture 4 adds themed outer districts around the established V3 encounter anchors. Existing starts retain their serialized versions. One boss and one original secret cache remain per structure. Four additional supply containers use existing vanilla dungeon-appropriate loot tables. No new boss mechanics.

| Site | Reserved footprint (blocks) | New route and landscape |
|---|---:|---|
| Forest | 101 x 101 | Offset processional, archive upper balcony, secondary sanctuary, giant roots and crown |
| Goblin | 105 x 105 | Two underground halls, branching tunnels, elevated timber gallery |
| Pyramid | 111 x 111 | Processional, two mortuary annexes, upper tomb, sandstone ridges |
| Castle | 131 x 131 | Bent approach, large two-storey hall, separate stone wing and ruined curtain |
| Ice | 121 x 121 | Ice bridge, two cloisters, upper gallery and sculpted glacier ridges |
| Mine | 91 x 91 | Branching rail tunnels, timber walkway, mineral-themed cavern |
| Fortress | 121 x 121 | Industrial road, foundry, raised works and basalt ridges |
| Warship | 89 x 89 (rotated reservation; 83 x 27 hull) | Longer tapered hull, lower hold, two-storey stern, extra masts |
| Bunker | 111 x 111 | Loading annex, subterranean research rooms, service stair, stores |

Footprint is a chunk-safe reservation, not a claim that all of it is built over. Terrain adjustments use bounded support columns, shaped ridges, localized clearing and persistent foliage. No global flattening. The existing Biomes O' Plenty biome tags remain in place. Land sites are screened for terrain height and sea level; ocean site uses a rotated depth sample. CI and full in-game path/visual checks are required; custom signage assets and further reference fidelity remain follow-up work.
