"""Embed standalone FreeType C libraries and original font descriptors in the one UI archive."""
import argparse
from concurrent.futures import ThreadPoolExecutor
import hashlib
import json
from pathlib import Path
import urllib.request
import zipfile
import io
from map_jx3_fonts import font_schemes, font_geometry

VERSION = '3.3.2'
PLATFORMS = {'macos': 'macos-x64', 'macos-arm64': 'macos-arm64',
             'windows': 'windows-x64', 'windows-x86': 'windows-x86', 'windows-arm64': 'windows-arm64',
             'linux': 'linux-x64', 'linux-arm32': 'linux-arm32', 'linux-arm64': 'linux-arm64'}


def download(classifier, cache):
    name = f'lwjgl-freetype-{VERSION}-natives-{classifier}.jar'
    url = f'https://repo.maven.apache.org/maven2/org/lwjgl/lwjgl-freetype/{VERSION}/{name}'
    path = cache/name
    if not path.exists():
        path.write_bytes(urllib.request.urlopen(url, timeout=45).read())
    data = path.read_bytes()
    expected = urllib.request.urlopen(url+'.sha1', timeout=45).read().decode().strip()
    if hashlib.sha1(data).hexdigest() != expected:
        raise ValueError('Maven archive checksum mismatch')
    with zipfile.ZipFile(io.BytesIO(data)) as archive:
        names = [n for n in archive.namelist() if not n.startswith('META-INF/') and n.endswith(('.dll', '.so', '.dylib'))]
        if len(names) != 1:
            raise ValueError('Unexpected FreeType native archive')
        content = archive.read(names[0])
        target = 'native/freetype/' + PLATFORMS[classifier] + '/' + names[0].split('/')[-1].lower()
    return PLATFORMS[classifier], dict(resource=target, sha256=hashlib.sha256(content).hexdigest(),
                                     source=url, archiveSHA256=hashlib.sha256(data).hexdigest()), content


def embed(source, previous, output, cache):
    if output.exists():
        raise FileExistsError(output)
    cache.mkdir(parents=True, exist_ok=True)
    entries = {}
    runtime = dict(format=1, freetype='2.13.0', distribution='LWJGL3.3.2 standalone native C library; no Java LWJGL3.3.2 binding', platforms={})
    with ThreadPoolExecutor(max_workers=4) as pool:
        for platform, record, content in pool.map(lambda value: download(value, cache), PLATFORMS):
            runtime['platforms'][platform] = record
            entries['assets/mirror_moon_engine/'+record['resource']] = content
    for name in ['FTL.TXT', 'LICENSE.TXT']:
        path = 'docs/'+name if name == 'FTL.TXT' else name
        url = 'https://raw.githubusercontent.com/freetype/freetype/VER-2-13-0/'+path
        entries['assets/mirror_moon_engine/native/freetype/licenses/'+name.lower()] = urllib.request.urlopen(url, timeout=45).read()
    entries['assets/mirror_moon_engine/native/freetype/notice.txt'] = b'Portions of this software are copyright (c) 1996-2023 The FreeType Project (www.freetype.org). All rights reserved.\nFreeType is distributed under the FreeType License; see licenses/ftl.txt.\n'
    entries['assets/mirror_moon_engine/native/freetype/runtime.json'] = json.dumps(runtime, indent=2).encode()
    faces = {}
    for scheme in font_schemes(source).values():
        path = source/scheme['source']
        sha = hashlib.sha256(path.read_bytes()).hexdigest()
        metrics = font_geometry(path)
        faces['mirror_moon_engine:'+sha+'.ttf'] = dict(sha256=sha, units=metrics['units'],
                                                      ascent=metrics['ascent'], descent=metrics['descent'])
    entries['assets/mirror_moon_engine/ui/jx3_native_fonts.json'] = json.dumps(dict(format=1, faces=faces), indent=2).encode()
    with zipfile.ZipFile(previous) as old, zipfile.ZipFile(output, 'x') as new:
        if set(entries) & set(old.namelist()):
            raise ValueError('Native font resources already exist')
        new.comment = old.comment
        for info in old.infolist():
            new.writestr(info, old.read(info.filename))
        for name, content in entries.items():
            new.writestr(name, content, compress_type=zipfile.ZIP_DEFLATED)
    return dict(archive=str(output), bytes=output.stat().st_size, sha256=hashlib.sha256(output.read_bytes()).hexdigest(),
                addedEntries=sorted(entries), previousEntriesByteIdentical=True, nativePlatforms=runtime['platforms'])


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ['source', 'previous', 'output', 'cache']:
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    print(json.dumps(embed(args.source, args.previous, args.output, args.cache), indent=2))
