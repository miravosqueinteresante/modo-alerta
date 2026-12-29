#!/usr/bin/env python3
"""Generate Modo Alerta PWA icons (wave + level marker) using only the Python standard library."""

from __future__ import annotations

import math
import struct
import zlib
from pathlib import Path
from typing import Callable, Iterable

BG = (5, 8, 13)
GRID = (14, 27, 40)
TEAL = (27, 127, 150)
ORANGE = (255, 107, 26)
CYAN = (69, 230, 255)
INK = (233, 242, 244)

ART_SIZE = 1024.0
SUPERSAMPLE = 2

Point = tuple[float, float]
Inside = Callable[[float, float], bool]
Shape = tuple[tuple[int, int, int], tuple[float, float, float, float], Inside]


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


def cubic_points(p0: Point, p1: Point, p2: Point, p3: Point, steps: int = 24) -> list[Point]:
    points: list[Point] = []
    for index in range(steps + 1):
        t = index / steps
        u = 1.0 - t
        x = u**3 * p0[0] + 3 * u**2 * t * p1[0] + 3 * u * t**2 * p2[0] + t**3 * p3[0]
        y = u**3 * p0[1] + 3 * u**2 * t * p1[1] + 3 * u * t**2 * p2[1] + t**3 * p3[1]
        points.append((x, y))
    return points


def wave_points(*segments: tuple[Point, Point, Point, Point]) -> list[Point]:
    points: list[Point] = []
    for segment in segments:
        points.extend(cubic_points(*segment))
    return points


def distance_to_segment_sq(px: float, py: float, a: Point, b: Point) -> float:
    dx = b[0] - a[0]
    dy = b[1] - a[1]
    if dx == 0 and dy == 0:
        return (px - a[0]) ** 2 + (py - a[1]) ** 2
    t = ((px - a[0]) * dx + (py - a[1]) * dy) / (dx * dx + dy * dy)
    t = max(0.0, min(1.0, t))
    qx = a[0] + t * dx
    qy = a[1] + t * dy
    return (px - qx) ** 2 + (py - qy) ** 2


def inside_polyline(points: list[Point], half_width: float) -> Inside:
    limit = half_width * half_width

    def check(x: float, y: float) -> bool:
        for index in range(len(points) - 1):
            if distance_to_segment_sq(x, y, points[index], points[index + 1]) <= limit:
                return True
        return False

    return check


def inside_rect(x0: float, y0: float, x1: float, y1: float) -> Inside:
    return lambda x, y: x0 <= x <= x1 and y0 <= y <= y1


def inside_capsule(a: Point, b: Point, radius: float) -> Inside:
    limit = radius * radius
    return lambda x, y: distance_to_segment_sq(x, y, a, b) <= limit


def inside_polygon(points: list[Point]) -> Inside:
    def check(x: float, y: float) -> bool:
        inside = False
        j = len(points) - 1
        for i in range(len(points)):
            xi, yi = points[i]
            xj, yj = points[j]
            if (yi > y) != (yj > y) and x < (xj - xi) * (y - yi) / (yj - yi) + xi:
                inside = not inside
            j = i
        return inside

    return check


def stroke_shape(points: list[Point], width: float, color: tuple[int, int, int]) -> Shape:
    half = width / 2.0
    xs = [p[0] for p in points]
    ys = [p[1] for p in points]
    return color, (min(xs) - half, min(ys) - half, max(xs) + half, max(ys) + half), inside_polyline(points, half)


def rect_shape(x0: float, y0: float, x1: float, y1: float, color: tuple[int, int, int]) -> Shape:
    return color, (x0, y0, x1, y1), inside_rect(x0, y0, x1, y1)


def grid_shapes() -> list[Shape]:
    shapes: list[Shape] = []
    for value in range(0, 1025, 64):
        shapes.append(rect_shape(value - 1, 0, value + 1, 1024, GRID))
        shapes.append(rect_shape(0, value - 1, 1024, value + 1, GRID))
    return shapes


