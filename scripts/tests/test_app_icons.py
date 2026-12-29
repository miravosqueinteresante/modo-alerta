from __future__ import annotations

import hashlib
import json
import struct
import xml.etree.ElementTree as ET
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
WEB_ICONS = ROOT / "web" / "public" / "icons"
ANDROID_RES = ROOT / "app" / "src" / "main" / "res"
ANDROID_NS = "{http://schemas.android.com/apk/res/android}"
SVG_NS = "{http://www.w3.org/2000/svg}"


def _png_size(path: Path) -> tuple[int, int]:
    data = path.read_bytes()
    assert data[:8] == b"\x89PNG\r\n\x1a\n", path
    return struct.unpack(">II", data[16:24])


def _png_colors(path: Path) -> set[tuple[int, int, int]]:
    data = path.read_bytes()
    width, height = struct.unpack(">II", data[16:24])
    assert data[24:26] == b"\x08\x02", path
    offset = 8
    idat = bytearray()
    while offset < len(data):
        length = struct.unpack(">I", data[offset : offset + 4])[0]
        tag = data[offset + 4 : offset + 8]
        body = data[offset + 8 : offset + 8 + length]
        if tag == b"IDAT":
            idat.extend(body)
        offset += 12 + length
    raw = zlib.decompress(bytes(idat))
    stride = 1 + width * 3
    colors: set[tuple[int, int, int]] = set()
    for y in range(height):
        row = raw[y * stride : (y + 1) * stride]
        assert row[0] == 0
        for x in range(width):
            start = 1 + x * 3
            colors.add((row[start], row[start + 1], row[start + 2]))
    return colors


def test_web_master_svg_uses_selected_icon_concept():
    icon_text = (WEB_ICONS / "icon.svg").read_text(encoding="utf-8")
    favicon_text = (WEB_ICONS / "favicon.svg").read_text(encoding="utf-8")
    assert icon_text == favicon_text
    assert 'viewBox="0 0 1024 1024"' in icon_text
    assert '<rect x="36" y="36" width="440"' not in icon_text

    root = ET.fromstring(icon_text)
    paths = root.findall(f"{SVG_NS}path")
    rects = root.findall(f"{SVG_NS}rect")
    strokes = {(p.get("stroke"), p.get("stroke-width")) for p in paths}
    assert ("#1B7F96", "54") in strokes
    assert ("#45E6FF", "94") in strokes
    assert any(p.get("fill") == "#FF6B1A" and "M756 178" in p.get("d", "") for p in paths)
    assert any(r.get("fill") == "#FF6B1A" and r.get("x") == "722" and r.get("width") == "68" for r in rects)
    assert any(r.get("fill") == "#E9F2F4" for r in rects)


def test_web_png_icons_have_expected_sizes():
    expected = {
        "icon-192.png": (192, 192),
        "icon-512.png": (512, 512),
        "maskable-512.png": (512, 512),
        "apple-touch-icon.png": (180, 180),
    }
    for name, size in expected.items():
        path = WEB_ICONS / name
        assert path.exists(), name
        assert _png_size(path) == size, name
        colors = _png_colors(path)
        assert (5, 8, 13) in colors, name
        assert (69, 230, 255) in colors, name
        assert (255, 107, 26) in colors, name


def test_web_html_and_manifest_reference_icon_assets():
    html = (ROOT / "web" / "index.html").read_text(encoding="utf-8")
    vite = (ROOT / "web" / "vite.config.ts").read_text(encoding="utf-8")
    assert 'rel="apple-touch-icon"' in html
    assert "icons/apple-touch-icon.png" in html
    for icon in ("icons/icon-192.png", "icons/icon-512.png", "icons/maskable-512.png"):
        assert icon in vite


def test_web_dist_index_is_lf_and_has_icon_links():
    dist_index = (ROOT / "web" / "dist" / "index.html").read_bytes()
    assert b"\r" not in dist_index
    text = dist_index.decode("utf-8")
    assert 'rel="apple-touch-icon"' in text
    assert "/modo-alerta/icons/apple-touch-icon.png" in text
    manifest = json.loads(
        (ROOT / "web" / "dist" / "manifest.webmanifest").read_text(encoding="utf-8")
    )
    assert {icon["src"] for icon in manifest["icons"]} == {
        "icons/icon-192.png",
        "icons/icon-512.png",
        "icons/maskable-512.png",
    }


