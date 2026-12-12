"""Makes the Google Play icon and feature graphics in docs/play/graphics/.

- icon-512.png: the launcher icon (the adaptive foreground, a 432 px raster) at 512×512.
- feature-graphic-{en,fa,ar}.png: 1024×500, the icon and the app's name and line in each language,
  in the app's palette (Color.kt) and font (Vazirmatn).

Needs Pillow with text shaping (raqm), which the PyPI wheels include. Run it from a virtual
environment outside the repository:

    python3 -m venv /tmp/play-venv && /tmp/play-venv/bin/pip install pillow
    /tmp/play-venv/bin/python -I tools/play/make_graphics.py
"""
import pathlib

from PIL import Image, ImageDraw, ImageFont, features

ROOT = pathlib.Path(__file__).resolve().parents[2]
RES = ROOT / "app" / "src" / "main" / "res"
OUT = ROOT / "docs" / "play" / "graphics"
FONT = RES / "font" / "vazirmatn_variable.ttf"

# Color.kt, light palette.
PRIMARY = (0x0F, 0x5C, 0x55)
ON_PRIMARY_CONTAINER = (0x05, 0x33, 0x2F)
GOLD_CONTAINER = (0xF4, 0xE7, 0xC8)
WHITE = (0xFF, 0xFF, 0xFF)

TEXTS = {
    "en": ("Qintar", "Count the ayahs you read each day", "ltr"),
    "fa": ("قنطار", "آیه‌هایی را که هر روز می‌خوانید بشمارید", "rtl"),
    "ar": ("قنطار", "احسب الآيات التي تقرؤها كل يوم", "rtl"),
}


def font(size: int, weight: str) -> ImageFont.FreeTypeFont:
    f = ImageFont.truetype(str(FONT), size, layout_engine=ImageFont.Layout.RAQM)
    f.set_variation_by_name(weight)
    return f


def icon() -> Image.Image:
    foreground = Image.open(RES / "mipmap-xxxhdpi" / "ic_launcher_foreground.webp").convert("RGB")
    return foreground.resize((512, 512), Image.LANCZOS)


def feature_graphic(lang: str, art: Image.Image) -> Image.Image:
    name, line, direction = TEXTS[lang]
    width, height = 1024, 500
    image = Image.new("RGB", (width, height), PRIMARY)
    # A quiet vertical gradient towards the darker teal of the icon.
    draw = ImageDraw.Draw(image)
    for y in range(height):
        t = y / (height - 1)
        colour = tuple(round(a + (b - a) * t) for a, b in zip(PRIMARY, ON_PRIMARY_CONTAINER))
        draw.line([(0, y), (width, y)], fill=colour)

    size = 260
    margin = 64
    rtl = direction == "rtl"
    icon_x = width - margin - size if rtl else margin
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, size - 1, size - 1], radius=56, fill=255)
    image.paste(art.resize((size, size), Image.LANCZOS), (icon_x, (height - size) // 2), mask)

    title = font(112 if lang == "en" else 120, "Bold")
    subtitle = font(34, "Medium")
    text_left = margin if rtl else margin + size + 48
    text_right = width - margin - size - 48 if rtl else width - margin
    anchor_x = text_right if rtl else text_left
    anchor = "rs" if rtl else "ls"
    draw.text((anchor_x, 250), name, font=title, fill=WHITE, anchor=anchor, direction=direction)
    draw.text((anchor_x, 320), line, font=subtitle, fill=GOLD_CONTAINER, anchor=anchor, direction=direction)
    assert draw.textlength(line, font=subtitle, direction=direction) <= text_right - text_left, lang
    return image


def main() -> None:
    if not features.check("raqm"):
        raise SystemExit("Pillow lacks raqm: Persian and Arabic would not be shaped")
    OUT.mkdir(parents=True, exist_ok=True)
    art = icon()
    art.save(OUT / "icon-512.png")
    for lang in TEXTS:
        feature_graphic(lang, art).save(OUT / f"feature-graphic-{lang}.png")
    print("written to", OUT.relative_to(ROOT))


if __name__ == "__main__":
    main()
