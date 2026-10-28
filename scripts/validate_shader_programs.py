#!/usr/bin/env python3
"""Compile and link packaged Minecraft core shaders with Khronos glslang.

Requires glslangValidator on PATH (Homebrew: brew install glslang).
Supply the mod JAR and the matching vanilla Minecraft client JAR; Minecraft's
moj_import directives are expanded from those archives before compilation.
"""

import argparse
import json
from pathlib import Path, PurePosixPath
import re
import shutil
import subprocess
import tempfile
from zipfile import ZipFile


IMPORT = re.compile(r'^\s*#moj_import\s+([<"])([^>"]+)[>"]\s*$', re.MULTILINE)
# GLSL 1.50 section 3.6. Some compilers accept these names as an extension,
# while strict drivers reject them. Check declarations as well as compiling.
RESERVED_150 = set('''common partition active asm class union enum typedef template
this packed goto inline noinline volatile public static extern external interface
long short double half fixed unsigned superp input output hvec2 hvec3 hvec4
dvec2 dvec3 dvec4 fvec2 fvec3 fvec4 sampler3DRect filter image1D image2D image3D
imageCube iimage1D iimage2D iimage3D iimageCube uimage1D uimage2D uimage3D
uimageCube image1DArray image2DArray iimage1DArray iimage2DArray uimage1DArray
uimage2DArray image1DShadow image2DShadow image1DArrayShadow image2DArrayShadow
imageBuffer iimageBuffer uimageBuffer sizeof cast namespace using row_major'''.split())


def check_reserved_identifiers(source, path):
    code = re.sub(r'/\*.*?\*/|//[^\r\n]*', '', source, flags=re.DOTALL)
    # Overlapping pairs also handle qualifiers and user-defined declaration types.
    for match in re.finditer(r'(?=\b[A-Za-z_]\w*\s+([A-Za-z_]\w*))', code):
        if match.group(1) in RESERVED_150:
            raise ValueError(f'{path}: reserved GLSL 1.50 identifier {match.group(1)!r}')


def resource(identifier, category, suffix):
    namespace, separator, name = identifier.partition(':')
    if not separator:
        namespace, name = 'minecraft', namespace
    return f'assets/{namespace}/shaders/{category}/{name}{suffix}'


def expand(path, archives, included, version=None):
    if path in included:
        return ''
    included.add(path)
    for archive in archives:
        try:
            source = archive.read(path).decode('utf-8')
            break
        except KeyError:
            continue
    else:
        raise FileNotFoundError(path)

    directive = re.search(r'^\s*#version\s+(\d+)[^\r\n]*', source, re.MULTILINE)
    if version is None:
        version = int(directive.group(1)) if directive else 110
    elif directive:
        if int(directive.group(1)) > version:
            raise ValueError(f'{path}: imported GLSL version exceeds the program version')
        # Minecraft removes version directives from imported source files.
        source = source[:directive.start()] + source[directive.end():]
    if version == 150:
        check_reserved_identifiers(source, path)

    def include(match):
        delimiter, name = match.groups()
        target = resource(name, 'include', '') if delimiter == '<' else str(PurePosixPath(path).parent / name)
        return expand(target, archives, included, version)

    return IMPORT.sub(include, source)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--mod-jar', type=Path, required=True)
    parser.add_argument('--minecraft-jar', type=Path, required=True)
    parser.add_argument('--compiler', default='glslangValidator')
    parser.add_argument('--program', help='Optional namespaced program, e.g. mirror_moon_engine:jx3_glyph')
    args = parser.parse_args()
    compiler = shutil.which(args.compiler)
    if not compiler:
        parser.error('glslangValidator is required; shader validation must not silently skip')
    failures = 0
    with ZipFile(args.mod_jar) as mod, ZipFile(args.minecraft_jar) as minecraft:
        programs = [resource(args.program, 'core', '.json')] if args.program else sorted(
            name for name in mod.namelist() if '/shaders/core/' in name and name.endswith('.json'))
        if not programs:
            parser.error('No core shader programs found in the mod JAR')
        for path in programs:
            definition = json.loads(mod.read(path))
            with tempfile.TemporaryDirectory(prefix='mirror-moon-glsl-') as directory:
                files = []
                try:
                    for stage, suffix, extension in [('vertex', '.vsh', '.vert'), ('fragment', '.fsh', '.frag')]:
                        original = resource(definition[stage], 'core', suffix)
                        target = Path(directory) / ('program' + extension)
                        target.write_text(expand(original, [mod, minecraft], set()), encoding='utf-8')
                        files.append(str(target))
                except (ValueError, FileNotFoundError) as error:
                    failures += 1
                    print(f'FAIL {path}: {error}')
                    continue
                result = subprocess.run([compiler, '-l', *files], text=True, capture_output=True)
                print(('PASS ' if result.returncode == 0 else 'FAIL ') + path)
                if result.returncode:
                    failures += 1
                    print(result.stdout + result.stderr)
        print(f'{len(programs)} shader programs; {failures} failures')
    return 1 if failures else 0


if __name__ == '__main__':
    raise SystemExit(main())
