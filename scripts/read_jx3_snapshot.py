"""Read original UI files from a private PakV4 snapshot via the signed client API.

API and IFile vtable order verified against jx3pak/PakV4-Extract/main.cpp.
Run in a separate process: no Lua execution, no writes into the installed client.
"""
import argparse
import ctypes
import hashlib
import json
import os
from pathlib import Path

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--snapshot', type=Path, required=True)
    parser.add_argument('--paths', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    snapshot = args.snapshot.resolve()
    paths = args.paths.resolve()
    output = args.output.resolve()
    output.mkdir(parents=True, exist_ok=True)
    dll_dir = snapshot / 'bin/zhcn_hd/bin64'
    os.chdir(snapshot / 'bin/zhcn_hd')
    dll_search = os.add_dll_directory(str(dll_dir))
    # The native engine uses LoadLibrary internally. Preload its signed package
    # filesystem so that this Python host has the same dependency as the client.
    filesystem = ctypes.CDLL(str(dll_dir / 'KGPK4_FileSystemX64.dll'))
    engine = ctypes.CDLL(str(dll_dir / 'Engine_Lua5X64.dll'))
    initialize = engine.KG_InitPakV4FileSystem
    initialize.argtypes = [ctypes.c_char_p, ctypes.c_char_p, ctypes.c_void_p, ctypes.c_int, ctypes.c_int, ctypes.c_int]
    initialize.restype = ctypes.c_int
    opened = initialize(b'../../PakV4', b'Trunk.Dir', None, 0, 0, 0)
    print('PakV4 initialization:', opened, flush=True)
    if not opened:
        raise RuntimeError('The installed client API could not open the snapshot')
    exists = engine.g_IsFileExist
    exists.argtypes = [ctypes.c_char_p]
    exists.restype = ctypes.c_bool
    open_file = engine.g_OpenFile
    open_file.argtypes = [ctypes.c_char_p, ctypes.c_uint32, ctypes.c_uint32]
    open_file.restype = ctypes.c_void_p
    filename_hash = engine.g_FileNameHash
    filename_hash.argtypes = [ctypes.c_char_p]
    filename_hash.restype = ctypes.c_uint32
    report = []
    for name in paths.read_text(encoding='utf-8-sig').splitlines():
        relative = name.strip().replace('\\', '/')
        if not relative or relative.startswith('#'):
            continue
        if relative.startswith('/') or ':' in relative or '..' in relative.split('/'):
            raise ValueError('Unsafe internal resource path')
        encoded = relative.encode('gbk')
        item = {'path': relative, 'hash': filename_hash(encoded), 'exists': bool(exists(encoded))}
        report.append(item)
        # Fonts and some UI definitions are loose files in the actual client.
        # Prefer only verified paths under the selected client; never copy DLLs.
        loose = next((candidate for candidate in (snapshot / relative, snapshot / 'bin/zhcn_hd' / relative)
                      if candidate.resolve().is_relative_to(snapshot) and candidate.is_file()), None)
        if loose is not None:
            before = loose.stat()
            if not 0 < before.st_size <= 32 * 1024 * 1024:raise ValueError('Loose UI file is too large')
            data = loose.read_bytes();after = loose.stat()
            if (before.st_size,before.st_mtime_ns)!=(after.st_size,after.st_mtime_ns):raise ValueError('Client is still modifying a selected UI file; pause its updater and retry')
            destination=output/relative;destination.parent.mkdir(parents=True,exist_ok=True)
            if destination.exists():
                if destination.read_bytes()!=data:raise ValueError('Existing extracted file differs; use a new output directory')
            else:destination.write_bytes(data)
            item.update(exists=True,looseFile=True,bytes=len(data),sha256=hashlib.sha256(data).hexdigest())
            print(relative,len(data),'LOOSE READ OK',flush=True)
            continue
        if not item['exists']:
            print(relative, 'NOT PRESENT', flush=True)
            continue
        handle = open_file(encoded, 0, 0)
        if not handle:
            item['error'] = 'g_OpenFile returned null'
            print(relative, item['error'], flush=True)
            continue
        table = ctypes.cast(handle, ctypes.POINTER(ctypes.POINTER(ctypes.c_void_p))).contents
        size_fn = ctypes.CFUNCTYPE(ctypes.c_uint32, ctypes.c_void_p)(table[5])
        read_fn = ctypes.CFUNCTYPE(ctypes.c_uint32, ctypes.c_void_p, ctypes.c_void_p, ctypes.c_uint32)(table[0])
        release_fn = ctypes.CFUNCTYPE(None, ctypes.c_void_p)(table[12])
        try:
            size = size_fn(handle)
            if not 0 < size <= 32 * 1024 * 1024:
                raise ValueError(f'Resource size outside allowed bounds: {size}')
            buffer = ctypes.create_string_buffer(size)
            count = read_fn(handle, buffer, size)
            if count != size:
                item['error'] = f'Incomplete resource read: {count}/{size}'
                print(relative, item['error'], flush=True)
                continue
            data = buffer.raw
            destination = output / relative
            destination.parent.mkdir(parents=True, exist_ok=True)
            if destination.exists():
                if destination.read_bytes() != data:
                    raise ValueError('Existing extraction differs; preserve both snapshots')
            else:
                with destination.open('xb') as stream:
                    stream.write(data)
            item.update(bytes=size, sha256=hashlib.sha256(data).hexdigest())
            print(relative, size, 'READ OK', flush=True)
        finally:
            release_fn(handle)
    report_path = output / ('extraction-' + args.paths.stem + '.json')
    report_path.write_text(json.dumps({'snapshot': str(snapshot), 'apiSource': 'https://github.com/jx3pak/PakV4-Extract', 'files': report}, ensure_ascii=False, indent=2), encoding='utf-8')
    dll_search.close()

if __name__ == '__main__':
    main()
