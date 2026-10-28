"""Embed the remaining seven original selection_enhance facing PSS variants."""
import argparse
import copy
import hashlib
import json
from pathlib import Path
import tempfile
import zipfile
from import_jx3_ui import build_pack

PREFIX = 'assets/mirror_moon_engine/'


def embed(source, previous, output):
    files = {p.relative_to(source).as_posix().lower(): p for p in source.rglob('*') if p.is_file()}
    mapping = dict(clientVersion='1.5.0.9976', sprites={}, layouts=[], particleSources={})
    for angle in (30, 60, 90, 135, 180):
        for hollow in (False, True):
            if not hollow and angle < 135:
                continue
            name = f'j_角色箭头面向空_{angle}.pss' if hollow else f'j_角色箭头面向_{angle}°.pss'
            logical = 'data/source/other/hd特效/其他/pss/' + name
            path = files[logical].relative_to(source).as_posix()
            mapping['layouts'].append(path)
            mapping['particleSources']['target/facing/' + ('hollow/' if hollow else '') + str(angle)] = path
            texture = f'j_角色箭头空{"01" if angle == 60 else "02"}_{angle}.dds' if hollow else f'j_角色箭头02_{angle}.dds'
            mapping['sprites'][f'world/direction_{"hollow_" if hollow else ""}{angle}'] = dict(source=files[
                'data/source/other/特效/贴图/qt_其他/' + texture].relative_to(source).as_posix())
    for angle in (135, 180):
        mapping['sprites'][f'world/facing_pattern_{angle}'] = dict(source=files[
            f'data/source/other/特效/贴图/qt_其他/j_角色箭头花纹_{angle}.dds'].relative_to(source).as_posix())
    with tempfile.TemporaryDirectory(prefix='facing-variants-', dir=output.parent) as temporary:
        small = Path(temporary) / 'original.zip'
        build_pack(source, mapping, small)
        with zipfile.ZipFile(previous) as old, zipfile.ZipFile(small) as extra:
            manifest = PREFIX + 'ui/jx3_skin.json'
            skin, added = json.loads(old.read(manifest)), json.loads(extra.read(manifest))
            for name in ('sprites', 'particles'):
                if set(skin[name]) & set(added[name]):
                    raise ValueError('Original facing alias already exists: ' + name)
                skin[name].update(added[name])
            replacements = {manifest: json.dumps(skin, ensure_ascii=False, indent=2).encode()}
            additions = {}
            for name in extra.namelist():
                if name in (manifest, 'pack.mcmeta'):
                    continue
                data = extra.read(name)
                if name in old.namelist():
                    if ('/textures/' in name or '/source_layouts/' in name) and old.read(name) != data:
                        raise ValueError('Original asset conflict: ' + name)
                    if name.endswith('jx3_provenance.json'):
                        additions[PREFIX + 'ui/jx3_facing_variants_sources.json'] = data
                else:
                    additions[name] = data
            # Keep an explicit mapping even if the importer's provenance filename changes.
            additions[PREFIX + 'ui/jx3_facing_variants_mapping.json'] = json.dumps(mapping, ensure_ascii=False, indent=2).encode()
            with zipfile.ZipFile(output, 'x') as target:
                target.comment = old.comment
                for info in old.infolist():
                    target.writestr(copy.copy(info), replacements.get(info.filename, old.read(info.filename)))
                for name, data in additions.items():
                    target.writestr(name, data, compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output), bytes=output.stat().st_size,
                sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
                newVariants=list(mapping['particleSources']), sprites=list(mapping['sprites']), originalLuaExecuted=False)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ('source', 'previous', 'output'):
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(embed(args.source, args.previous, args.output), ensure_ascii=False, indent=2))
