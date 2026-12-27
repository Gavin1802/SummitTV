"""Offer a validated settings profile to one already-authorized Android TV device."""
import argparse
import base64
import json
import math
import os
from pathlib import Path
import shutil
import subprocess
from catalog import COLLECTIONS, SCENES

ACTIVITY = "io.github.gavin1802.summittv.lab/io.github.gavin1802.summittv.preview.Home"
FIELDS = {"version":[2], "scene":range(len(SCENES)), "interval":[0,30,60,300,900],
          "delay":[0,15,60,120,300], "duration":[0,1000,2000,3000]}

def encode(raw):
    if len(raw)>4096:
        raise ValueError("Profile too large")
    p=json.loads(raw)
    if not isinstance(p,dict) or set(p)-{"collection"}!=set(FIELDS)|{"drift","sound","mode","unit","place"}:
        raise ValueError("Export a fresh profile from Customize")
    for name,values in FIELDS.items():
        if type(p[name]) is not int or p[name] not in values:
            raise ValueError("Invalid "+name)
    collection=p.get("collection","all")
    if (not isinstance(collection,str) or collection not in COLLECTIONS
            or p["scene"] not in COLLECTIONS[collection]["order"]):
        raise ValueError("Invalid photo collection or opening scene")
    if p["unit"] not in ["F","C"] or p["mode"] not in ["off","demo","live"]:
        raise ValueError("Invalid weather format")
    if any(type(p[k]) is not bool for k in ["drift","sound"]):
        raise ValueError("Invalid toggle")
    place=p["place"]
    if p["mode"]=="live":
        if not isinstance(place,dict) or set(place)!={"name","lat","lon"}:
            raise ValueError("A city is required")
        if not isinstance(place["name"],str) or not 1<=len(place["name"])<=85 or not place["name"].isprintable():
            raise ValueError("Invalid city")
        for name,limit in [("lat",90),("lon",180)]:
            n=place[name]
            if type(n) not in (int,float) or not math.isfinite(n) or abs(n)>limit:
                raise ValueError("Invalid city coordinates")
    elif place is not None:
        raise ValueError("Remove location when weather is disabled")
    data=json.dumps(p,ensure_ascii=False,separators=(',',':')).encode('utf-8')
    return base64.urlsafe_b64encode(data).decode('ascii').rstrip('=')

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--legacy',action='store_true',help='Target the separate 0.2.1 preview')
    parser.add_argument('profile',type=Path)
    parser.add_argument('--serial',required=True,help='Exact serial from adb devices')
    parser.add_argument('--adb',help='Path to Android SDK platform-tools adb executable')
    args=parser.parse_args()
    try:
        value=encode(args.profile.read_bytes())
    except (OSError,ValueError) as error:
        parser.error(str(error))
    adb=args.adb or shutil.which('adb')
    if not adb and os.environ.get('LOCALAPPDATA'):
        adb=str(Path(os.environ['LOCALAPPDATA'])/'Android/Sdk/platform-tools/adb.exe')
    if not adb or not Path(adb).is_file():
        parser.error("Set --adb to the path of your SDK platform-tools adb")
    target=[adb,'-s',args.serial]
    state=subprocess.run([*target,'get-state'],capture_output=True,text=True,timeout=12)
    if state.returncode or state.stdout.strip()!='device':
        parser.error('Target unavailable. Check adb devices and authorize the correct device first.')
    activity = "io.github.gavin1802.summittv.preview/.Home" if args.legacy else ACTIVITY
    result=subprocess.run([*target,'shell','am','start','-W','-n',activity,'--es','summitProfile',value],
                          capture_output=True,text=True,timeout=25)
    if result.returncode or 'Error' in result.stdout+result.stderr or 'Status: ok' not in result.stdout:
        parser.error('Could not confirm delivery. Check the target and preview version.')
    print('Review the settings on the TV or emulator. Select Apply there to save them.')

if __name__=="__main__":
    main()
