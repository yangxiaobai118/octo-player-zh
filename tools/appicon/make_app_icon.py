"""SoulCold's icons, drawn from one picture: soulcold-source.png (1024 square, the snowflake
and the S mark on a dark navy ground).

  python make_app_icon.py        writes the phone's adaptive icon layers and launch art,
                                 the store icon and F-Droid's icon, and the desktop's
                                 icons (PNG, ICO, ICNS); the desktop and SwiftUI code
                                 draws the same picture at run time
  python make_app_icon.py ios    writes the iPhone app's icon: ios/AppIcon.icon and the
                                 flat ios/Resources/AppIcon.png, and the launch art
  python make_app_icon.py logo FILE
                                 writes the logo: the mark on a clear 1024 square
  python make_app_icon.py preview DIR
                                 writes previews in DIR

Needs only Pillow. Run with PYTHONUTF8=1.
"""
from __future__ import annotations

import json
import math
import sys
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent
SRC = HERE / "soulcold-source.png"
ART = HERE / "snowflake.png"          # the mark alone on a clear square, written here
RES = ROOT / "app/src/main/res"
STORE = ROOT / "app/src/main/ic_launcher-playstore.png"
FDROID = ROOT / "fdroid/soulcold.png"
ICONS = ROOT / "desktop/icons"
IOS_ICON_FILE = ROOT / "ios/AppIcon.icon"
IOS_FLAT = ROOT / "ios/Resources/AppIcon.png"
IOS_LAUNCH = ROOT / "ios/Launch.xcassets/LaunchSnowflake.imageset"
IOS_MARK = ROOT / "ios/Launch.xcassets/SoulColdMark.imageset"
IOS_SIZE = 1024

# Shapes the desktop icons are cut to (the same numbers as IconShape in SnowflakeArt.kt).
FLAT_MARGIN, FLAT_RADIUS = 0.03, 0.20
MAC_MARGIN, MAC_RADIUS = 100 / 1024, 0.225 * (824 / 1024)
ICO_SIZES = [16, 20, 24, 30, 32, 36, 40, 48, 60, 64, 72, 80, 96, 128, 256]
ICNS_TYPES = [("icp4", 16), ("icp5", 32), ("icp6", 64), ("ic07", 128), ("ic08", 256),
              ("ic09", 512), ("ic11", 32), ("ic12", 64), ("ic13", 256), ("ic14", 512)]

# How far the mark's ink reaches from the centre, as a share of the side it is drawn in.
ADAPTIVE_REACH = 0.2685      # 29/108: launchers show the middle 66dp of the 108dp layer
SQUARE_REACH = 0.44
SPLASH_REACH = 0.29
LAUNCH_REACH = 0.44

# The launch picture the phone's opening crops, in its own 288-unit square: where the mark's
# box starts and how wide it is (SignInScreen.kt keeps the same three numbers).
PICTURE_SIDE = 288.0
PICTURE_ART_WIDE = 142.72
PICTURE_ART_LEFT = (PICTURE_SIDE - PICTURE_ART_WIDE) / 2
PICTURE_ART_TOP = (PICTURE_SIDE - PICTURE_ART_WIDE) / 2


def rgb(h: str) -> tuple[int, int, int]:
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def srgb(h: str) -> str:
    r, g, b = [v / 255 for v in rgb(h)]
    return f"srgb:{r:.5f},{g:.5f},{b:.5f},1.00000"


# The navy the picture's ground is: sampled from its corners when the script loads it.
def ground_colours(image: Image.Image) -> tuple[str, str]:
    w, h = image.size
    tl = image.getpixel((4, 4))
    br = image.getpixel((w - 5, h - 5))
    return ("#%02X%02X%02X" % tl[:3], "#%02X%02X%02X" % br[:3])


