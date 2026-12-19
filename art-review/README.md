# REMMY armory visual review checkpoint

V7 and V8 are cosmetic game-model candidates, not installed runtime resources. V8 is the current review baseline; Sam rejected the incremental change and paused further sculpting until after this checkpoint. The next task is a substantial exterior art revision, then side-by-side render review, approval, client ADS/arm compatibility checks and CI. No gameplay or damage changes in this art checkpoint. Do not merge or package a playtest until approved.

- Candidate ZIPs are asset archives only, not modpacks or playtest installers.
- V8 generator input: the included V7 candidate archive; output: V8 candidate archive. Source renderers use repo-working-directory-relative paths as in the original local workspace; run from art-review and keep the original V6 asset archive available for V7 comparison. V8 renders are offline actual-mesh previews, not live screenshots.
- 21 OBJ assets (16 firearm art models plus ammo and knife) passed structural UV/index/JSON/PNG validation locally; no client acceptance or production workflow validation of V8 itself.
- Preserve prior gameplay work, current soldier and civilian models, and Sean's branch histories.
