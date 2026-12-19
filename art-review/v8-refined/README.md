# V8 refinement — art and anchored viewmodel draft

Review checkpoint, not an accepted runtime asset update. The candidate archive is an internal asset archive, not a playtest pack. The production Java changes are isolated here for compile review; no shared gameplay branch is changed.

- 21 game OBJ assets structurally checked; the comparison renders include 16 armory items.
- Revised visual profiles and smaller scope/bipod silhouettes, differentiated support weapons and material pass.
- First-person item-specific anchors, shared equip/recoil root, mirrored handedness, support-arm suppression with occupied offhand, original player skin + sleeve pass.
- Renders are software previews of the candidate geometry and estimated arm transforms, not Minecraft screenshots. Neutral test sleeves are illustrative.
- No gameplay, hitboxes, damage, range or network changes.
- Still needed: user visual approval; compile and native client review of normal/slim skins, left/right handedness, recoil, movement and scoped/unscoped aim; knife/grenade pose validation, clip/occlusion checks, asset integration and multiplayer review.
- No merge or new playtest ZIP.

## Reproduction
Run from a scratch folder with previous V8 candidate at `v8/candidate.zip`, this directory named `v8-refined`, Python with NumPy, SciPy and Pillow, and DejaVu Sans fonts installed:
```
python v8-refined/armory_refined.py v8/candidate.zip v8-refined/candidate.zip
python v8-refined/render_refined.py
```
