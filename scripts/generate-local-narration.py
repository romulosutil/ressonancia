"""Offline Kokoro clips with measured sentence cues for the native Android scenes.

Uses the free local voice path from extreme-motion-design. No hosted services.
Pass --audition for only the opening clip. Model cache may be set with KOKORO_DIR.
Pass --only id1,id2 to render just those clips; the manifest and NarrationAssets.kt are
merged (other clips keep their recorded cues and files untouched).
A line is a caption string or {"text": caption, "speak": respelling read only by the TTS}.
Dependencies: kokoro-onnx==0.4.7, soundfile, numpy; FFmpeg for the delivery mix.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import time

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / '.tooling/tts-libs'))
import numpy as np
import soundfile as sf
from kokoro_onnx import Kokoro

args = argparse.ArgumentParser()
args.add_argument('--audition', action='store_true')
args.add_argument('--only', default='', help='comma-separated clip ids to render; others are kept')
args = args.parse_args()
only = [i for i in args.only.split(',') if i]
work = ROOT / '.tooling/narration-local'
work.mkdir(parents=True, exist_ok=True)
(work / 'tmp').mkdir(exist_ok=True)
tempfile.tempdir = str(work / 'tmp')
out = ROOT / 'android/app/src/main/res/raw'
script = json.loads((ROOT / 'scripts/narration-script.json').read_text(encoding='utf-8'))
cache = Path(os.environ.get('KOKORO_DIR', Path.home() / '.cache/motion-design/kokoro'))
k = Kokoro(str(cache / 'kokoro-v1.0.onnx'), str(cache / 'voices-v1.0.bin'))
known = [c['id'] for c in script['clips']]
missing = [i for i in only if i not in known]
if missing:
    sys.exit('unknown clip ids: ' + ', '.join(missing))
if args.audition:
    selected = script['clips'][:1]
elif only:
    selected = [c for c in script['clips'] if c['id'] in only]
else:
    selected = script['clips']
manifest_path = work / 'manifest.json'
previous = {}
if only and manifest_path.exists():
    previous = {c['id']: c for c in json.loads(manifest_path.read_text(encoding='utf-8'))}
manifest = []
for clip in selected:
    started = time.monotonic()
    arrays, cues, cursor, sr = [], [], 0, 24000
    for line in clip['lines']:
        caption, spoken = (line, line) if isinstance(line, str) else (line['text'], line.get('speak', line['text']))
        # Each sentence has a real measured interval; no estimated word alignment.
        samples, sr = k.create(spoken, voice=script['voice'], speed=script['speed'], lang=script['language'])
        arrays.append(samples)
        cues.append({'text': caption, 'startMs': round(cursor / sr * 1000), 'endMs': round((cursor + len(samples)) / sr * 1000)})
        gap = np.zeros(round(sr * .28), dtype=np.float32)
        arrays.append(gap)
        cursor += len(samples) + len(gap)
    dry = work / (clip['id'] + '-dry.wav')
    sf.write(dry, np.concatenate(arrays), sr)
    delivered = out / ('narr_' + clip['id'] + '.ogg')
    subprocess.run(['ffmpeg', '-hide_banner', '-loglevel', 'error', '-y', '-i', str(dry),
                    '-af', 'highpass=f=65,equalizer=f=160:t=q:w=0.8:g=1.5,acompressor=threshold=0.12:ratio=2.2:attack=12:release=140,loudnorm=I=-17:TP=-2:LRA=8',
                    '-ar', '24000', '-ac', '1', '-c:a', 'libvorbis', '-q:a', '5', str(delivered)], check=True)
    duration = float(subprocess.check_output(['ffprobe', '-v', 'error', '-show_entries', 'format=duration', '-of', 'csv=p=0', str(delivered)], text=True).strip())
    manifest.append({'id': clip['id'], 'durationMs': round(duration * 1000), 'lines': cues,
                     'sha256': hashlib.sha256(delivered.read_bytes()).hexdigest()})
    print(clip['id'], round(duration, 2), 'seconds; generated in', round(time.monotonic() - started, 2), 'seconds', flush=True)

if only:
    # Merge: rendered clips replace their entries, the rest stay as recorded, in script order.
    fresh = {c['id']: c for c in manifest}
    merged = {**previous, **fresh}
    manifest = [merged[i] for i in known if i in merged] + [c for i, c in merged.items() if i not in known]
(work / ('audition.json' if args.audition else 'manifest.json')).write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding='utf-8')
if args.audition:
    subprocess.run(['ffmpeg', '-hide_banner', '-loglevel', 'error', '-y', '-i', str(out / 'narr_tavern.ogg'),
                    '-i', str(out / 'music_solvarra_loop.ogg'), '-filter_complex',
                    '[1:a]volume=0.11[bed];[0:a][bed]amix=inputs=2:duration=first:normalize=0,alimiter=limit=0.89:level=false',
                    str(ROOT / 'entregas/previa-mestre-0.1.3.mp3')], check=True)
else:
    # Generated catalogue references only packaged raw resources; no filename discovery.
    lines = ['package br.com.ressonancia.prototype.ui', '', 'import br.com.ressonancia.prototype.R', '',
             'internal object NarrationAssets {', '    val clips: Map<String, NarrationClip> = mapOf(']
    for clip in manifest:
        lines.append(f'        "{clip["id"]}" to NarrationClip("{clip["id"]}", R.raw.narr_{clip["id"]}, {clip["durationMs"]}, listOf(')
        for cue in clip['lines']:
            text = json.dumps(cue['text'], ensure_ascii=False)
            lines.append(f'            NarrationLine({cue["startMs"]}, {cue["endMs"]}, {text}),')
        lines.append('        )),')
    lines += ['    )', '}']
    (ROOT / 'android/app/src/main/kotlin/br/com/ressonancia/prototype/ui/NarrationAssets.kt').write_text('\n'.join(lines) + '\n', encoding='utf-8')
