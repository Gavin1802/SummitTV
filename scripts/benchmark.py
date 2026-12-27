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
    print('Saved', report['version'], report['device'], 'to', output)


def compare(a, b, out):
    changed = [key for key in CONTEXT if a[key] != b[key]]
    if changed:
        raise ValueError('Different run conditions: ' + ', '.join(changed))
    if a['timestamp'] == b['timestamp']:
        raise ValueError('Same run twice. Collect a new run before comparing.')
    for report in (a, b):
        if report['endRateChanged'] or report['loadedPhotos'] != 11 or report['hz'] <= 0:
            raise ValueError('Refresh rate or photo count invalid. Repeat the benchmark.')
    writer = csv.writer(out)
    writer.writerow(['stage','before_p95_ms','after_p95_ms','change_ms',
                     'before_over_pct','after_over_pct','before_heap_MiB','after_heap_MiB','quality'])
    for old, new in zip(a['stages'], b['stages']):
        if any(r['frames'] <= 0 or r['missedReports'] or r['p95Ns'] is None for r in (old,new)):
            writer.writerow([old['stage']] + ['']*7 + ['incomplete'])
            continue
        writer.writerow([old['stage'], round(old['p95Ns']/1e6,3), round(new['p95Ns']/1e6,3),
                         round((new['p95Ns']-old['p95Ns'])/1e6,3),
                         *[round(100*r['overBudget']/r['frames'],2) for r in (old,new)],
                         *[round(r['sampledHeapBytes']/1048576,2) for r in (old,new)], 'ok'])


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
