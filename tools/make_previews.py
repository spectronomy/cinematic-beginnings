"""Builds the settings-screen previews from autotest screenshots.

Record first:  gradlew runAutotest -Pscenes=all -Pfps=12
Then run:      python tools/make_previews.py <run-autotest/screenshots>
Writes textures/gui/preview/<scene>.webp (a smooth clip of the scene's key moment, played at the film's own speed)
and still .png close-ups for the presentation options.
"""
import os
import re
import sys
from PIL import Image

SRC = sys.argv[1]
OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'cinematic_beginning', 'textures', 'gui', 'preview')
os.makedirs(OUT, exist_ok=True)
SIZE = (320, 180)
FPS = 12

# scene -> (screenshot prefix of the autotest case, start and end of the clip in film seconds)
CLIPS = {
    'awakening': ('1_awakening_awakening', 8.0, 16.0),
    'lastpassenger': ('3_lastpassenger_lastpassenger', 5.0, 13.0),
    'intotheunknown': ('4_intotheunknown_intotheunknown', 1.5, 9.5),
    'firstcreation': ('5_firstcreation_firstcreation', 7.0, 15.0),
    'longjourney': ('6_longjourney_longjourney', 5.5, 13.5),
    'unexpectedfriend': ('9_unexpectedfriend_unexpectedfriend', 5.5, 13.5),
    'worldforgotten': ('10_worldforgotten_worldforgotten', 2.0, 10.0),
    'someonewashere': ('11_someonewashere_someonewashere', 3.0, 11.0),
    'newchapter': ('12_newchapter_newchapter', 1.5, 10.5),
}
# presentation stills: name -> (prefix, film second, crop box in the 1280x720 frame or None for the whole frame)
STILLS = {
    'letterbox': ('3_lastpassenger_lastpassenger', 12, None),
    'subtitles': ('6_longjourney_longjourney', 22, (320, 360, 960, 720)),
    'skip': ('3_lastpassenger_lastpassenger', 3, (700, 380, 1280, 706)),
    'blinking': ('0_awakening_awakening', 19, (300, 190, 940, 550)),
}

NAME = re.compile(r'^(.*)_(\d+\.\d+)\.png$')
files = {}
for f in os.listdir(SRC):
    m = NAME.match(f)
    if m:
        files.setdefault(m.group(1), []).append((float(m.group(2)), f))

for scene, (prefix, t0, t1) in CLIPS.items():
    shots = sorted(s for s in files.get(prefix, []) if t0 <= s[0] <= t1)
    assert len(shots) > FPS, (scene, len(shots))
    frames = [Image.open(os.path.join(SRC, f)).convert('RGB').resize(SIZE, Image.LANCZOS) for _, f in shots]
    path = os.path.join(OUT, scene + '.webp')
    span = shots[-1][0] - shots[0][0]
    ms = int(round(1000 * span / max(1, len(frames) - 1)))  # real time per frame: the clip plays at the film's speed
    frames[0].save(path, save_all=True, append_images=frames[1:], duration=ms, loop=0, quality=58, method=6, minimize_size=True)
    print(f'{scene}: {len(frames)} frames over {span:.1f} s = {1000 / ms:.1f} fps, {os.path.getsize(path) // 1024} KB')

for name, (prefix, at, box) in STILLS.items():
    _, frame = min(files[prefix], key=lambda s: abs(s[0] - at))
    im = Image.open(os.path.join(SRC, frame)).convert('RGB')
    if box:
        im = im.crop(box)
    im.resize((384, 216), Image.LANCZOS).save(os.path.join(OUT, name + '.png'), optimize=True)
print('stills', len(STILLS))
