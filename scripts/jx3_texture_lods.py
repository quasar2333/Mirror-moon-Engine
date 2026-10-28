"""Select original model texture files using the native .hdd<number> naming rule.

The material's authoring .tga path is converted to .dds for the base level.
Higher original levels replace that extension with .hdd1, .hdd2, etc. This
module only selects entries present in a caller-supplied audited source index;
it never downloads files, resizes images, or silently substitutes a bad image.
"""
import re
from typing import NamedTuple


class TextureLevel(NamedTuple):
    path: str
    level: int


def _path(value):
    if not isinstance(value, str) or not value or len(value) > 1024:
        raise ValueError('Original texture path is invalid')
    value = value.replace('\\', '/')
    if (value.startswith('/') or ':' in value or any(ord(c) < 32 for c in value)
            or any(part in ('', '.', '..') for part in value.split('/'))):
        raise ValueError('Original texture path leaves its source root')
    return value


def candidates(authoring_path, maximum_level=8):
    """Return exact native names, highest level first, within an explicit bound."""
    authoring_path = _path(authoring_path)
    if type(maximum_level) is not int or not 0 <= maximum_level <= 8:
        raise ValueError('Select a bounded original texture level from 0 to 8')
    if not re.search(r'\.(?:tga|dds)$', authoring_path, re.IGNORECASE):
        raise ValueError('Unverified original material texture extension')
    base = authoring_path.rsplit('.', 1)[0]
    result = [TextureLevel(base + '.hdd' + str(level), level) for level in range(maximum_level, 0, -1)]
    result.append(TextureLevel(base + '.dds', 0))
    if authoring_path.lower().endswith('.tga'):
        result.append(TextureLevel(authoring_path, -1))
    return result


def select(authoring_path, present_paths, maximum_level=8):
    """Select the highest audited entry; preserve its actual original path case.

    Callers must probe the candidate set before claiming a highest source level.
    Missing candidates are expected; errors decoding the chosen one must fail
    the import rather than quietly falling back to a lower resolution.
    """
    index = {}
    for name in present_paths:
        normalized = _path(name)
        index.setdefault(normalized.lower(), normalized)
    for candidate in candidates(authoring_path, maximum_level):
        found = index.get(candidate.path.lower())
        if found is not None:
            return TextureLevel(found, candidate.level)
    raise FileNotFoundError('Original material texture has no audited source entry: ' + authoring_path)
