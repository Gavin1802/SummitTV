"""Profile format and command transport tests. These use no TV or ADB connection."""
import sys
import json
import base64
import re
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parents[1]/'scripts'))
from send_profile import encode

profile=dict(version=2,scene=15,interval=30,delay=60,duration=2000,drift=True,sound=False,
             mode='live',unit='F',place={'name':'Test City','lat':45.01,'lon':-107.5})
encoded=encode(json.dumps(profile))
assert re.fullmatch('[A-Za-z0-9_-]+',encoded)
assert json.loads(base64.urlsafe_b64decode(encoded+'==='))==profile
for bad in [dict(scene=-1),dict(scene=16),dict(delay=True),dict(duration=7),dict(mode='off'),
            dict(place=dict(profile['place'],lat=91)),dict(version=1),dict(command="unexpected")]:
    try:
        encode(json.dumps({**profile,**bad}))
    except ValueError:
        continue
    raise AssertionError(bad)
print('Profile round trip and eight rejection cases passed.')
