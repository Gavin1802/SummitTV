"""Synthetic host tests. No device measurements."""
import copy
import csv
import io
import sys
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'scripts'))
from benchmark import STAGES, compare

baseline = dict(workload='shelf-1', device='sample', api=30, display='4K', view='1080p', hz=60,
                loadedPhotos=11, timestamp=1, endRateChanged=False,
                stages=[dict(stage=s, frames=10, missedReports=0, overBudget=2,
                             p95Ns=18000000, sampledHeapBytes=10485760) for s in STAGES])
trial = copy.deepcopy(baseline)
trial['timestamp'] = 2
trial['stages'][0].update(p95Ns=11000000,overBudget=0)
trial['stages'][1].update(missedReports=2)
trial['stages'][2].update(frames=0,p95Ns=None)
out = io.StringIO()
compare(baseline,trial,out)
rows = list(csv.reader(io.StringIO(out.getvalue())))
assert len(rows)==7 and rows[1][3:6]==['-7.0','20.0','0.0']
assert rows[2][-1]==rows[3][-1]=='incomplete'
for change in [dict(workload='new'),dict(hz=120),dict(timestamp=1),dict(view='4K'),
               dict(endRateChanged=True),dict(loadedPhotos=10)]:
    try:
        compare(baseline,{**trial,**change},io.StringIO())
    except ValueError:
        continue
    raise AssertionError(change)
print('CSV, missing samples, duplicate reports and incompatible comparisons passed.')
