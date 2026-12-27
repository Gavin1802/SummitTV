"""Bundle the signed preview and Windows setup tools without SDK images or keys."""
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
ROOT = Path(__file__).resolve().parents[1]
APK = ROOT / 'build' / 'SummitTV-0.3.1-preview.apk'

def package():
    out = ROOT / 'build' / 'SummitTV-0.3.1-Windows.zip'
    with ZipFile(out, 'w', ZIP_DEFLATED) as archive:
        archive.write(APK, APK.name)
        for path in ('scripts/Start-SummitTV-4K.cmd','scripts/New-SummitTV4K.ps1',
                     'scripts/benchmark.py','docs/windows-kit.txt'):
            source = ROOT/path
            name = 'START-HERE.txt' if source.suffix=='.txt' else source.name
            archive.writestr(name, source.read_text(encoding='utf-8').replace('\n','\r\n'))
    with ZipFile(out) as check:
        if check.testzip() is not None or check.read(APK.name)!=APK.read_bytes():
            raise RuntimeError("Kit integrity check failed")
    print(out.name)

if __name__ == '__main__':
    package()
