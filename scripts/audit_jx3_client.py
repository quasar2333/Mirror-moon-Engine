"""Read-only inventory of installed JX3 packages and unpacked UI candidates."""
import argparse
import json
from pathlib import Path


def audit(root):
    root = Path(root).resolve()
    result = {"root": str(root), "exists": root.is_dir(), "clientVersions": [],
              "packages": [], "engines": [], "unpackedUi": [], "downloadTemporary": [],
              "readyForExtraction": False}
    if not root.is_dir():
        result["status"] = "客户端尚未安装"
        return result
    info = root / "GameInfo.dat"
    if info.is_file():
        for line in info.read_text(encoding="utf-8", errors="replace").splitlines():
            if line.startswith(("RemoteVersion=", "LocalVersion=")):
                result["clientVersions"].append(line)
    for path in root.rglob("*"):
        if not path.is_file():
            continue
        relative = path.relative_to(root).as_posix()
        lower = relative.lower()
        temporary = lower.startswith("temp/")
        if path.name.lower() in {"trunk.dir", "confighttpfile.ini", "package.ini", "newpackagelist.txt"}:
            with path.open("rb") as source:
                prefix = source.read(32).hex()
            entry = {"path": relative, "size": path.stat().st_size, "headerHex": prefix}
            result["downloadTemporary" if temporary else "packages"].append(entry)
        if path.name.lower() in {"engine_lua5x64.dll", "engine_lua5.dll", "kgpk4_filesystemx64.dll", "kgpk5_filesystemx64.dll"}:
            result["downloadTemporary" if temporary else "engines"].append({"path": relative, "size": path.stat().st_size})
        if not temporary and ("/ui/" in "/" + lower or lower.startswith("interface/")) and path.suffix.lower() in {".png", ".dds", ".tga", ".ini", ".lua", ".txt", ".uitex"}:
            result["unpackedUi"].append({"path": relative, "size": path.stat().st_size})
    result["readyForExtraction"] = bool(result["packages"] and result["engines"])
    result["status"] = "可以检查包格式与提取入口" if result["readyForExtraction"] else "安装文件不完整，等待客户端下载"
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--client", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    result = audit(args.client)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding="utf-8")
    print(json.dumps({key: result[key] for key in ("status", "clientVersions", "readyForExtraction")}, ensure_ascii=False))


if __name__ == "__main__":
    main()
