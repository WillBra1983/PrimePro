import importlib.util
import json
import os
from pathlib import Path
import tempfile
import subprocess
import unittest
import zipfile

spec = importlib.util.spec_from_file_location("package", Path(__file__).resolve().parents[1] / "scripts/unity_ios_package.py")
package = importlib.util.module_from_spec(spec)
spec.loader.exec_module(package)


class ExportTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.root = Path(self.temp.name)
        subprocess.run(["git", "init", "-q", str(self.root)], check=True)
        (self.root / ".gitattributes").write_text("*.cs text eol=lf\n", encoding="utf-8")
        (self.root / ".gitignore").write_text(".DS_Store\n", encoding="utf-8")
        for name in package.SOURCE_DIRS:
            (self.root / "space3d" / name).mkdir(parents=True)
        self.code = self.root / "space3d/Assets/Game.cs"
        self.code.write_bytes(b"// scene entry\r\n")
        export = self.root / "space3d/Builds/iOSLibrary"
        (export / "Unity-iPhone.xcodeproj").mkdir(parents=True)
        (export / "Unity-iPhone.xcodeproj/project.pbxproj").write_text("export")
        (export / "Data").mkdir()
        self.payload = os.urandom(4096)
        (export / "Data/scene.bin").write_bytes(self.payload)
        tool = export / "Il2CppOutputProject/IL2CPP/bee_backend/mac-arm64/bee_backend"
        tool.parent.mkdir(parents=True)
        tool.write_bytes(b"\xcf\xfa\xed\xfe" + b"executable")
        package.CHUNK_SIZE = 1024
        package.pack(self.root)

    def tearDown(self):
        self.temp.cleanup()

    def test_round_trip_multiple_parts(self):
        self.assertGreater(len(package.load_manifest(self.root)["parts"]), 1)
        destination = self.root / "restored"
        package.unpack(self.root, destination)
        self.assertEqual((destination / "Data/scene.bin").read_bytes(), self.payload)

    def test_windows_and_mac_text_have_same_fingerprint(self):
        before = package.fingerprint(self.root)
        self.code.write_bytes(b"// scene entry\n")
        self.assertEqual(before, package.fingerprint(self.root))
        package.load_manifest(self.root)

    def test_macos_tool_is_marked_executable_even_on_windows(self):
        manifest = package.load_manifest(self.root)
        archive_path = self.root / "inspect.zip"
        archive_path.write_bytes(b"".join((self.root / "ios/UnityExport/package" / p["name"]).read_bytes() for p in manifest["parts"]))
        with zipfile.ZipFile(archive_path) as archive:
            info = archive.getinfo("Il2CppOutputProject/IL2CPP/bee_backend/mac-arm64/bee_backend")
            self.assertTrue((info.external_attr >> 16) & 0o111)

    def test_stale_sources_are_rejected(self):
        self.code.write_text("changed scene")
        with self.assertRaisesRegex(ValueError, "stale"):
            package.load_manifest(self.root)

    def test_ignored_local_files_do_not_change_export(self):
        before = package.fingerprint(self.root)
        (self.root / "space3d/Assets/.DS_Store").write_bytes(b"local Finder metadata")
        self.assertEqual(before, package.fingerprint(self.root))
        package.load_manifest(self.root)

    def test_changed_file_is_named_in_error(self):
        self.code.write_text("new content")
        with self.assertRaisesRegex(ValueError, "Assets/Game.cs"):
            package.load_manifest(self.root)

    def test_hashes_match_committed_git_blobs(self):
        subprocess.run(["git", "add", ".gitattributes", ".gitignore", "space3d/Assets"], cwd=self.root, check=True, capture_output=True)
        lines = subprocess.check_output(["git", "ls-files", "-s", "--", "space3d"], cwd=self.root, text=True).splitlines()
        expected = {line.split("\t", 1)[1].removeprefix("space3d/"): line.split()[1] for line in lines}
        self.assertEqual(expected, package.source_snapshot(self.root))

    def test_corrupt_part_is_rejected(self):
        part = self.root / "ios/UnityExport/package/export-0000.part"
        part.write_bytes(b"corrupted")
        with self.assertRaisesRegex(ValueError, "Corrupted"):
            package.load_manifest(self.root)

    def test_unsafe_zip_path_is_rejected(self):
        folder = self.root / "ios/UnityExport/package"
        part = folder / "unsafe.part"
        with zipfile.ZipFile(part, "w") as archive:
            archive.writestr("../outside.txt", "bad")
        manifest = {"format": 1, "source_format": "git-clean-v1", "source_files": package.source_snapshot(self.root),
                    "source_sha256": package.fingerprint(self.root),
                    "archive_sha256": package.digest(part),
                    "parts": [{"name": part.name, "bytes": part.stat().st_size, "sha256": package.digest(part)}]}
        (folder / "manifest.json").write_text(json.dumps(manifest))
        with self.assertRaisesRegex(ValueError, "Unsafe"):
            package.unpack(self.root, self.root / "restored")
        self.assertFalse((self.root / "outside.txt").exists())


if __name__ == "__main__":
    unittest.main()
