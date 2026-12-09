# Optional static texture packs

Alpha.2 renders the physical relay assembly using vanilla display entities. No pack is required to see its shape or switching coil. The optional compiler maps the three logical slots to oxidized copper, sea lantern and prismarine crystals respectively. Accepting this pack also changes other uses of the same vanilla textures. The default sample only changes the lit coil material.

## Compile a pack

From the repository root, run the following with Python 3.10 or newer. Choose a new output filename on each build.

```sh
python tools/palette_pack.py tools/palette-example.json . discoverycore-palette.zip
```

The sample processes the original lit indicator artwork in this repository and includes its Apache license. To use your art, create a local asset directory, copy in your licensed PNGs and their license texts, and write a manifest in the same format. The second CLI argument selects the root for all input assets. The manifest may target any subset of `block/indicator`, `block/indicator_lit` and `item/token`.

For each entry, record the artist's credit, license name and a relative UTF-8 license text file. Set `redistribution_approved` to true only after reviewing the asset's actual redistribution terms. The compiler packages the supplied credit and terms. It cannot determine ownership or grant a license, and mod code and artwork can have different terms. Keep any additional required notices with the supplied license text.

## Boundaries

| Input or output | Limit or handling |
| --- | --- |
| Manifest | UTF-8 JSON, 16 KiB, unique fields, 1–3 known slots |
| Local input | Relative paths resolved under the chosen asset directory, regular files only |
| Texture | Static noninterlaced 8-bit RGB/RGBA PNG, square 16, 32 or 64 px, ≤64 KiB on disk |
| Pixel data | Up to 16,448 scanline bytes per image, bounded decompression |
| License | Nonempty UTF-8 text, ≤32 KiB per entry |
| Output | Fixed archive paths, stripped PNG metadata, up to 256 KiB for the whole ZIP |

The compiler checks chunk checksums and boundaries, decodes the scanline filters, then re-encodes the pixel data. The ZIP contains the normalized textures, pack metadata, credits and license text. It builds locally without reading mod JARs, interpreting game code or fetching URLs. Java renderers, animations, shaders, sounds and arbitrary model definitions need separate support.

## Offer the pack

Host the resulting ZIP at a stable HTTPS URL you control. Configure the dedicated server using the digest printed by the compiler:

```properties
resource-pack=https://packs.example.org/discoverycore-palette.zip
resource-pack-sha1=<40 hex digits printed by the compiler>
require-resource-pack=false
```

Restart the server and let each client use the standard pack prompt. Update the digest and hosted file together when publishing a new ZIP. The compiler also prints SHA-256 for independent integrity checks. The sample sets both the minimum and maximum resource pack format to `104.0` (`[104, 0]`) for Minecraft 26.4 (historical 26.3 alpha.2 used `97.1`).

The 256 KiB cap covers each artifact produced by this compiler. Minecraft controls downloads, user consent, disk cache retention and loading. Arbitrary third-party pack URLs and the size of Minecraft's global cache fall outside the compiler's controls. The fixture's built-in palette works without external hosting. The optional loopback scenario exercises both acceptance and refusal with real Minecraft clients. An operator's public HTTPS endpoint and cache policy require their own deployment checks. [Game test procedure](TESTING.md)

Run the pack tests with `python -m unittest discover -s tools -p "test_*.py"`.
