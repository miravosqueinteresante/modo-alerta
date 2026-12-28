#!/usr/bin/env python3
"""Generate NERV-9 PWA icons using only the Python standard library."""

from __future__ import annotations

import struct
import zlib
from pathlib import Path

BG = (5, 8, 13)
PANEL = (17, 29, 42)
ORANGE = (255, 107, 26)
CYAN = (69, 230, 255)
INK = (233, 242, 244)


def write_png(path: Path, width: int, height: int, rows: list[bytearray]) -> None:
    def chunk(tag: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    raw = b"".join(b"\x00" + bytes(row) for row in rows)
    png = (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 2, 0, 0, 0))
        + chunk(b"IDAT", zlib.compress(raw, 9))
        + chunk(b"IEND", b"")
    )
    path.write_bytes(png)


def fill_rect(rows: list[bytearray], x0: int, y0: int, x1: int, y1: int, color: tuple[int, int, int]) -> None:
    for y in range(max(0, y0), min(len(rows), y1)):
        row = rows[y]
        for x in range(max(0, x0), min(len(row) // 3, x1)):
            row[x * 3 : x * 3 + 3] = bytes(color)


def draw_icon(size: int) -> list[bytearray]:
    rows = [bytearray(bytes(BG) * size) for _ in range(size)]
    margin = max(4, size // 14)
    border = max(2, size // 36)
    fill_rect(rows, margin, margin, size - margin, size - margin, ORANGE)
    fill_rect(rows, margin + border, margin + border, size - margin - border, size - margin - border, BG)

    inner_x0 = size * 22 // 100
    inner_x1 = size * 78 // 100
    inner_y0 = size * 24 // 100
    inner_y1 = size * 76 // 100
    fill_rect(rows, inner_x0, inner_y0, inner_x1, inner_y1, PANEL)

    # Geometric river wave: three cyan bars shrinking toward the bottom and an orange level marker.
    bar_h = max(3, size // 22)
    gap = max(3, size // 18)
    widths = [1.0, 0.78, 0.56]
    y = inner_y0 + (inner_y1 - inner_y0 - (bar_h * 3 + gap * 2)) // 2
    for ratio in widths:
        x1 = inner_x0 + int((inner_x1 - inner_x0) * ratio)
        fill_rect(rows, inner_x0 + size // 20, y, x1, y + bar_h, CYAN)
        y += bar_h + gap

    marker_w = max(4, size // 24)
    mx = inner_x1 - size * 16 // 100
    fill_rect(rows, mx, inner_y0 + size // 12, mx + marker_w, inner_y1 - size // 12, ORANGE)
    fill_rect(rows, mx + marker_w, inner_y0 + size // 12, mx + marker_w * 2, inner_y0 + size // 8, INK)
    return rows


def main() -> None:
    out = Path(__file__).resolve().parent.parent / "public" / "icons"
    out.mkdir(parents=True, exist_ok=True)
    for name, size in (("icon-192.png", 192), ("icon-512.png", 512), ("maskable-512.png", 512)):
        rows = draw_icon(size)
        if name.startswith("maskable"):
            # Maskable icons need the mark inside the central safe zone; shrink content by padding the canvas.
            pad = size * 10 // 100
            padded = [bytearray(bytes(BG) * size) for _ in range(size)]
            for y in range(pad, size - pad):
                padded[y][pad * 3 : (size - pad) * 3] = rows[y - pad][pad * 3 : (size - pad) * 3]
            rows = padded
        write_png(out / name, size, size, rows)
    print(f"Generated icons in {out}")


if __name__ == "__main__":
    main()
