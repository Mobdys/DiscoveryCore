"""Build an optional Minecraft 26.4 pack from explicitly licensed palette textures."""
import argparse
import hashlib
import io
import json
import re
import struct
import zipfile
import zlib
from pathlib import Path

SLOTS = {"block/indicator": "block/oxidized_copper", "block/indicator_lit": "block/sea_lantern",
         "item/token": "item/prismarine_crystals"}
PNG = b"\x89PNG\r\n\x1a\n"
MAX_PNG = 64 * 1024
MAX_PACK = 256 * 1024
METADATA = {b"tEXt", b"tIME", b"pHYs", b"gAMA", b"cHRM", b"sRGB"}
ENTRY_FIELDS = {"file", "credit", "license", "license_file", "redistribution_approved"}


def bounded_read(path, limit):
    if not path.is_file():
        raise ValueError(f"Expected a regular file: {path}")
    with path.open("rb") as file:
        data = file.read(limit + 1)
    if len(data) > limit:
        raise ValueError(f"File exceeds {limit} bytes: {path}")
    return data


def source(root, value):
    if not isinstance(value, str) or not re.fullmatch(r"[a-zA-Z0-9._/-]{1,250}", value):
        raise ValueError("Expected a relative source path")
    if any(part in ("", ".", "..") for part in value.split("/")):
        raise ValueError("Invalid source path component")
    path = (root / value).resolve(strict=True)
    if not path.is_relative_to(root):
        raise ValueError("Source escapes the asset directory")
    return path


def chunk(kind, data):
    return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))


def paeth(left, above, diagonal):
    prediction = left + above - diagonal
    distances = [abs(prediction - x) for x in (left, above, diagonal)]
    return (left, above, diagonal)[distances.index(min(distances))]


def decode_rows(raw, width, channels):
    stride = width * channels
    previous = bytearray(stride)
    output = bytearray()
    for offset in range(0, len(raw), stride + 1):
        mode = raw[offset]
        if mode > 4:
            raise ValueError("Unknown PNG scanline filter")
        row = bytearray(raw[offset + 1:offset + 1 + stride])
        for i, sample in enumerate(row):
            left = row[i - channels] if i >= channels else 0
            above = previous[i]
            diagonal = previous[i - channels] if i >= channels else 0
            if mode == 1:
                sample += left
            elif mode == 2:
                sample += above
            elif mode == 3:
                sample += (left + above) // 2
            elif mode == 4:
                sample += paeth(left, above, diagonal)
            row[i] = sample & 255
        output.append(0)
        output.extend(row)
        previous = row
    return bytes(output)


def canonical_png(data):
    if not data.startswith(PNG) or len(data) > MAX_PNG:
        raise ValueError("Invalid PNG or compressed input too large")
    offset = len(PNG)
    header = None
    compressed = bytearray()
    finished = False
    idat_ended = False
    while offset + 12 <= len(data):
        size, kind = struct.unpack_from(">I4s", data, offset)
        offset += 8
        if size > len(data) - offset - 4:
            raise ValueError("Truncated PNG chunk")
        value = data[offset:offset + size]
        expected_crc, = struct.unpack_from(">I", data, offset + size)
        if zlib.crc32(kind + value) != expected_crc:
            raise ValueError("Invalid PNG checksum")
        offset += size + 4
        if header is None:
            if kind != b"IHDR" or size != 13:
                raise ValueError("Expected PNG header")
            w, h, depth, color, method, filt, interlace = struct.unpack(">IIBBBBB", value)
            if w not in (16, 32, 64) or w != h or depth != 8 or color not in (2, 6):
                raise ValueError("Expected a 16, 32 or 64 pixel square RGB/RGBA texture")
            if (method, filt, interlace) != (0, 0, 0):
                raise ValueError("Unsupported PNG encoding")
            header = value
        elif kind == b"IDAT" and not idat_ended:
            compressed.extend(value)
        elif kind == b"IEND" and not size and compressed and offset == len(data):
            finished = True
            break
        elif kind in METADATA:
            idat_ended |= bool(compressed)
        else:
            raise ValueError("Unsupported or misplaced PNG chunk")
    if not finished:
        raise ValueError("Incomplete PNG")
    channels = 3 if color == 2 else 4
    limit = h * (1 + w * channels)
    decoder = zlib.decompressobj()
    raw = decoder.decompress(compressed, limit + 1)
    if len(raw) != limit or not decoder.eof or decoder.unused_data or decoder.unconsumed_tail:
        raise ValueError("PNG scanline data exceeds or differs from its declared dimensions")
    canonical = decode_rows(raw, w, channels)
    return PNG + chunk(b"IHDR", header) + chunk(b"IDAT", zlib.compress(canonical, 9)) + chunk(b"IEND", b"")


