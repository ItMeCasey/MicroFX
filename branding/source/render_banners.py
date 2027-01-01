"""Renders MicroFX banners (banner.png + h_*.png) via headless Chrome."""
import subprocess
from pathlib import Path

CHROME = r"C:\Program Files\Google\Chrome\Application\chrome.exe"
SRC = Path(__file__).resolve().parent / "banners.html"
OUT = Path(__file__).resolve().parent.parent / "banners"
OUT.mkdir(parents=True, exist_ok=True)

TARGETS = [
    ("banner", 800, 150, 2),
    ("h_world", 800, 46, 2),
    ("h_items", 800, 46, 2),
    ("h_settings", 800, 46, 2),
    ("h_faq", 800, 46, 2),
]

for name, w, h, scale in TARGETS:
    url = SRC.as_uri() + "#" + name
    out_file = OUT / f"{name}.png"
    cmd = [
        CHROME,
        "--headless=new",
        "--disable-gpu",
        "--hide-scrollbars",
        f"--force-device-scale-factor={scale}",
        f"--window-size={w},{h}",
        f"--screenshot={out_file}",
        url,
    ]
    subprocess.run(cmd, check=True)
    print(f"Rendered {out_file} ({w*scale}x{h*scale})")
