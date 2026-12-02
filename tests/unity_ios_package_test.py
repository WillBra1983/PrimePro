import importlib.util
import json
import os
from pathlib import Path
import tempfile
import unittest
import zipfile

spec = importlib.util.spec_from_file_location("package", Path(__file__).resolve().parents[1] / "scripts/unity_ios_package.py")
package = importlib.util.module_from_spec(spec)
spec.loader.exec_module(package)


class ExportTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.root = Path(self.temp.name)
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
        manifest = {"format": 1, "source_sha256": package.fingerprint(self.root),
                    "archive_sha256": package.digest(part),
                    "parts": [{"name": part.name, "bytes": part.stat().st_size, "sha256": package.digest(part)}]}
        (folder / "manifest.json").write_text(json.dumps(manifest))
        with self.assertRaisesRegex(ValueError, "Unsafe"):
            package.unpack(self.root, self.root / "restored")
        self.assertFalse((self.root / "outside.txt").exists())


if __name__ == "__main__":
    unittest.main()
