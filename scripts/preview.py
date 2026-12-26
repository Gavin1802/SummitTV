"""Produce a single offline HTML document, including the licensed photo set."""
from pathlib import Path
from base64 import b64encode
import json
root = Path(__file__).resolve().parents[1]
src = root / 'prototype'
def read(name):
    return (src/name).read_text(encoding='utf-8')
page = read('index.html').replace('<link rel="stylesheet" href="tv.css">', '<style>'+read('tv.css')+'</style>')
scene_script = read('scenes.js')
records = json.loads(scene_script.split('const scenes = ')[1].split(';\n')[0])
assets = ['data:image/webp;base64,' + b64encode((root/'scenes'/(row[0]+'.webp')).read_bytes()).decode('ascii')
          for row in records]
scene_script = scene_script.split('const sourceFor')[0] + 'const embedded=' + json.dumps(assets) + ';\nconst sourceFor=i=>embedded[i];'
for script, code in [('scenes.js', scene_script), ('tv.js',read('tv.js'))]:
    page = page.replace(f'<script src="{script}"></script>', '<script>'+code+'</script>')
(root/'build').mkdir(exist_ok=True)
(root/'build/SummitTV-0.2.0.html').write_text(page,encoding='utf-8')
