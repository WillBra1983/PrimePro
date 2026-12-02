"""Portable Unity Xcode export, integrity checked before the TestFlight build.

Exported engine libraries exceed Git's single-file limit. Compressed chunks stay
below that limit; no license, signing key, cache or Editor installation is packed.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import zipfile

CHUNK_SIZE = 32 * 1024 * 1024
SOURCE_DIRS = ("Assets", "Packages", "ProjectSettings")


def digest(path):
    h = hashlib.sha256()
    with path.open("rb") as stream:
        for block in iter(lambda: stream.read(1024 * 1024), b""):
            h.update(block)
    return h.hexdigest()


def source_snapshot(root):
    # Use canonical Git paths and clean filters on both Windows and macOS.
    # Include new sources before git add, and omit files deleted before the export.
    result = subprocess.run(
        ["git", "ls-files", "--cached", "--others", "--exclude-standard", "-z", "--",
         *("space3d/" + name for name in SOURCE_DIRS)],
        cwd=root, check=True, capture_output=True)
    paths = sorted({p for p in result.stdout.decode("utf-8").split("\0") if p and (root / p).is_file()})
    if not paths:
        raise ValueError("No Unity sources found in Git working tree")
    if any("\n" in path or path.startswith('"') for path in paths):
        raise ValueError("Unsupported source filename")
    result = subprocess.run(["git", "hash-object", "--stdin-paths"],
                            input="".join(path + "\n" for path in paths),
                            cwd=root, check=True, capture_output=True, text=True, encoding="utf-8")
    blobs = result.stdout.splitlines()
    if len(blobs) != len(paths):
        raise ValueError("Incomplete Git source hash list")
    return {path.removeprefix("space3d/"): blob for path, blob in zip(paths, blobs)}


def fingerprint(root):
    h = hashlib.sha256()
    for path, blob in source_snapshot(root).items():
        h.update((path + ":" + blob + "\n").encode("utf-8"))
    return h.hexdigest()


def load_manifest(root):
    folder = root / "ios/UnityExport/package"
    manifest = json.loads((folder / "manifest.json").read_text(encoding="utf-8"))
    if manifest.get("format") != 1 or manifest.get("source_format") != "git-clean-v1":
        raise ValueError("Unity source manifest needs updating. Run scripts/compilar-e-atualizar.ps1 with Unity closed.")
    current = source_snapshot(root)
    expected = manifest.get("source_files", {})
    if expected != current or manifest.get("source_sha256") != fingerprint(root):
        differences = [path for path in sorted(set(expected) | set(current)) if expected.get(path) != current.get(path)]
        raise ValueError("Unity iOS export is stale. Changed sources: " + ", ".join(differences[:30]) +
                         ". Run scripts/compilar-e-atualizar.ps1 with Unity closed.")
    parts = manifest.get("parts", [])
    if not parts or len({p["name"] for p in parts}) != len(parts):
        raise ValueError("Invalid package part list")
    for part in parts:
        if Path(part["name"]).name != part["name"] or "/" in part["name"] or "\\" in part["name"]:
            raise ValueError("Invalid package part name")
        path = folder / part["name"]
        if path.stat().st_size != part["bytes"] or digest(path) != part["sha256"]:
            raise ValueError("Corrupted Unity package: " + part["name"])
    return manifest


def pack(root):
    export = root / "space3d/Builds/iOSLibrary"
    if not (export / "Unity-iPhone.xcodeproj/project.pbxproj").is_file() or not (export / "Data").is_dir():
        raise ValueError("Incomplete Unity Xcode export")
    folder = root / "ios/UnityExport/package"
    folder.parent.mkdir(parents=True, exist_ok=True)
    # Generate first, then replace only our package files. Never remove source directories.
    with tempfile.TemporaryDirectory(prefix="ppf-unity-ios-") as temporary:
        temporary = Path(temporary)
        archive = temporary / "export.zip"
        with zipfile.ZipFile(archive, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as output:
            def archive_order(path):
                relative = path.relative_to(export).as_posix()
                # Keep the unchanged engine/tools at the front so Git can reuse their chunks.
                runtime = relative.startswith("Il2CppOutputProject/IL2CPP/") or (relative.startswith("Libraries/") and path.suffix == ".a")
                return (0 if runtime else 1, relative)
            for path in sorted((p for p in export.rglob("*") if p.is_file()), key=archive_order):
                relative = path.relative_to(export).as_posix()
                info = zipfile.ZipInfo(relative, date_time=(2020, 1, 1, 0, 0, 0))
                info.create_system = 3
                info.compress_type = zipfile.ZIP_DEFLATED
                # Preserve exported Mac IL2CPP tools' executable permissions.
                with path.open("rb") as header:
                    magic = header.read(4)
                macho = magic in (b"\xfe\xed\xfa\xce", b"\xce\xfa\xed\xfe", b"\xfe\xed\xfa\xcf", b"\xcf\xfa\xed\xfe", b"\xca\xfe\xba\xbe", b"\xbe\xba\xfe\xca", b"\xca\xfe\xba\xbf", b"\xbf\xba\xfe\xca")
                executable = macho or (os.name != "nt" and os.access(path, os.X_OK)) or path.suffix in (".sh", ".dylib") or ("/deploy/" in "/" + relative and not path.suffix)
                info.external_attr = (0o100755 if executable else 0o100644) << 16
                with path.open("rb") as source, output.open(info, "w", force_zip64=True) as destination:
                    shutil.copyfileobj(source, destination, 1024 * 1024)
        parts = []
        with archive.open("rb") as source:
            index = 0
            while block := source.read(CHUNK_SIZE):
                name = f"export-{index:04d}.part"
                path = temporary / name
                path.write_bytes(block)
                parts.append({"name": name, "bytes": len(block), "sha256": digest(path)})
                index += 1
        manifest = {"format": 1, "unity": "6000.3.29f1", "source_format": "git-clean-v1",
                    "source_files": source_snapshot(root), "source_sha256": fingerprint(root),
                    "archive_sha256": digest(archive), "parts": parts}
        folder.mkdir(parents=True, exist_ok=True)
        for part in parts:
            shutil.copyfile(temporary / part["name"], folder / part["name"])
        for old in folder.glob("export-*.part"):
            if old.name not in {part["name"] for part in parts}:
                old.unlink()
        (folder / "manifest.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
        print(f"Unity iOS: {len(parts)} parts, {archive.stat().st_size / 1048576:.1f} MiB; sources {manifest['source_sha256'][:12]}")


def unpack(root, destination):
    manifest = load_manifest(root)
    destination.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="ppf-unity-unpack-") as temporary:
        archive = Path(temporary) / "export.zip"
        with archive.open("wb") as output:
            for part in manifest["parts"]:
                with (root / "ios/UnityExport/package" / part["name"]).open("rb") as source:
                    shutil.copyfileobj(source, output)
        if digest(archive) != manifest["archive_sha256"]:
            raise ValueError("Unity archive checksum mismatch")
        with zipfile.ZipFile(archive) as source:
            for info in source.infolist():
                target = (destination / info.filename).resolve()
                if not target.is_relative_to(destination.resolve()):
                    raise ValueError("Unsafe path in Unity export")
            source.extractall(destination)
            for info in source.infolist():
                target = destination / info.filename
                if target.is_file() and (info.external_attr >> 16) & 0o111:
                    target.chmod(0o755)
    print("Unity Xcode project verified and restored to", destination)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("command", choices=("check", "pack", "unpack"))
    parser.add_argument("--root", type=Path, default=Path(__file__).resolve().parent.parent)
    parser.add_argument("--destination", type=Path)
    args = parser.parse_args()
    root = args.root.resolve()
    if args.command == "pack":
        pack(root)
    elif args.command == "unpack":
        unpack(root, args.destination or root / "build/unity-ios")
    else:
        try:
            load_manifest(root)
        except (OSError, ValueError, KeyError):
            print("Unity iOS export needs preparation.")
            raise SystemExit(1)
        print("Unity iOS package and source fingerprint: PASS")


if __name__ == "__main__":
    main()
