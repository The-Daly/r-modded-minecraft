# REMMY V8 sculpt and restrained motion — review checkpoint
Continues draft PR #70. No runtime replacement of the armory artwork or playtest distribution.

- Sculpt pass: rounded cross-sections and more continuous outer curves, with adjusted AK/AK-74U, M16, and support-weapon furniture silhouettes. Softer material shading. Other model shapes inherit generalized exterior smoothing. The existing item display transforms are unchanged.
- Bounded first-person presentation: arm and item children inherit one local recoil transform. Smaller translation, rotation and camera movement; no old recoil carried to a different held item. No change to combat rules, projectile behavior, saves, damage, or server logic.
- Prior PR #70 commit ecb681c8 passed GitHub push workflow 50453792071. New revision needs its own CI and native client visual acceptance.
- Local Java check compiled and passed: cap, decay, interpolation, camera cap, grip-axis normalization. Asset checks: 21 valid OBJ meshes, indices/UVs, finite vertices, identical display transforms and valid PNG/JSON, ZIP CRC.
- Comparison renders are made from the actual candidate meshes in a standalone software renderer; recoil previews use fixed camera, neutral test sleeves and mathematical pose approximations. These are not in-game screenshots. Fine sight fit, skin widths, knife and grenade hold, actual animation and performance still need live review. Do not merge or package before approval.

## Reproduce
Working folder: previous draft archive `v8-refined/candidate.zip`, these files in `v8-sculpt/`. Requires Python, NumPy, SciPy, Pillow, DejaVu Sans.
```
python v8-sculpt/armory_refined.py v8-refined/candidate.zip v8-sculpt/candidate.zip
python v8-sculpt/render_sculpt.py
mkdir -p v8-sculpt/classes
java -m jdk.compiler/com.sun.tools.javac.Main -d v8-sculpt/classes v8-sculpt/ViewmodelMotion.java v8-sculpt/ViewmodelGrip.java v8-sculpt/ViewmodelMotionCheck.java
java -cp v8-sculpt/classes com.rmodded.guns.ViewmodelMotionCheck
```