def unique_fields(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError(f"Repeated JSON field: {key}")
        result[key] = value
    return result


def build(manifest, asset_dir):
    root = asset_dir.resolve(strict=True)
    spec = json.loads(bounded_read(manifest, 16384).decode("utf-8"), object_pairs_hook=unique_fields)
    if not isinstance(spec, dict) or set(spec) != {"textures"}:
        raise ValueError("Expected a textures object")
    textures = spec["textures"]
    if not isinstance(textures, dict) or not textures or not textures.keys() <= set(SLOTS):
        raise ValueError("Use one or more supported texture slots")
    entries = {"pack.mcmeta": b'{"pack":{"min_format":[104,0],"max_format":[104,0],"description":"DiscoveryCore palette textures"}}\n'}
    credits = []
    for slot, entry in sorted(textures.items()):
        if not isinstance(entry, dict) or set(entry) != ENTRY_FIELDS or entry["redistribution_approved"] is not True:
            raise ValueError(f"Expected complete redistribution approval for {slot}")
        for key in ("credit", "license"):
            field = entry[key]
            if not isinstance(field, str) or not field.strip() or len(field) > 180 or not field.isprintable():
                raise ValueError(f"Invalid {key} for {slot}")
        path = source(root, entry["file"])
        if path.suffix.lower() != ".png":
            raise ValueError("Textures must be PNG files")
        entries[f"assets/minecraft/textures/{SLOTS[slot]}.png"] = canonical_png(bounded_read(path, MAX_PNG))
        terms = bounded_read(source(root, entry["license_file"]), 32768).decode("utf-8")
        if not terms.strip() or any(ord(c) < 32 and c not in "\r\n\t" for c in terms):
            raise ValueError("License terms must be nonempty UTF-8 text")
        license_name = "licenses/" + hashlib.sha256(terms.encode()).hexdigest()[:20] + ".txt"
        entries[license_name] = terms.encode()
        credits.append(f"{slot} | {entry['credit']} | {entry['license']} | {license_name}")
    entries["CREDITS.txt"] = ("\n".join(credits) + "\n").encode()
    output = io.BytesIO()
    with zipfile.ZipFile(output, "w") as archive:
        for name, data in sorted(entries.items()):
            info = zipfile.ZipInfo(name, (1980, 1, 1, 0, 0, 0))
            info.create_system = 3
            info.external_attr = 0o100644 << 16
            archive.writestr(info, data)
    if output.tell() > MAX_PACK:
        raise ValueError("Resource pack exceeds size limit")
    return output.getvalue()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("manifest", type=Path)
    parser.add_argument("asset_dir", type=Path)
    parser.add_argument("output", type=Path, help="Path to a new ZIP file")
    args = parser.parse_args()
    try:
        pack = build(args.manifest, args.asset_dir)
        with args.output.open("xb") as file:
            file.write(pack)
    except (ValueError, OSError, RecursionError, zlib.error) as error:
        parser.exit(2, f"Pack not created: {error}\n")
    print(f"{len(pack)} bytes\nresource-pack-sha1={hashlib.sha1(pack).hexdigest()}\n"
          f"SHA-256 {hashlib.sha256(pack).hexdigest()}")


if __name__ == "__main__":
    main()
