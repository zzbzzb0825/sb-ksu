#!/usr/bin/env python3
"""Decode the sb launcher icon (stored base64, text-only push) and generate
adaptive foreground + legacy mipmap icons over the upstream resources."""
import base64, io, pathlib
from PIL import Image, ImageDraw

root = pathlib.Path(__file__).resolve().parents[2]
data = base64.b64decode((root / ".github/sb/icon.png.b64").read_text())
img = Image.open(io.BytesIO(data)).convert("RGB")
res = root / "manager/app/src/main/res"
fg_dir = res / "drawable-xxxhdpi"; fg_dir.mkdir(parents=True, exist_ok=True)
img.resize((432, 432), Image.LANCZOS).save(fg_dir / "ic_launcher_foreground_sb.png", optimize=True)
for density, size in {"mdpi":48,"hdpi":72,"xhdpi":96,"xxhdpi":144,"xxxhdpi":192}.items():
    d = res / f"mipmap-{density}"; d.mkdir(parents=True, exist_ok=True)
    im = img.resize((size, size), Image.LANCZOS)
    im.save(d / "ic_launcher.webp", quality=92, method=6)
    rgba = im.convert("RGBA"); mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).ellipse([0, 0, size, size], fill=255)
    rgba.putalpha(mask); rgba.save(d / "ic_launcher_round.webp", quality=92, method=6)
print("sb icon applied")
