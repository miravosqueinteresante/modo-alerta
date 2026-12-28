from __future__ import annotations

import argparse
import re
import sys
import time
from urllib.parse import urljoin

import requests

USER_AGENT = "ModoAlerta-verify-web/0.1 (+https://github.com/miravosqueinteresante/modo-alerta)"


def verify_web_html(html: str) -> list[str]:
    errors: list[str] = []
    if not re.search(r'id=["\']app["\']', html):
        errors.append('HTML sin elemento id="app"')
    csp = re.search(
        r'<meta[^>]+http-equiv=["\']Content-Security-Policy["\']', html, re.IGNORECASE
    )
    if not csp:
        errors.append("HTML sin meta CSP")
    else:
        before = [
            ("script", r"<script\b"),
            ("stylesheet", r'<link[^>]+rel=["\']stylesheet["\']'),
            ("manifest", r'<link[^>]+rel=["\']manifest["\']'),
        ]
        for label, pattern in before:
            match = re.search(pattern, html, re.IGNORECASE)
            if match and match.start() < csp.start():
                errors.append(f"CSP debe aparecer antes de {label} en <head>")
    if not re.search(r'<script[^>]+type=["\']module["\']', html, re.IGNORECASE):
        errors.append("HTML sin script type=module")
    if not re.search(r'<link[^>]+rel=["\']manifest["\']', html, re.IGNORECASE):
        errors.append("HTML sin link manifest")
    return errors


def verify_manifest(data: object) -> list[str]:
    if not isinstance(data, dict):
        return ["manifest no es un objeto JSON"]
    errors: list[str] = []
    if data.get("name") != "Modo Alerta":
        errors.append("manifest.name distinto de 'Modo Alerta'")
    if data.get("start_url") != "/modo-alerta/":
        errors.append("manifest.start_url distinto de '/modo-alerta/'")
    icons = data.get("icons")
    if not isinstance(icons, list) or len(icons) < 3:
        errors.append("manifest sin 3 iconos")
    return errors


def verify_sw(body: str) -> list[str]:
    if not body.strip():
        return ["sw.js vacío"]
    errors: list[str] = []
    if "precacheAndRoute" not in body and "workbox" not in body.lower():
        errors.append("sw.js no parece un service worker de Workbox")
    if re.search(r'url\s*:\s*["\'](?:\./)?snapshot\.json["\']', body):
        errors.append("sw.js no debe precachear snapshot.json")
    return errors


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Verifica la PWA publicada en GitHub Pages")
    parser.add_argument("--root-url", required=True)
    parser.add_argument("--version", required=True)
    parser.add_argument("--attempts", type=int, default=6)
    parser.add_argument("--delay", type=float, default=20.0)
    args = parser.parse_args(argv)

    root = args.root_url.rstrip("/") + "/"
    manifest_url = urljoin(root, "manifest.webmanifest")
    sw_url = urljoin(root, "sw.js")
    headers = {"User-Agent": USER_AGENT, "Cache-Control": "no-cache"}
    errors: list[str] = []

    for attempt in range(1, args.attempts + 1):
        try:
            response = requests.get(
                root, params={"v": args.version}, headers=headers, timeout=20
            )
            response.raise_for_status()
            problems = verify_web_html(response.text)

            manifest_response = requests.get(
                manifest_url, params={"v": args.version}, headers=headers, timeout=20
            )
            manifest_response.raise_for_status()
            problems.extend(verify_manifest(manifest_response.json()))

            sw_response = requests.get(
                sw_url, params={"v": args.version}, headers=headers, timeout=20
            )
            sw_response.raise_for_status()
            problems.extend(verify_sw(sw_response.text))

            if problems:
                raise ValueError("; ".join(problems))
            print(f"OK: web desplegada verificada ({root})")
            return 0
        except Exception as exc:  # noqa: BLE001
            errors.append(f"intento {attempt}: {type(exc).__name__}: {exc}")
            if attempt < args.attempts:
                wait = min(args.delay, 2.0) if isinstance(exc, ValueError) else args.delay
                time.sleep(wait)

    for error in errors:
        print(f"ERROR: {error}", file=sys.stderr)
    return 1


if __name__ == "__main__":
    raise SystemExit(main())
