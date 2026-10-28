"""Fetch only named original stream records; never download or launch the game.

The 22-byte directory entry, 23-byte storage header and range calculation
were checked against the signed 9948 filesystem and 9976 downloader. Every
record must pass both native CRCs, registered content version, raw-content MD5 and optional source
reference SHA-256 before writing. The client snapshot is never modified.
"""
import argparse
import ctypes
import ctypes.util
import hashlib
import json
from pathlib import Path
import re
import shutil
import struct
import urllib.parse
import urllib.request
import zlib

MAX_FILE = 32 * 1024 * 1024


def version_map(data):
    versions, cursor = {}, 0
    while cursor < len(data):
        if cursor + 8 > len(data):
            raise ValueError('Truncated original version map')
        key, size = struct.unpack_from('<II', data, cursor)
        cursor += 8
        if not 1 <= size <= 128 or cursor + size > len(data) or key in versions:
            raise ValueError('Invalid original version-map record')
        value = data[cursor:cursor + size].decode('ascii')
        if not re.fullmatch(r'[0-9]+(?:\.[0-9]+){3}', value):
            raise ValueError('Invalid original version tag')
        versions[key] = value
        cursor += size
    return versions


def location(header):
    if len(header) != 22 or not header[20] & 0x20 or header[20] & 0x0f not in (0, 2):
        raise ValueError('Unsupported original stream entry')
    version, package = struct.unpack_from('<HH', header)
    position = struct.unpack_from('<I', header, 4)[0]
    raw_size, packed_size = struct.unpack_from('<II', header, 12)
    if not 0 < raw_size <= MAX_FILE or not 0 < packed_size <= MAX_FILE:
        raise ValueError('Original stream resource is too large')
    length = (23 + 16 + packed_size + 255) // 256 * 256
    return version, package, f'{position & 255:03d}.dat', position & 0xffffff00, length, raw_size, packed_size


def decompress_zstd(data, expected):
    library = ctypes.util.find_library('zstd')
    if library is None and shutil.which('zstd'):
        root = Path(shutil.which('zstd')).resolve().parent.parent / 'lib'
        library = next((str(p) for p in root.glob('libzstd.*') if p.suffix in ('.dylib', '.so')), None)
    if library is None:
        raise RuntimeError('Original Zstandard record requires a local libzstd library')
    zstd = ctypes.CDLL(library)
    zstd.ZSTD_decompress.argtypes = [ctypes.c_void_p, ctypes.c_size_t, ctypes.c_void_p, ctypes.c_size_t]
    zstd.ZSTD_decompress.restype = ctypes.c_size_t
    zstd.ZSTD_isError.argtypes = [ctypes.c_size_t]
    zstd.ZSTD_isError.restype = ctypes.c_uint
    output = ctypes.create_string_buffer(expected)
    count = zstd.ZSTD_decompress(output, expected, data, len(data))
    if zstd.ZSTD_isError(count) or count != expected:
        raise ValueError('Original Zstandard payload length mismatch')
    return output.raw


def decode_record(record, header, known_versions=None):
    version, _, _, _, length, raw_size, packed_size = location(header)
    end = 39 + packed_size
    if len(record) != length or record[22] != 16 or struct.unpack_from('<I', record, 16)[0] != packed_size:
        raise ValueError('Original storage record boundary mismatch')
    # Compacted packages can contain unchanged records from an older content
    # version. The directory version selects the CDN container, not necessarily
    # the record's creation version. Verified with the original signed storage
    # checker and a 2260-container/22-content DDS record. Without a version map,
    # retain the stricter single-version profile used by standalone callers.
    content_version = struct.unpack_from('<H', record, 20)[0]
    if (content_version != version if known_versions is None else
            content_version not in known_versions or content_version > version):
        raise ValueError('Original storage record version mismatch')
    if zlib.crc32(record[12:39]) != struct.unpack_from('<I', record, 4)[0]:
        raise ValueError('Original storage record header CRC mismatch')
    if zlib.crc32(record[12:end]) != struct.unpack_from('<I', record)[0]:
        raise ValueError('Original storage record CRC mismatch')
    data = record[39:end]
    if header[20] & 2:
        data = decompress_zstd(data, raw_size)
    if len(data) != raw_size or hashlib.md5(data).digest() != record[23:39]:
        raise ValueError('Original storage record content MD5 mismatch')
    return data


