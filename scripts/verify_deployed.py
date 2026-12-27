from __future__ import annotations

import argparse
import json
import sys
import time
from datetime import datetime
from pathlib import Path

import requests

from snapshot_gate import validate_snapshot

USER_AGENT = "ModoAlerta-verify/0.1 (+https://github.com/miravosqueinteresante/modo-alerta)"


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Verifica el snapshot publicado en Pages")
    parser.add_argument("--url", required=True)
    parser.add_argument("--artifact", required=True, type=Path)
    parser.add_argument("--version", required=True)
    parser.add_argument("--attempts", type=int, default=6)
    parser.add_argument("--delay", type=float, default=20.0)
    args = parser.parse_args(argv)

    artifact = json.loads(args.artifact.read_text(encoding="utf-8"))
    expected = artifact.get("generated_at")
    if not isinstance(expected, str):
        print("ERROR: artefacto sin generated_at", file=sys.stderr)
        return 1
    try:
        reference = datetime.fromisoformat(expected.replace("Z", "+00:00"))
    except ValueError:
        print(f"ERROR: generated_at inválido en artefacto: {expected}", file=sys.stderr)
        return 1

    errors: list[str] = []
    for attempt in range(1, args.attempts + 1):
        try:
            response = requests.get(
                args.url,
                params={"v": args.version},
                headers={"User-Agent": USER_AGENT, "Cache-Control": "no-cache"},
                timeout=20,
            )
            response.raise_for_status()
            deployed = response.json()
            deployed_generated = deployed.get("generated_at")
            if deployed_generated != expected:
                raise ValueError(
                    f"generated_at desplegado ({deployed_generated}) != artefacto ({expected})"
                )
            gate_errors = validate_snapshot(deployed, reference)
            if gate_errors:
                raise ValueError("; ".join(gate_errors))
            print(f"OK: snapshot desplegado verificado (generated_at={expected})")
            return 0
        except Exception as exc:  # noqa: BLE001
            errors.append(f"intento {attempt}: {type(exc).__name__}: {exc}")
            if attempt < args.attempts and not isinstance(exc, ValueError):
                time.sleep(args.delay)
            elif isinstance(exc, ValueError):
                time.sleep(min(args.delay, 2.0))

    for error in errors:
        print(f"ERROR: {error}", file=sys.stderr)
    return 1


if __name__ == "__main__":
    raise SystemExit(main())