def art_shapes() -> list[Shape]:
    back_wave = stroke_shape(
        wave_points(
            ((258, 704), (352, 704), (394, 650), (474, 650)),
            ((474, 650), (566, 650), (610, 704), (706, 704)),
        ),
        54,
        TEAL,
    )
    main_wave = stroke_shape(
        wave_points(
            ((188, 604), (304, 604), (334, 438), (470, 438)),
            ((470, 438), (586, 438), (620, 552), (680, 562)),
        ),
        94,
        CYAN,
    )
    marker = (
        ORANGE,
        (722, 268, 790, 752),
        inside_capsule((756, 302), (756, 718), 34),
    )
    level_tick = rect_shape(722, 574, 790, 602, INK)
    beacon = (
        ORANGE,
        (698, 178, 814, 294),
        inside_polygon([(756, 178), (814, 236), (756, 294), (698, 236)]),
    )
    beacon_cutout = (
        BG,
        (728, 208, 784, 264),
        inside_polygon([(756, 208), (784, 236), (756, 264), (728, 236)]),
    )
    beacon_core = rect_shape(748, 228, 764, 244, INK)
    return [back_wave, main_wave, marker, level_tick, beacon, beacon_cutout, beacon_core]


def scale_shape(shape: Shape, scale: float) -> Shape:
    if scale == 1.0:
        return shape
    color, (x0, y0, x1, y1), inside = shape

    def mapped(x: float, y: float) -> bool:
        return inside((x - 512.0) / scale + 512.0, (y - 512.0) / scale + 512.0)

    bbox = (
        512.0 + scale * (x0 - 512.0),
        512.0 + scale * (y0 - 512.0),
        512.0 + scale * (x1 - 512.0),
        512.0 + scale * (y1 - 512.0),
    )
    return color, bbox, mapped


def paint_shape(rows: list[bytearray], size: int, shape: Shape) -> None:
    color, (x0, y0, x1, y1), inside = shape
    unit = ART_SIZE / size
    px0 = max(0, int(math.floor(x0 / unit)))
    py0 = max(0, int(math.floor(y0 / unit)))
    px1 = min(size, int(math.ceil(x1 / unit)))
    py1 = min(size, int(math.ceil(y1 / unit)))
    if px0 >= px1 or py0 >= py1:
        return
    sample_offsets = [(index + 0.5) / SUPERSAMPLE for index in range(SUPERSAMPLE)]
    total = SUPERSAMPLE * SUPERSAMPLE
    for py in range(py0, py1):
        y_base = py * unit
        row = rows[py]
        for px in range(px0, px1):
            x_base = px * unit
            covered = 0
            for oy in sample_offsets:
                y = y_base + oy * unit
                for ox in sample_offsets:
                    if inside(x_base + ox * unit, y):
                        covered += 1
            if covered == 0:
                continue
            index = px * 3
            for channel in range(3):
                old = row[index + channel]
                row[index + channel] = (old * (total - covered) + color[channel] * covered + total // 2) // total


def render(size: int, art_scale: float = 1.0) -> list[bytearray]:
    rows = [bytearray(bytes(BG) * size) for _ in range(size)]
    for shape in grid_shapes():
        paint_shape(rows, size, shape)
    for shape in art_shapes():
        paint_shape(rows, size, scale_shape(shape, art_scale))
    return rows


def main() -> None:
    out = Path(__file__).resolve().parent.parent / "public" / "icons"
    out.mkdir(parents=True, exist_ok=True)
    targets: Iterable[tuple[str, int, float]] = (
        ("icon-192.png", 192, 1.0),
        ("icon-512.png", 512, 1.0),
        ("maskable-512.png", 512, 0.86),
        ("apple-touch-icon.png", 180, 1.0),
    )
    for name, size, art_scale in targets:
        write_png(out / name, size, size, render(size, art_scale))
    print(f"Generated icons in {out}")


if __name__ == "__main__":
    main()
