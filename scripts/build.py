"""Build and verify the preview with Python 3.9+, JDK 17 and Android SDK tools."""
import os
from catalog import SCENES, COLLECTIONS, java_catalog
from pathlib import Path
import re
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
os.chdir(ROOT)
JDK = Path(os.environ["JAVA_HOME"]) / "bin"
SDK = Path(os.environ["ANDROID_HOME"])
JAR = SDK / "platforms/android-25/android.jar"
BT = SDK / "build-tools/34.0.0"
WIN = os.name == "nt"
PKG = "io.github.gavin1802.summittv.preview"
APK = ROOT / "build/SummitTV-0.3.1-preview.apk"
KEY = ROOT / "local/preview.jks"

def tool(folder, name):
    ext = (".bat" if name in {"d8", "apksigner"} else ".exe") if WIN else ""
    return folder / (name + ext)

def run(*args):
    subprocess.run([str(arg) for arg in args], check=True)

def compile_java(out, files, *options):
    run(tool(JDK, "javac"), "--release", "8", "-encoding", "UTF-8",
        "-Xlint:all", "-Werror", "-d", out, *options, *files)

def build(tmp):
    src = Path("app/src")
    if not JAR.is_file():
        raise SystemExit("Install platforms;android-25 and build-tools;34.0.0 in ANDROID_HOME")
    classes, tests = tmp / "classes", tmp / "tests"
    classes.mkdir()
    tests.mkdir()
    albums = java_catalog(tmp/"Albums.java", PKG)
    compile_java(tests, [next(src.rglob("Shelf.java")), "tests/ShelfTest.java",
                         next(src.rglob("Album.java")), albums, "tests/AlbumTest.java",
                         next(src.rglob("SpotlightMotion.java")), "tests/SpotlightMotionTest.java",
                         next(src.rglob("ProbeResult.java")), "tests/ProbeResultTest.java",
                         next(src.rglob("RenderMode.java")), "tests/RenderModeTest.java",
                         next(src.rglob("Bench.java")), "tests/BenchTest.java"])
    run(tool(JDK,"java"), "-cp", tests, PKG + ".SpotlightMotionTest")
    run(tool(JDK,"java"), "-cp", tests, PKG + ".ProbeResultTest")
    run(tool(JDK,"java"), "-cp", tests, PKG + ".RenderModeTest")
    run(tool(JDK,"java"), "-cp", tests, PKG + ".BenchTest")
    run(tool(JDK,"java"), "-cp", tests, PKG + ".AlbumTest")
    run(tool(JDK,"java"), "-cp", tests, PKG + ".ShelfTest")
    aapt, sign = tool(BT,"aapt2"), tool(BT,"apksigner")
    run(aapt, "compile", "--dir", "app/res", "-o", tmp/"res.zip")
    package = tmp/"base.apk"
    run(aapt, "link", "-I", JAR, "--manifest", "app/AndroidManifest.xml", tmp/"res.zip",
        "--min-sdk-version", "25", "--target-sdk-version", "28",
        "--version-code", "7", "--version-name", "0.3.1-preview", "-o", package)
    compile_java(classes, [albums, *sorted(src.rglob("*.java"))], "-classpath", JAR)
    with zipfile.ZipFile(tmp/"app.jar","w") as archive:
        for f in sorted(classes.rglob("*.class")):
            archive.write(f,f.relative_to(classes))
    run(tool(BT,"d8"), "--release", "--min-api", "25", "--lib", JAR,
        "--output", tmp, tmp/"app.jar")
    with zipfile.ZipFile(package,"a") as archive:
        archive.write(tmp/"classes.dex","classes.dex")
        for i,row in enumerate(SCENES):
            archive.write(ROOT/"scenes"/(row[0]+".webp"),f"assets/scenes/{i}.webp")
        for i in COLLECTIONS["uhd"]["order"]:
            image = ROOT/"scenes"/"uhd"/(SCENES[i][0]+".webp")
            with image.open("rb") as source:
                header = source.read(30)
            if (header[8:16] != b"WEBPVP8 " or header[26:30] != b"\x00\x0f\x70\x08"):
                raise ValueError(f"Expected a 3840x2160 VP8 WebP: {image.name}")
            archive.write(image, f"assets/uhd/{i}.webp")
        for name in ("Manrope_700Bold.ttf", "OFL.txt"):
            archive.write(ROOT/"third_party"/"manrope"/name, f"assets/fonts/{name}")
        archive.write("scenes/CREDITS.md","assets/CREDITS.md")
        archive.write("third_party/dumbtv/LICENSE","assets/dumbtv-LICENSE.txt")
    run(tool(BT,"zipalign"), "-f", "-p", "4", package, tmp/"aligned.apk")
    KEY.parent.mkdir(exist_ok=True, mode=0o700)
    APK.parent.mkdir(exist_ok=True)
    if not KEY.exists():
        run(tool(JDK,"keytool"), "-genkeypair", "-alias", "preview", "-keystore", KEY,
            "-storepass", "android", "-keypass", "android", "-keyalg", "RSA",
            "-keysize", "2048", "-validity", "3650", "-dname", "CN=SummitTV Local Preview")
        if not WIN:
            KEY.chmod(0o600)
    staged = tmp/"preview.apk"
    run(sign, "sign", "--ks", KEY, "--ks-pass", "pass:android", "--key-pass", "pass:android",
        "--v4-signing-enabled", "false", "--out", staged, tmp/"aligned.apk")
    run(sign, "verify", "--verbose", staged)
    dump = subprocess.check_output([str(aapt), "dump", "xmltree", str(staged),
                                    "--file","AndroidManifest.xml"],text=True)
    if len(re.findall("E: uses-permission",dump))!=1 or "android.permission.INTERNET" not in dump:
        raise SystemExit("Expected only the weather network permission")
    for pattern in [r"E: (service|receiver|provider)\b",
                    r"android.intent.category.HOME", r"android.intent.action.BOOT_COMPLETED"]:
        if re.search(pattern, dump):
            raise SystemExit("Unexpected integration or permission in preview manifest")
    if "io.github.gavin1802.summittv.lab" not in dump or PKG + ".Home" not in dump or "android.intent.category.LEANBACK_LAUNCHER" not in dump:
        raise SystemExit("Wrong package or missing TV entry point")
    staged.replace(APK)
    print(f"Verified {APK.name} ({APK.stat().st_size} bytes)")

if __name__ == "__main__":
    (ROOT/"build").mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir=ROOT/"build") as temp:
        build(Path(temp))
