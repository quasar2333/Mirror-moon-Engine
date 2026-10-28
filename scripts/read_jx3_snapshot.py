"""Read original UI files from a private PakV4 snapshot via the signed client API.

API and IFile vtable order verified against jx3pak/PakV4-Extract/main.cpp.
Run in a separate process: no Lua execution, no writes into the installed client.
"""
import argparse
import ctypes
import hashlib
import json
import os
import sys
from pathlib import Path

def stored_relative_path(relative, flat_output=False):
    """ASCII staging names avoid Wine filesystem locale issues without renaming source paths."""
    if relative.startswith('/') or ':' in relative or '..' in relative.split('/'):
        raise ValueError('Unsafe internal resource path')
    if flat_output:
        return Path('files') / (hashlib.sha256(relative.encode('utf-8')).hexdigest() + '.bin')
    return Path(relative)

def configure_native_path_locale():
    """Match the original extractor's GBK case folding in every loaded CRT.

    Some Chinese path bytes overlap ASCII uppercase bytes. A C-locale CRT
    can therefore hash a different name even though the input is valid GBK.
    This changes process-local CRT state only; it does not start the game.
    """
    from ctypes import wintypes
    kernel = ctypes.WinDLL('kernel32', use_last_error=True)
    psapi = ctypes.WinDLL('psapi', use_last_error=True)
    kernel.GetCurrentProcess.restype = wintypes.HANDLE
    kernel.GetProcAddress.argtypes = [wintypes.HMODULE, ctypes.c_char_p]
    kernel.GetProcAddress.restype = ctypes.c_void_p
    psapi.EnumProcessModules.argtypes = [wintypes.HANDLE, ctypes.POINTER(wintypes.HMODULE),
                                        wintypes.DWORD, ctypes.POINTER(wintypes.DWORD)]
    psapi.EnumProcessModules.restype = wintypes.BOOL
    modules = (wintypes.HMODULE * 4096)()
    needed = wintypes.DWORD()
    if not psapi.EnumProcessModules(kernel.GetCurrentProcess(), modules, ctypes.sizeof(modules),
                                    ctypes.byref(needed)):
        raise ctypes.WinError(ctypes.get_last_error())
    if needed.value > ctypes.sizeof(modules):
        raise RuntimeError('Loaded-module inventory exceeds the reader limit')
    configured = 0
    for module in modules[:needed.value // ctypes.sizeof(wintypes.HMODULE)]:
        address = kernel.GetProcAddress(module, b'setlocale')
        if address:
            setter = ctypes.CFUNCTYPE(ctypes.c_char_p, ctypes.c_int, ctypes.c_char_p)(address)
            if setter(0, b'chinese_china.936'):
                configured += 1
    if not configured:
        raise RuntimeError('No loaded native CRT accepted the required GBK path locale')
    print('Native GBK path locale configured in', configured, 'modules', flush=True)

def loaded_resource_libraries():
    from ctypes import wintypes
    kernel = ctypes.WinDLL('kernel32', use_last_error=True)
    psapi = ctypes.WinDLL('psapi', use_last_error=True)
    kernel.GetCurrentProcess.restype = wintypes.HANDLE
    kernel.GetModuleFileNameW.argtypes = [wintypes.HMODULE, wintypes.LPWSTR, wintypes.DWORD]
    modules = (wintypes.HMODULE * 4096)()
    needed = wintypes.DWORD()
    psapi.EnumProcessModules.argtypes = [wintypes.HANDLE, ctypes.POINTER(wintypes.HMODULE), wintypes.DWORD, ctypes.POINTER(wintypes.DWORD)]
    if not psapi.EnumProcessModules(kernel.GetCurrentProcess(), modules, ctypes.sizeof(modules), ctypes.byref(needed)):
        raise ctypes.WinError(ctypes.get_last_error())
    libraries = []
    for module in modules[:min(len(modules), needed.value // ctypes.sizeof(wintypes.HMODULE))]:
        name = ctypes.create_unicode_buffer(32768)
        kernel.GetModuleFileNameW(module, name, len(name))
        if Path(name.value).name.lower() in {'kgpk4_filesystemx64.dll', 'engine_lua5x64.dll'}:
            libraries.append((name.value, module))
    return libraries

def main():
    # Wine's redirected Windows console can otherwise default to cp1252 and
    # abort after successfully reading a Chinese-named model.
    sys.stdout.reconfigure(encoding='utf-8', errors='backslashreplace')
    sys.stderr.reconfigure(encoding='utf-8', errors='backslashreplace')
    parser = argparse.ArgumentParser()
    parser.add_argument('--snapshot', type=Path, required=True)
    parser.add_argument('--paths', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--api-directory', type=Path, help='兼容读取 API 所在目录；资源仍只从 snapshot 读取')
    parser.add_argument('--flat-output', action='store_true',
                        help='使用ASCII哈希名暂存，原路径保留于报告的path字段，文件位置位于outputPath字段')
    parser.add_argument('--path-encoding', choices=('gbk', 'utf-8'), default='gbk',
                        help='客户端资源 API 的路径编码；UTF-8 模式同步启用原 API 的 UTF-8 选项')
    args = parser.parse_args()
    snapshot = args.snapshot.resolve()
    paths = args.paths.resolve()
    output = args.output.resolve()
    output.mkdir(parents=True, exist_ok=True)
    dll_dir = (args.api_directory or snapshot / 'bin/zhcn_hd/bin64').resolve()
    os.chdir(snapshot / 'bin/zhcn_hd')
    dll_search = os.add_dll_directory(str(dll_dir))
    # The native engine uses LoadLibrary internally. Preload its signed package
    # filesystem so that this Python host has the same dependency as the client.
    filesystem = ctypes.CDLL(str(dll_dir / 'KGPK4_FileSystemX64.dll'))
    engine = ctypes.CDLL(str(dll_dir / 'Engine_Lua5X64.dll'))
    configure_native_path_locale()
    initialize = engine.KG_InitPakV4FileSystem
    # The signed 9948/9976 wrapper consumes nine arguments, including three
    # newer options beyond the six in the public legacy extractor. Explicit
    # zeroes avoid reading arbitrary stack values as options.
    initialize.argtypes = [ctypes.c_char_p, ctypes.c_char_p, ctypes.c_void_p,
                          ctypes.c_int, ctypes.c_int, ctypes.c_int,
                          ctypes.c_int, ctypes.c_int, ctypes.c_char_p]
    initialize.restype = ctypes.c_int
    opened = initialize(b'../../PakV4', b'Trunk.Dir', None, 0, 0, 0,
                        int(args.path_encoding == 'utf-8'), 0, b'')
    print('PakV4 initialization:', opened, flush=True)
    if not opened:
        raise RuntimeError('The installed client API could not open the snapshot')
    # Inspect the separate native path code page; zero means Windows ACP.
    path_base = ctypes.CDLL(str(dll_dir / 'KGPK4_BaseX64.dll'))
    get_code_page = path_base.KGPK4_LF_GetAnsiCodePage
    get_code_page.argtypes = [ctypes.POINTER(ctypes.c_uint32)]
    get_code_page.restype = ctypes.c_int
    code_page = ctypes.c_uint32()
    if not get_code_page(ctypes.byref(code_page)):
        raise RuntimeError('Could not inspect native package path code page')
    print('Native package path code page:', code_page.value, flush=True)
    print('Loaded resource API libraries:', [name for name, _ in loaded_resource_libraries()], flush=True)
    exists = engine.g_IsFileExist
    exists.argtypes = [ctypes.c_char_p]
    exists.restype = ctypes.c_bool
    open_file = engine.g_OpenFile
    open_file.argtypes = [ctypes.c_char_p, ctypes.c_uint32, ctypes.c_uint32]
    open_file.restype = ctypes.c_void_p
    filename_hash = engine.g_FileNameHash
    filename_hash.argtypes = [ctypes.c_char_p]
    filename_hash.restype = ctypes.c_uint32
    package_exists = engine.KG_IsPakV4FileExist
    package_exists.argtypes = [ctypes.c_char_p, ctypes.c_int]
    package_exists.restype = ctypes.c_int
    file_state = engine.KG_GetPakV4FileState
    file_state.argtypes = [ctypes.c_char_p, ctypes.c_int, ctypes.POINTER(ctypes.c_uint32)]
    file_state.restype = ctypes.c_int
    directory_item = filesystem.KG_PAKFS_GetDirTreeItem
    directory_item.argtypes = [ctypes.c_char_p, ctypes.POINTER(ctypes.c_void_p), ctypes.c_int]
    directory_item.restype = ctypes.c_int
    report = []
    for name in paths.read_text(encoding='utf-8-sig').splitlines():
        relative = name.strip().replace('\\', '/')
        if not relative or relative.startswith('#'):
            continue
        if relative.startswith('/') or ':' in relative or '..' in relative.split('/'):
            raise ValueError('Unsafe internal resource path')
        encoded = relative.encode(args.path_encoding)
        item = {'path': relative, 'hash': filename_hash(encoded), 'exists': bool(exists(encoded))}
        stored = stored_relative_path(relative, args.flat_output)
        item['outputPath'] = stored.as_posix()
        state = ctypes.c_uint32(0xffffffff)
        state_found = bool(file_state(encoded, 1, ctypes.byref(state)))
        item_pointer = ctypes.c_void_p()
        item_found = bool(directory_item(encoded, ctypes.byref(item_pointer), 0))
        item.update(packageEntryExists=bool(package_exists(encoded, 1)),
                    packageState=state.value if state_found else None,
                    packageDirectoryEntryExists=item_found and bool(item_pointer),
                    packageDirectoryHeader=ctypes.string_at(item_pointer,22).hex() if item_found and item_pointer else None)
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
            destination=output/stored;destination.parent.mkdir(parents=True,exist_ok=True)
            if destination.exists():
                if destination.read_bytes()!=data:raise ValueError('Existing extracted file differs; use a new output directory')
            else:destination.write_bytes(data)
            item.update(exists=True,looseFile=True,bytes=len(data),sha256=hashlib.sha256(data).hexdigest())
            print(relative,len(data),'LOOSE READ OK',flush=True)
            continue
        if not item['exists']:
            if item.get('packageDirectoryHeader') and bytes.fromhex(item['packageDirectoryHeader'])[20] & 0x20:
                print(relative, 'STREAM RECORD PRESENT; DATA NOT LOCAL', flush=True)
            else:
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
            if not 0 < size <= 64 * 1024 * 1024:
                raise ValueError(f'Resource size outside allowed bounds: {size}')
            buffer = ctypes.create_string_buffer(size)
            count = read_fn(handle, buffer, size)
            if count != size:
                item['error'] = f'Incomplete resource read: {count}/{size}'
                print(relative, item['error'], flush=True)
                continue
            data = buffer.raw
            destination = output / stored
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
    report_path.write_text(json.dumps({'snapshot': str(snapshot), 'apiDirectory': str(dll_dir),
                                     'pathEncoding': args.path_encoding,
                                     'apiSource': 'https://github.com/jx3pak/PakV4-Extract', 'files': report}, ensure_ascii=False, indent=2), encoding='utf-8')
    dll_search.close()

if __name__ == '__main__':
    main()