def test_web_dist_sw_revisions_match_lf_icon_assets():
    sw = (ROOT / "web" / "dist" / "sw.js").read_text(encoding="utf-8")
    for name in ("favicon.svg", "icon.svg"):
        assert b"\r" not in (ROOT / "web" / "public" / "icons" / name).read_bytes(), name
    for name in ("favicon.svg", "icon.svg", "icon-192.png", "icon-512.png", "maskable-512.png"):
        data = (ROOT / "web" / "dist" / "icons" / name).read_bytes()
        if name.endswith(".svg"):
            assert b"\r" not in data, name
        revision = hashlib.md5(data).hexdigest()
        assert f'url:"icons/{name}",revision:"{revision}"' in sw, name


def test_android_manifest_declares_launcher_icons():
    manifest = (ROOT / "app" / "src" / "main" / "AndroidManifest.xml").read_text(encoding="utf-8")
    assert 'android:icon="@mipmap/ic_launcher"' in manifest
    assert 'android:roundIcon="@mipmap/ic_launcher_round"' in manifest


def test_android_adaptive_icon_resources():
    adaptive = [
        ANDROID_RES / "mipmap-anydpi-v26" / "ic_launcher.xml",
        ANDROID_RES / "mipmap-anydpi-v26" / "ic_launcher_round.xml",
    ]
    for path in adaptive:
        assert path.exists(), path
        root = ET.fromstring(path.read_text(encoding="utf-8"))
        assert root.tag.endswith("adaptive-icon")
        refs = {child.tag: child.get(f"{ANDROID_NS}drawable") for child in root}
        assert refs["background"] == "@drawable/ic_launcher_background"
        assert refs["foreground"] == "@drawable/ic_launcher_foreground"
        assert refs["monochrome"] == "@drawable/ic_launcher_monochrome"

    background = ET.fromstring(
        (ANDROID_RES / "drawable" / "ic_launcher_background.xml").read_text(encoding="utf-8")
    )
    assert background.tag == "vector"
    bg_paths = background.findall("path")
    fills = {p.get(f"{ANDROID_NS}fillColor") for p in bg_paths}
    strokes = {p.get(f"{ANDROID_NS}strokeColor") for p in bg_paths}
    assert "#05080D" in fills
    assert "#0E1B28" in strokes

    foreground = ET.fromstring(
        (ANDROID_RES / "drawable" / "ic_launcher_foreground.xml").read_text(encoding="utf-8")
    )
    assert foreground.get(f"{ANDROID_NS}width") == "108dp"
    assert foreground.get(f"{ANDROID_NS}height") == "108dp"
    assert foreground.get(f"{ANDROID_NS}viewportWidth") == "1024"
    group = foreground.find("group")
    assert group is not None
    assert group.get(f"{ANDROID_NS}scaleX") == "0.76"
    assert group.get(f"{ANDROID_NS}scaleY") == "0.76"
    assert group.get(f"{ANDROID_NS}pivotX") == "477.5"
    assert group.get(f"{ANDROID_NS}pivotY") == "465"
    assert group.get(f"{ANDROID_NS}translateX") == "34.5"
    assert group.get(f"{ANDROID_NS}translateY") == "47"
    paths = group.findall("path")
    assert any(p.get(f"{ANDROID_NS}strokeColor") == "#45E6FF" for p in paths)
    assert any(p.get(f"{ANDROID_NS}fillColor") == "#FF6B1A" for p in paths)
    assert any(p.get(f"{ANDROID_NS}strokeColor") == "#1B7F96" for p in paths)

    monochrome = ET.fromstring(
        (ANDROID_RES / "drawable" / "ic_launcher_monochrome.xml").read_text(encoding="utf-8")
    )
    colors = {
        value
        for p in monochrome.iter("path")
        for key, value in p.attrib.items()
        if key.endswith(("fillColor", "strokeColor"))
    }
    assert colors <= {"#FFFFFFFF", "#FFFFFF", "#00000000"}
