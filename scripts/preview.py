"""Bundle the desktop prototype for an offline, single-file review."""
from pathlib import Path
root = Path(__file__).resolve().parents[1]
src = root / 'prototype'
def read(name):
    return (src/name).read_text(encoding='utf-8')
page = read('index.html').replace('<link rel="stylesheet" href="tv.css">', '<style>'+read('tv.css')+'</style>')
for script in ['landscape.js','tv.js']:
    page = page.replace(f'<script src="{script}"></script>', '<script>'+read(script)+'</script>')
(root/'build').mkdir(exist_ok=True)
(root/'build/SummitTV-Preview.html').write_text(page,encoding='utf-8')
