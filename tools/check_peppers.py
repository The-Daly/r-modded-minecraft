"""Run from the repository root with Python and Pillow."""
import json
from pathlib import Path
from PIL import Image

root = Path('src/main/modules/peppers')
assets = root / 'assets/rmodded'
data = root / 'data/rmodded'
for path in root.rglob('*.json'):
    json.loads(path.read_text())
for path in root.rglob('*.png'):
    with Image.open(path) as image:
        assert image.size == (16, 16), path
        image.verify()

def read(path):
    return json.loads(path.read_text())

lang = read(assets / 'lang/en_us.json')
for variety in ['bell', 'jalapeno', 'frost', 'ghost', 'volcano']:
    fruit = variety + '_pepper'
    seed = fruit + '_seeds'
    crop = fruit + '_crop'
    variants = read(assets / f'blockstates/{crop}.json')['variants']
    assert len(variants) == 4
    models = [variants[f'age={age}']['model'].split(':')[1] for age in range(4)]
    for name in [fruit, seed]:
        assert 'item.rmodded.' + name in lang
        models.append('item/' + name)
    for model in models:
        textures = read(assets / f'models/{model}.json')['textures']
        for value in textures.values():
            assert (assets / 'textures' / (value.split(':')[1] + '.png')).exists()
    pools = read(data / f'loot_table/blocks/{crop}.json')['pools']
    assert pools[0]['entries'][0]['name'] == 'rmodded:' + seed
    assert pools[1]['rolls'] == 1 and len(pools[1]['entries']) == 2
    weights = {v['name']: v['weight'] for v in pools[1]['entries']}
    assert weights == {'rmodded:' + fruit: 1957, 'rmodded:lucky_pepper': 43}
    assert pools[1]['conditions'][0]['properties'] == {'age': '3'}
    for suffix in ['', '_from_fruit']:
        recipe = read(data / f'recipe/{seed}{suffix}.json')
        assert recipe['result']['id'] == 'rmodded:' + seed
print('Five pepper resource sets passed static checks.')
