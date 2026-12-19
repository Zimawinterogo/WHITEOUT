#!/usr/bin/env python3
"""Read-only release check for WHITEOUT and Echo. Python 3.9+, stdlib only."""
import argparse
import hashlib
import json
import sys
import zipfile
from collections import Counter
from pathlib import Path

REQUIRED = {
    'whiteout': (
        'dev/whiteout/power/SignalStory.class',
        'dev/whiteout/power/LakeStory.class',
        'dev/whiteout/power/PowerDevices.class',
        'dev/whiteout/power/MomentView.class',
        'dev/whiteout/power/MomentPropModels.class',
        *(f'assets/whiteout/textures/gui/photos/photo_{name}.png'
          for name in ('porch_evening', 'pier_east', 'pier_west')),
        *(f'assets/whiteout/textures/gui/field/{name}.png'
          for name in ('keycap', 'canvas', 'paper', 'slate', 'steel', 'oxide', 'cork')),
        *(f'assets/whiteout/textures/prop/{name}.png'
          for name in ('old_telephone', 'chessboard', 'story_props_atlas')),
        'whiteout-visual.mixins.json', 'whiteout-visual-refmap.json',
        *(f'assets/whiteout/sounds/zone_score_{i}.ogg' for i in range(1, 8)),
    ),
    'whiteout_echo': (
        'dev/whiteout/echo/Echo.class',
        'dev/whiteout/echo/ReflectionScene.class',
        'dev/whiteout/echo/mixin/StoryMixin.class',
        'dev/whiteout/echo/mixin/EchoMixin.class',
        'echo.mixins.json', 'echo-refmap.json',
    ),
}


def digest(path):
    h = hashlib.sha256()
    with path.open('rb') as f:
        for block in iter(lambda: f.read(1024 * 1024), b''):
            h.update(block)
    return h.hexdigest()


def metadata(z):
    data = json.loads(z.read('fabric.mod.json'))
    if not isinstance(data, dict):
        raise ValueError('fabric.mod.json must be an object')
    return data


def inspect(path, mod_id, version):
    errors = []
    try:
        with zipfile.ZipFile(path) as z:
            entries = Counter(z.namelist())
            for name, count in entries.items():
                if count > 1 and not name.endswith('/'):
                    errors.append(f'{path.name}: duplicate entry {name}')
            damaged = z.testzip()
            if damaged:
                errors.append(f'{path.name}: CRC failure in {damaged}')
            data = metadata(z)
            if data.get('id') != mod_id:
                errors.append(f'{path.name}: expected id {mod_id}, got {data.get("id")}')
            if data.get('version') != version:
                errors.append(f'{path.name}: expected version {version}, got {data.get("version")}')
            if mod_id == 'whiteout':
                for name in entries:
                    if name.startswith(('assets/whiteout/models/', 'assets/whiteout/blockstates/')) and name.endswith('.json'):
                        try:
                            json.loads(z.read(name))
                        except ValueError as exc:
                            errors.append(f'{name}: {exc}')
                atlas = json.loads(z.read('assets/minecraft/atlases/blocks.json'))
                sprites = {s.get('resource') for s in atlas['sources'] if s.get('type') == 'single'}
                for prop in ('old_telephone', 'chessboard', 'story_props_atlas'):
                    if f'whiteout:prop/{prop}' not in sprites or f'assets/whiteout/textures/prop/{prop}.png' not in entries:
                        errors.append(f'Unregistered or missing story texture: {prop}')
            for name in REQUIRED[mod_id]:
                if name not in entries:
                    errors.append(f'{path.name}: missing {name}')
                else:
                    with z.open(name) as f:
                        prefix = f.read(4)
                    if not prefix:
                        errors.append(f'{path.name}: empty {name}')
                    elif name.endswith('.class') and prefix != b'\xca\xfe\xba\xbe':
                        errors.append(f'{path.name}: invalid class header {name}')
                    elif name.endswith('.png') and prefix != b'\x89PNG':
                        errors.append(f'{path.name}: invalid PNG header {name}')
                    elif name.endswith('.ogg') and prefix != b'OggS':
                        errors.append(f'{path.name}: invalid OGG header {name}')
        return digest(path), errors
    except (OSError, ValueError, KeyError, RuntimeError, zipfile.BadZipFile) as exc:
        errors.append(f'{path}: {exc}')
        return None, errors


def installed(mods, hashes):
    errors = []
    found = {mod_id: [] for mod_id in hashes}
    if not mods.is_dir():
        return [f'not a mods directory: {mods}']
    for path in sorted(mods.iterdir()):
        if not path.is_file() or path.suffix.lower() != '.jar':
            continue
        try:
            with zipfile.ZipFile(path) as z:
                if 'fabric.mod.json' not in z.namelist():
                    continue
                mod_id = metadata(z).get('id')
            if isinstance(mod_id, str) and mod_id in found:
                found[mod_id].append(path)
        except (OSError, ValueError, KeyError, RuntimeError, zipfile.BadZipFile) as exc:
            errors.append(f'{path.name}: cannot inspect installed JAR: {exc}')
    for mod_id, paths in found.items():
        if len(paths) != 1:
            errors.append(f'{mod_id}: expected one installed JAR, found {len(paths)}: ' + ', '.join(p.name for p in paths))
        elif hashes[mod_id] is not None:
            try:
                if digest(paths[0]) != hashes[mod_id]:
                    errors.append(f'{paths[0].name}: installed SHA-256 differs from release candidate')
            except OSError as exc:
                errors.append(f'{paths[0]}: {exc}')
    return errors


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('whiteout', type=Path, help='fresh complete Whiteout JAR (not overlay)')
    parser.add_argument('echo', type=Path, help='fresh Echo JAR')
    parser.add_argument('--whiteout-version', required=True)
    parser.add_argument('--echo-version', required=True)
    parser.add_argument('--mods', type=Path, action='append', default=[], help='installed mods folder; repeat for both installations')
    args = parser.parse_args()
    hashes, errors = {}, []
    for mod_id, path, version in [('whiteout', args.whiteout, args.whiteout_version), ('whiteout_echo', args.echo, args.echo_version)]:
        hashes[mod_id], problems = inspect(path, mod_id, version)
        errors.extend(problems)
        print(f'{mod_id}: {hashes[mod_id] or "unreadable"}  {path}')
    for mods in args.mods:
        errors.extend(f'{mods}: {error}' for error in installed(mods, hashes))
    for error in errors:
        print('ERROR: ' + error, file=sys.stderr)
    print(f'Release preflight: {len(errors)} error(s); not a Minecraft runtime test')
    return int(bool(errors))


if __name__ == '__main__':
    sys.exit(main())
