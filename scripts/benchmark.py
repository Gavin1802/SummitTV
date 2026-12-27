"""Collect a SummitTV Lab report or compare two runs on the same target."""
import argparse
import csv
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys

REMOTE = '/sdcard/Android/data/io.github.gavin1802.summittv.lab/files/summit-benchmark.json'
CONTEXT = ('device', 'api', 'workload', 'hz', 'display', 'view')
STAGES = ['NAVIGATION','RAPID','SPOTLIGHT','WALLPAPERS','IDLE','WAKE']


def read_report(data):
    report = json.loads(data)
    if report['workload'] != 'shelf-1' or [r['stage'] for r in report['stages']] != STAGES:
        raise ValueError('Unexpected workload or stage order')
    return report


def collect(serial, output):
    adb = shutil.which('adb') or str(Path(os.environ.get('LOCALAPPDATA', '')) /
                                   'Android/Sdk/platform-tools/adb.exe')
    data = subprocess.check_output([adb, '-s', serial, 'exec-out', 'cat', REMOTE], timeout=20)
    report = read_report(data)
    with output.open('xb') as target:
        target.write(data)
    print('Saved', report['version'], report['device'], report.get('activeMode','legacy'), 'to', output)


def compare(a, b, out):
    changed = [key for key in CONTEXT if a[key] != b[key]]
    if changed:
        raise ValueError('Different run conditions: ' + ', '.join(changed))
    if a['timestamp'] == b['timestamp']:
        raise ValueError('Same run twice. Collect a new run before comparing.')
    for report in (a, b):
        if report.get("renderInvalid"):
            raise ValueError("Renderer changed or 4K path incomplete. Repeat the benchmark.")
        if report['endRateChanged'] or report['loadedPhotos'] != 11 or report['hz'] <= 0:
            raise ValueError('Refresh rate or photo count invalid. Repeat the benchmark.')
    writer = csv.writer(out)
    writer.writerow(['stage','before_p95_ms','after_p95_ms','change_ms',
                     'before_over_pct','after_over_pct','before_heap_MiB','after_heap_MiB',
                     'before_requested','after_requested','before_active','after_active',
                     'before_PSS_MiB','after_PSS_MiB','before_photos_MiB','after_photos_MiB',
                     'before_surface_posts','after_surface_posts','quality'])
    for old, new in zip(a['stages'], b['stages']):
        pair = (old,new)
        incomplete = any(r['frames'] <= 0 or r['missedReports'] or r['p95Ns'] is None for r in pair)
        surface_only = old['stage'] in ('WALLPAPERS','IDLE','WAKE') and any(
            r.get('activeMode')=='BALANCED' for r in (a,b))
        # FrameMetrics covers the app window only. Never label a separate surface as faster.
        if incomplete:
            timing = ['']*5
        else:
            timing = [round(old['p95Ns']/1e6,3), round(new['p95Ns']/1e6,3),
                      '' if surface_only else round((new['p95Ns']-old['p95Ns'])/1e6,3),
                      *[round(100*r['overBudget']/r['frames'],2) for r in pair]]
        quality = 'incomplete' if incomplete else 'window only' if surface_only else 'ok'
        writer.writerow([old['stage'], *timing,
                         *[round(r['sampledHeapBytes']/1048576,2) for r in pair],
                         *[r.get(key,'legacy') for key in ('requestedMode','activeMode') for r in (a,b)],
                         *[round(r[key]/1048576,2) if r.get(key) is not None else ''
                           for key in ('sampledPssBytes','peakPhotoBytes') for r in pair],
                         *[r.get('surfacePosts','') for r in pair], quality])


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest='command',required=True)
    get = sub.add_parser('collect')
    get.add_argument('serial')
    get.add_argument('output',type=Path)
    diff = sub.add_parser('compare')
    diff.add_argument('before',type=Path)
    diff.add_argument('after',type=Path)
    args = parser.parse_args()
    try:
        if args.command == 'collect':
            collect(args.serial,args.output)
        else:
            compare(read_report(args.before.read_bytes()),read_report(args.after.read_bytes()),sys.stdout)
    except (ValueError, KeyError, TypeError, OSError, subprocess.SubprocessError) as exc:
        parser.error(str(exc))
