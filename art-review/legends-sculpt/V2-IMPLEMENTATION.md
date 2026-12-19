# Boss sculpt V2 — approved concept implementation

Sam approved the nine-character concept sheet as the target. This draft expands the real native model geometry to 719 attached parts (74–92 per boss), with 512px atlases, narrower head cores, sculpted eyes/cheeks, overlapping armor, stepped horns, hanging cloak and gear, and separate spider armor casings. Original vanilla animation pivots and entity IDs are unchanged. No gameplay, hitboxes, dungeon generation or loot changes in this commit.

## Reproduce
`python tools/boss_sculpt_v2.py --source art-review/legends-sculpt/base-textures --out /tmp/boss-v2`

`python tools/render_boss_sculpt_v2.py --out /tmp/boss-v2/LEGENDS-Sculpt-V2.jpg`

The preview is an orthographic geometry/material study, not an actual Minecraft screenshot. It intentionally shows flat swatch colors, not final UV detail or lighting. All pieces use rotated cuboids, not a freeform curved mesh. Facial proportions, armor thickness, movement and skirt/cape intersections need a running client review; no claim of matching the concept pixel-for-pixel. Native animation is retained, not custom authored boss motion yet. Existing gallery is untouched and still includes the boss structures. 

Validation: generated geometry has unique sibling IDs, bounded UVs and valid positive dimensions; all nine 512px atlases generated. CI will run on the commit.
