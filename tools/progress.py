"""Rebuild the standalone dashboard from status.json and the saved Modrinth scan."""
import json
from pathlib import Path

root = Path(__file__).resolve().parents[1]
folder = root / 'docs/progress'
status = json.loads((folder / 'status.json').read_text())
catalog = json.loads((root / 'modpack/verified.json').read_text())
catalog += json.loads((root / 'modpack/curseforge.json').read_text())
mods, missing = [], []
for rows in status['groups'].values():
    assert rows and all(name and type(stage) is int and 0 <= stage <= 4 and goal for name, stage, goal in rows)
for row in catalog:
    entry = dict(s=row['slug'], c=row['cat'], w=row['why'])
    if not row['ok']:
        missing.append(dict(entry, r=row['reason']))
        continue
    side = ('client' if row['server'] == 'unsupported' else
            'server' if row['client'] == 'unsupported' else 'both')
    fields = ['deps', 'server', 'client', 'version', 'file', 'sha512', 'download']
    mods.append(dict(entry, t=row['title'], d=row['downloads'], u=row['url'], side=side,
                     id=row.get('id') or row['download'].split('/')[4], **{k: row[k] for k in fields}))
data = dict(mods=mods, missing=missing, progress=status)
template = (folder / 'template.html').read_text(encoding='utf8')
(folder / 'index.html').write_text(template.replace('__DATA__', json.dumps(data).replace('<', r'\u003c')), encoding='utf8')
