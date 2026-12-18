"""Check every custom recipe against its field guide page before publishing."""
from pathlib import Path
import json
import re

modules = Path(__file__).resolve().parents[1] / "src/main/modules"
recipes = {}
for file in modules.glob("*/data/rmodded/recipe/**/*.json"):
    name = Path(file.as_posix().split("/rmodded/recipe/")[1]).with_suffix("")
    kind = json.loads(file.read_text(encoding="utf8"))["type"].split(":")[1]
    recipes["rmodded:" + name.as_posix()] = "crafting" if kind.startswith("crafting_") else kind

root = "*/assets/rmodded/patchouli_books/guide/en_us/"
categories = {"rmodded:" + file.stem for file in modules.glob(root + "categories/*.json")}
entries = list(modules.glob(root + "entries/**/*.json"))
keys = set()
seen = set()
for file in entries:
    entry = json.loads(file.read_text(encoding="utf8"))
    assert entry["category"] in categories and entry["pages"], file
    for page in entry["pages"]:
        keys.update(re.findall(r"\$\(k:([^)]+)\)", page.get("text", "")))
        for field in ("recipe", "recipe2"):
            recipe = page.get(field, "")
            if recipe.startswith("rmodded:"):
                assert recipe in recipes, (file, recipe)
                assert page["type"] == "patchouli:" + recipes[recipe], (file, recipe)
                seen.add(recipe)
assert recipes and seen == recipes.keys(), sorted(recipes.keys() - seen)
assert {"attack", "use", "sneak", "inventory", "forward", "back", "left", "right"} <= keys
print(f"{len(entries)} entries, {len(categories)} categories, {len(seen)} recipes, {len(keys)} key bindings")
