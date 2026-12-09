import io
import json
import os
import struct
import tempfile
import unittest
import zipfile
import zlib
from pathlib import Path

import palette_pack as pack


def png(raw, *, width=16, extra=b""):
    hdr = struct.pack(">IIBBBBB", width, width, 8, 6, 0, 0, 0)
    return (pack.PNG + pack.chunk(b"IHDR", hdr) + extra +
            pack.chunk(b"IDAT", zlib.compress(raw)) + pack.chunk(b"IEND", b""))


class PaletteTest(unittest.TestCase):
    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        self.addCleanup(self.directory.cleanup)
        self.root = Path(self.directory.name)
        self.assets = self.root / "assets"
        self.assets.mkdir()
        self.raw = (b"\x00" + bytes(range(64))) * 16
        self.sprite = self.assets / "sprite.png"
        self.sprite.write_bytes(png(self.raw))
        (self.assets / "LICENSE").write_text("Example texture redistribution terms.", encoding="utf-8")
        self.entry = {"file": "sprite.png", "credit": "Example artist", "license": "Example permission",
                      "license_file": "LICENSE", "redistribution_approved": True}
        self.manifest = self.root / "manifest.json"

    def compile(self):
        self.manifest.write_text(json.dumps({"textures": {"item/token": self.entry}}), encoding="utf-8")
        return pack.build(self.manifest, self.assets)

    def test_output_is_bounded_repeatable_and_includes_credit_and_terms(self):
        data = self.compile()
        self.assertEqual(data, self.compile())
        self.assertLessEqual(len(data), pack.MAX_PACK)
        with zipfile.ZipFile(io.BytesIO(data)) as archive:
            self.assertEqual([104, 0], json.loads(archive.read("pack.mcmeta"))["pack"]["min_format"])
            self.assertIn(b"Example artist", archive.read("CREDITS.txt"))
            license_file, = [p for p in archive.namelist() if p.startswith("licenses/")]
            self.assertEqual((self.assets / "LICENSE").read_bytes(), archive.read(license_file))
            self.assertEqual(set(archive.namelist()), {"pack.mcmeta", "CREDITS.txt", license_file,
                                                      "assets/minecraft/textures/item/prismarine_crystals.png"})

    def test_all_scanline_filters_map_to_identical_pixel_data(self):
        previous = bytes(64)
        canonical = bytearray()
        filtered = bytearray()
        for y in range(16):
            mode = y % 5
            row = bytes((x * 9 + y * 7) % 256 for x in range(64))
            canonical.append(0)
            canonical.extend(row)
            filtered.append(mode)
            for x, value in enumerate(row):
                left = row[x - 4] if x >= 4 else 0
                diagonal = previous[x - 4] if x >= 4 else 0
                above = previous[x]
                predictor = (0, left, above, (left + above) // 2, pack.paeth(left, above, diagonal))[mode]
                filtered.append((value - predictor) & 255)
            previous = row
        self.assertEqual(pack.canonical_png(png(bytes(canonical))),
                         pack.canonical_png(png(bytes(filtered), extra=pack.chunk(b"tEXt", b"key\0text"))))

    def test_static_png_validation(self):
        for data in (png(self.raw, width=8192), png(self.raw + b"\0"), png(self.raw[:-1]),
                     png(self.raw, extra=pack.chunk(b"acTL", b"\0" * 8)),
                     png(b"\x05" + self.raw[1:]), png(self.raw)[:-1], png(self.raw) + b"extra"):
            with self.subTest(length=len(data)), self.assertRaises(ValueError):
                pack.canonical_png(data)
        corrupt = bytearray(png(self.raw))
        corrupt[30] ^= 1
        with self.assertRaises(ValueError):
            pack.canonical_png(corrupt)

    def test_approval_and_paths(self):
        approved = self.entry.copy()
        for change in ({"redistribution_approved": False}, {"credit": "\n"}, {"file": "../sprite.png"},
                       {"file": "https://example.org/a.png"}, {"file": "C:/a.png"}, {"file": "NUL:.png"},
                       {"file": "payload.jar"}, {"license_file": "../LICENSE"}):
            with self.subTest(change=change), self.assertRaises((ValueError, OSError)):
                self.entry = approved | change
                self.compile()

    def test_unknown_slot_and_duplicate_fields(self):
        for content in ('{"textures":{"other/slot":{}}}', '{"textures":{},"textures":{}}'):
            self.manifest.write_text(content, encoding="utf-8")
            with self.assertRaises(ValueError):
                pack.build(self.manifest, self.assets)

    def test_input_byte_limits(self):
        self.sprite.write_bytes(b"x" * (pack.MAX_PNG + 1))
        with self.assertRaises(ValueError):
            self.compile()
        self.sprite.write_bytes(png(self.raw))
        (self.assets / "LICENSE").write_bytes(b"x" * 32769)
        with self.assertRaises(ValueError):
            self.compile()

    def test_directory_link_stays_under_asset_root(self):
        outside = self.root / "external"
        outside.mkdir()
        (outside / "sprite.png").write_bytes(png(self.raw))
        link = self.assets / "art"
        if os.name == "nt":
            # Windows junctions exercise resolved directory traversal without elevated privileges.
            from _winapi import CreateJunction
            CreateJunction(str(outside), str(link))
        else:
            link.symlink_to(outside, target_is_directory=True)
        self.entry["file"] = "art/sprite.png"
        with self.assertRaises(ValueError):
            self.compile()


if __name__ == "__main__":
    unittest.main()
