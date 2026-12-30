#!/usr/bin/env python3
"""Safely extract a ZIP archive into a destination directory."""

from __future__ import annotations

import argparse
import shutil
import stat
import sys
import zipfile
from pathlib import Path, PurePosixPath

MAX_FILES = 20_000
MAX_UNCOMPRESSED_BYTES = 512 * 1024 * 1024


def safe_extract(archive: Path, destination: Path) -> int:
    if not archive.is_file():
        raise FileNotFoundError(f"Archive not found: {archive}")

    destination = destination.resolve()
    destination.mkdir(parents=True, exist_ok=True)

    with zipfile.ZipFile(archive) as zf:
        entries = zf.infolist()
        if len(entries) > MAX_FILES:
            raise ValueError(f"Archive contains too many entries: {len(entries)}")

        total_size = sum(info.file_size for info in entries)
        if total_size > MAX_UNCOMPRESSED_BYTES:
            raise ValueError(
                f"Uncompressed size exceeds limit: {total_size} bytes"
            )

        validated = []
        for info in entries:
            name = info.filename.replace("\\", "/")
            member = PurePosixPath(name)

            if member.is_absolute() or ".." in member.parts:
                raise ValueError(f"Unsafe path in ZIP: {info.filename}")

            mode = info.external_attr >> 16
            if stat.S_ISLNK(mode):
                raise ValueError(f"Symbolic links are not allowed: {info.filename}")

            target = (destination / Path(*member.parts)).resolve()
            if target != destination and destination not in target.parents:
                raise ValueError(f"Path escapes destination: {info.filename}")

            if info.flag_bits & 0x1:
                raise ValueError(f"Encrypted entries are not supported: {info.filename}")

            validated.append((info, target))

        for info, target in validated:
            if info.is_dir():
                target.mkdir(parents=True, exist_ok=True)
                continue

            target.parent.mkdir(parents=True, exist_ok=True)
            with zf.open(info, "r") as source, target.open("wb") as output:
                shutil.copyfileobj(source, output)

        return len(validated)


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Extract a ZIP file safely into a destination folder."
    )
    parser.add_argument("archive", nargs="?", default="LiteBrowser.zip")
    parser.add_argument("destination", nargs="?", default="LiteBrowser")
    args = parser.parse_args()

    try:
        count = safe_extract(Path(args.archive), Path(args.destination))
    except (OSError, zipfile.BadZipFile, ValueError, RuntimeError) as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1

    print(f"Extraction complete: {count} entries -> {args.destination}/")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