def mark() -> Image.Image:
    """The mark alone: the picture keyed off its dark ground, trimmed to its ink, kept in
    tools/appicon/snowflake.png. The alpha comes from the brightness above the ground, so the
    snowflake's glow stays soft and the ground turns clear."""
    source = Image.open(SRC).convert("RGB")
    pixels = source.load()
    w, h = source.size
    out = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    op = out.load()
    for y in range(h):
        for x in range(w):
            r, g, b = pixels[x, y]
            lum = 0.299 * r + 0.587 * g + 0.114 * b
            a = max(0.0, min(1.0, (lum - 26.0) / 150.0))
            if a > 0:
                op[x, y] = (r, g, b, int(round(a * 255)))
    bbox = out.getchannel("A").point(lambda v: 255 if v > 10 else 0).getbbox()
    if bbox:
        out = out.crop(bbox)
    # Keep the square: pad the shorter side so the mark's box is square and centred.
    side = max(out.size)
    square = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    square.paste(out, ((side - out.width) // 2, (side - out.height) // 2))
    square.save(ART, optimize=True)
    return square


def placed(mark_image: Image.Image, side: int, reach: float) -> Image.Image:
    """The mark centred on a clear `side` pixel square, its ink reaching `reach` of the side
    from the centre."""
    target = max(1, int(round(2 * reach * side)))
    scaled = mark_image.resize((target, target), Image.LANCZOS)
    out = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    out.alpha_composite(scaled, ((side - target) // 2, (side - target) // 2))
    return out


def tile(size: int, colours: tuple[str, str]) -> Image.Image:
    """The square behind the mark: the picture's own navy, lighter at the top left, with a
    soft light in the middle."""
    top, bottom = rgb(colours[0]), rgb(colours[1])
    out = Image.new("RGBA", (size, size))
    px = out.load()
    c = (size - 1) / 2 if size > 1 else 0
    rad = size * 0.5
    for y in range(size):
        for x in range(size):
            t = (x + y) / max(1, 2 * (size - 1))
            r = top[0] * (1 - t) + bottom[0] * t
            g = top[1] * (1 - t) + bottom[1] * t
            b = top[2] * (1 - t) + bottom[2] * t
            d = math.hypot(x - c, y - c) / rad
            glow = max(0.0, 1.0 - d) * 0.22
            px[x, y] = (int(round(r + (255 - r) * glow)), int(round(g + (255 - g) * glow)),
                        int(round(b + (255 - b) * glow)), 255)
    return out


def square(size: int, mark_image: Image.Image, colours) -> Image.Image:
    out = tile(size, colours)
    out.alpha_composite(placed(mark_image, size, SQUARE_REACH))
    return out


def rounded(art: Image.Image, size: int, margin: float, radius: float) -> Image.Image:
    """The square art in a rounded square with clear corners, as each system draws app icons."""
    base = art.resize((size, size), Image.LANCZOS)
    inset = int(round(size * margin))
    side = size - inset * 2
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle([inset, inset, inset + side - 1, inset + side - 1],
                                           radius=int(round(size * radius)), fill=255)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(base, (0, 0), mask)
    return out


def png_bytes(image: Image.Image) -> bytes:
    from io import BytesIO
    buf = BytesIO()
    image.save(buf, format="PNG", optimize=True)
    return buf.getvalue()


def dib(image: Image.Image) -> bytes:
    """A 32-bit Windows icon entry: its own bitmap, bottom row first, then the empty mask."""
    w, h = image.size
    mask_row = ((w + 31) // 32) * 4
    import struct
    head = struct.pack("<IiiHHIIiiII", 40, w, h * 2, 1, 32, 0, w * h * 4 + mask_row * h, 0, 0, 0, 0)
    body = bytearray()
    rgba = image.convert("RGBA")
    for y in range(h - 1, -1, -1):
        for x in range(w):
            r, g, b, a = rgba.getpixel((x, y))
            body += bytes((b, g, r, a))
    body += bytes(mask_row * h)
    return head + bytes(body)


def ico(squares: list[tuple[int, Image.Image]]) -> bytes:
    import struct
    entries, images = [], []
    offset = 6 + 16 * len(squares)
    for size, image in squares:
        data = png_bytes(image) if size >= 256 else dib(image)
        entries.append(struct.pack("<BBBBHHII", 0 if size == 256 else size, 0 if size == 256 else size,
                                   0, 0, 1, 32, len(data), offset))
        images.append(data)
        offset += len(data)
    return struct.pack("<HHH", 0, 1, len(squares)) + b"".join(entries) + b"".join(images)


def icns(squares: list[tuple[str, bytes]]) -> bytes:
    import struct
    body = b"".join(t.encode("ascii") + struct.pack(">I", 8 + len(data)) + data for t, data in squares)
    return b"icns" + struct.pack(">I", 8 + len(body)) + body


def background_vector(top: str, bottom: str) -> str:
    return ('<?xml version="1.0" encoding="utf-8"?>\n'
            "<!-- Made by tools/appicon/make_app_icon.py; change that, not this. -->\n"
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            '    xmlns:aapt="http://schemas.android.com/aapt"\n'
            '    android:width="108dp"\n    android:height="108dp"\n'
            '    android:viewportWidth="108"\n    android:viewportHeight="108">\n'
            '    <path android:pathData="M0,0H108V108H0Z">\n'
            '        <aapt:attr name="android:fillColor">\n'
            '            <gradient android:type="linear" android:startX="0" android:startY="0" '
            'android:endX="108" android:endY="108" '
            f'android:startColor="#FF{top.lstrip("#").upper()}" android:endColor="#FF{bottom.lstrip("#").upper()}" />\n'
            '        </aapt:attr>\n    </path>\n</vector>\n')


def launch_picture(mark_image: Image.Image, scale: int) -> Image.Image:
    """The 288-unit picture the phone's opening crops, at `scale` times its size: the mark's
    box where SignInScreen.kt looks for it."""
    side = int(PICTURE_SIDE * scale)
    box = int(round(PICTURE_ART_WIDE * scale))
    out = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    out.alpha_composite(mark_image.resize((box, box), Image.LANCZOS),
                        (int(round(PICTURE_ART_LEFT * scale)), int(round(PICTURE_ART_TOP * scale))))
    return out


def write_desktop(mark_image: Image.Image, colours) -> None:
    """The desktop's icon files: soulcold.png (Linux, the window), soulcold.ico (Windows) and
    soulcold.icns (macOS), each size cut to its system's shape."""
    ICONS.mkdir(parents=True, exist_ok=True)
    big = square(1024, mark_image, colours)
    flat = rounded(big, 512, FLAT_MARGIN, FLAT_RADIUS)
    flat.save(ICONS / "soulcold.png", optimize=True)
    (ICONS / "soulcold.ico").write_bytes(ico([
        (size, rounded(big, size, FLAT_MARGIN, FLAT_RADIUS)) for size in ICO_SIZES
    ]))
    (ICONS / "soulcold.icns").write_bytes(icns([
        (kind, png_bytes(rounded(big, size, MAC_MARGIN, MAC_RADIUS))) for kind, size in ICNS_TYPES
    ]))
    print("Wrote", *(str(p.relative_to(ROOT)) for p in (ICONS / "soulcold.png", ICONS / "soulcold.ico", ICONS / "soulcold.icns")))


def write(colours=None, mark_image: Image.Image | None = None) -> None:
    source = Image.open(SRC).convert("RGB")
    colours = colours or ground_colours(source)
    mark_image = mark_image or mark()
    drawables = RES / "drawable-nodpi"
    drawables.mkdir(parents=True, exist_ok=True)
    # Themed icons: the silhouette alone; the launcher tints it.
    placed(mark_image, 432, ADAPTIVE_REACH).save(drawables / "ic_launcher_foreground.png", optimize=True)
    silhouette = Image.new("RGBA", (432, 432), (255, 255, 255, 0))
    silhouette.putalpha(placed(mark_image, 432, ADAPTIVE_REACH).getchannel("A"))
    silhouette.save(drawables / "ic_launcher_monochrome.png", optimize=True)
    # The launch screen draws this in a 288dp square and shows the middle 192dp circle.
    launch_picture(mark_image, 2).save(drawables / "splash_snowflake.png", optimize=True)
    (RES / "drawable/ic_launcher_background.xml").write_text(background_vector(*colours), encoding="utf-8")
    for stale in ("drawable/ic_launcher_foreground.xml", "drawable/ic_launcher_monochrome.xml",
                  "drawable/splash_snowflake.xml"):
        (RES / stale).unlink(missing_ok=True)
    square(512, mark_image, colours).convert("RGB").save(STORE, optimize=True)
    square(512, mark_image, colours).convert("RGB").save(FDROID, optimize=True)
    write_desktop(mark_image, colours)
    print("Wrote the adaptive icon layers and launch art,",
          STORE.relative_to(ROOT), FDROID.relative_to(ROOT))


def ios(colours=None, mark_image: Image.Image | None = None) -> None:
    """The iPhone icon: the picture's own navy as Icon Composer's fill, the mark as one
    layer of the glass it lights, a flat 1024 square for builds without it, and the launch
    art's two sizes."""
    source = Image.open(SRC).convert("RGB")
    colours = colours or ground_colours(source)
    mark_image = mark_image or mark()
    assets = IOS_ICON_FILE / "Assets"
    assets.mkdir(parents=True, exist_ok=True)
    for stale in ("headphones.svg", "snowflake.svg", "octopus.svg"):
        (assets / stale).unlink(missing_ok=True)
    placed(mark_image, IOS_SIZE, SQUARE_REACH).save(assets / "snowflake.png", optimize=True)
    icon = {
        "fill": {
            "linear-gradient": [srgb(colours[0]), srgb(colours[1])],
            "orientation": {"start": {"x": 0, "y": 0}, "stop": {"x": 1, "y": 1}},
        },
        "groups": [
            {
                "layers": [{"image-name": "snowflake.png", "name": "snowflake"}],
                "shadow": {"kind": "neutral", "opacity": 0.5},
                "specular": True,
                "translucency": {"enabled": True, "value": 0.3},
            }
        ],
        "supported-platforms": {"squares": "shared"},
    }
    (IOS_ICON_FILE / "icon.json").write_text(json.dumps(icon, indent=2) + "\n", encoding="utf-8")
    IOS_FLAT.parent.mkdir(parents=True, exist_ok=True)
    square(IOS_SIZE, mark_image, colours).convert("RGB").save(IOS_FLAT, optimize=True)
    IOS_LAUNCH.mkdir(parents=True, exist_ok=True)
    for name, side in (("LaunchSnowflake@2x.png", 576), ("LaunchSnowflake@3x.png", 864)):
        placed(mark_image, side, LAUNCH_REACH).save(IOS_LAUNCH / name, optimize=True)
    # The mark in the app itself (SnowflakeMark, the sign-in horizon): the same picture, the
    # mark's box filling the asset so a caller sizes it by the box it lays out.
    IOS_MARK.mkdir(parents=True, exist_ok=True)
    images = []
    for name, side in (("SoulColdMark.png", 288), ("SoulColdMark@2x.png", 576), ("SoulColdMark@3x.png", 864)):
        mark_image.resize((side, side), Image.LANCZOS).save(IOS_MARK / name, optimize=True)
        images.append({"filename": name, "idiom": "universal", "scale": f"{side // 288}x"})
    (IOS_MARK / "Contents.json").write_text(
        json.dumps({"images": images, "info": {"author": "xcode", "version": 1}}, indent=2) + "\n",
        encoding="utf-8",
    )
    print("Wrote", IOS_ICON_FILE.relative_to(ROOT), IOS_FLAT.relative_to(ROOT), "and the launch and mark art")


def logo(out: Path) -> None:
    mark_image = mark()
    out.parent.mkdir(parents=True, exist_ok=True)
    placed(mark_image, IOS_SIZE, SQUARE_REACH).save(out, optimize=True)
    print("Wrote the logo to", out)


def preview(out: Path) -> None:
    source = Image.open(SRC).convert("RGB")
    colours = ground_colours(source)
    mark_image = mark()
    out.mkdir(parents=True, exist_ok=True)
    square(1024, mark_image, colours).save(out / "square.png")
    placed(mark_image, 432, ADAPTIVE_REACH).save(out / "adaptive.png")
    print("Previews in", out)


def main() -> None:
    args = sys.argv[1:]
    if args[:1] == ["ios"]:
        ios()
        return
    if args[:1] == ["logo"]:
        logo(Path(args[1]))
        return
    write()
    if args[:1] == ["all"]:
        ios()
    if args[:1] == ["preview"]:
        preview(Path(args[1]))


if __name__ == "__main__":
    main()