def fetch(snapshot, metadata, output, base_url, version_type, references=None):
    snapshot, output = Path(snapshot).resolve(), Path(output).resolve()
    parsed = urllib.parse.urlparse(base_url)
    if parsed.scheme != 'https' or not (parsed.hostname or '').endswith('.xoyocdn.com') or parsed.query or parsed.fragment:
        raise ValueError('Use an original official HTTPS stream CDN URL')
    if not re.fullmatch(r'[a-z0-9_]{1,32}', version_type):
        raise ValueError('Invalid original version line')
    versions = version_map((snapshot / 'PakV4/versionmap.cfg').read_bytes())
    rows = metadata['files']
    if not isinstance(rows, list) or len(rows) > 128:
        raise ValueError('Select at most 128 original resources per read')
    results = []
    for row in rows:
        if not row.get('packageDirectoryHeader'):
            continue
        name = row['path']
        if name.startswith('/') or ':' in name or '\\' in name or '..' in name.split('/') or any(ord(c) < 32 for c in name):
            raise ValueError('Unsafe original resource path')
        header = bytes.fromhex(row['packageDirectoryHeader'])
        if len(header) != 22:
            raise ValueError('Unsupported original directory-entry length')
        if not header[20] & 0x20:
            continue
        version, package, filename, start, length, raw_size, _ = location(header)
        url = f'{base_url.rstrip("/")}/{version_type}/{versions[version]}/{package}/{filename}'
        destination = output / name
        if not destination.resolve().is_relative_to(output):
            raise ValueError('Extraction path leaves its output directory')
        request = urllib.request.Request(url, headers={'Range': f'bytes={start}-{start + length - 1}', 'Accept-Encoding': 'identity'})
        with urllib.request.urlopen(request, timeout=30) as response:
            if response.status != 206 or response.headers.get('Content-Range', '').split('/')[0] != f'bytes {start}-{start + length - 1}':
                raise ValueError('CDN did not return the requested bounded original range')
            record = response.read(length + 1)
        data = decode_record(record, header, versions)
        digest = hashlib.sha256(data).hexdigest()
        if references and name in references:
            reference = references[name]
            if len(data) != reference['bytes'] or digest != reference['sha256']:
                raise ValueError('Original reference SHA-256 mismatch: ' + name)
        destination.parent.mkdir(parents=True, exist_ok=True)
        if destination.exists():
            if destination.read_bytes() != data:
                raise ValueError('Existing extraction differs; preserve both versions')
        else:
            with destination.open('xb') as stream:
                stream.write(data)
        content_version = struct.unpack_from('<H', record, 20)[0]
        results.append(dict(path=name, url=url, rangeStart=start, rangeBytes=length,
                            bytes=raw_size, sha256=digest, recordCRCVerified=True, headerCRCVerified=True,
                            containerVersion=version, contentVersion=content_version,
                            contentVersionTag=versions[content_version], contentMD5Verified=True))
        print('Original stream read verified:', name, raw_size, flush=True)
    return results


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--snapshot', type=Path, required=True)
    parser.add_argument('--metadata', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--base-url', required=True)
    parser.add_argument('--version-type', default='zhcn_hd')
    parser.add_argument('--reference-manifest', type=Path)
    parser.add_argument('--report', type=Path, required=True)
    args = parser.parse_args()
    references = None
    if args.reference_manifest:
        references = {row['path']: row for row in json.loads(args.reference_manifest.read_text())['requiredFiles']}
    results = fetch(args.snapshot, json.loads(args.metadata.read_text()), args.output, args.base_url, args.version_type, references)
    args.report.write_text(json.dumps(results, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')


if __name__ == '__main__':
    main()
