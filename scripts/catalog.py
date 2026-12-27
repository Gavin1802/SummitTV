"""Use a single offline photo catalog for the browser, APK and settings transfer."""
import json
from pathlib import Path

SOURCE = (Path(__file__).resolve().parents[1] / "prototype/scenes.js").read_text(encoding="utf-8")

def read_data(name):
    return json.loads(SOURCE.split(f"const {name} = ", 1)[1].split(";\n", 1)[0])

SCENES = read_data("scenes")
COLLECTIONS = read_data("collections")
if len(set(row[0] for row in SCENES)) != len(SCENES):
    raise ValueError("Duplicate scene asset")
if COLLECTIONS["all"]["order"] != list(range(len(SCENES))) or "night" not in COLLECTIONS:
    raise ValueError("Incomplete catalog")
for key, album in COLLECTIONS.items():
    order = album["order"]
    if (not order or len(set(order)) != len(order)
            or any(type(i) is not int or not 0 <= i < len(SCENES) for i in order)):
        raise ValueError("Invalid collection " + key)

def java_catalog(path, package):
    """Generate only data. Keep navigation code in Album.java for host tests."""
    titles = ", ".join(json.dumps(row[1]) for row in SCENES)
    lines = [f"package {package};", "final class Albums {",
             "    static final String[] TITLES = {" + titles + "};",
             "    static final Album[] ALL = {"]
    for key, album in COLLECTIONS.items():
        order = ", ".join(str(i) for i in album["order"])
        lines.append("        new Album(%s, %s, %s)," % (
            json.dumps(key), json.dumps(album["title"]), order))
    lines += ["    };", "    static final Album UHD = ALL[%d];" % list(COLLECTIONS).index("uhd"), "}"]
    path.write_text("\n".join(lines) + "\n", encoding="utf-8")
    return path
