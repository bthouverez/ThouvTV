"""Génère l'icône et la bannière TV de l'appli à partir de design/logo_source.webp."""
import sys
from PIL import Image, ImageDraw, ImageFont

root = sys.argv[1]
src = Image.open(f"{root}/design/logo_source.webp").convert("RGBA")

# Recadre sur le dessin (on enlève le blanc autour)
# Le fond de l'image est transparent : on recadre sur les pixels visibles, ni transparents ni presque blancs
alpha = src.getchannel("A").point(lambda a: 255 if a > 40 else 0)
light = src.convert("L").point(lambda v: 255 if v < 240 else 0)
ink = Image.composite(light, Image.new("L", src.size, 0), alpha)
logo = src.crop(ink.getbbox())

def fit(img, box_w, box_h):
    r = min(box_w / img.width, box_h / img.height)
    return img.resize((round(img.width * r), round(img.height * r)), Image.LANCZOS)

# Icône carrée 512x512, fond blanc
icon = Image.new("RGBA", (512, 512), "white")
l = fit(logo, 450, 450)
icon.alpha_composite(l, ((512 - l.width) // 2, (512 - l.height) // 2))
icon.convert("RGB").save(f"{root}/app/src/main/res/drawable-xhdpi/icon.png")

# Bannière TV 640x360 (320x180 dp en xhdpi) : logo à gauche, nom à droite
W, H = 640, 360
banner = Image.new("RGBA", (W, H), "white")
l = fit(logo, 290, 300)
banner.alpha_composite(l, (24, (H - l.height) // 2))
d = ImageDraw.Draw(banner)
name = "ThouvTV"
size = 76
while True:  # le plus gros texte qui tient à droite du logo
    font = ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", size)
    if d.textlength(name, font=font) <= W - 340 - 20:
        break
    size -= 2
d.text((330, H // 2), name, font=font, fill="#7B2A8C", anchor="lm")
banner.convert("RGB").save(f"{root}/app/src/main/res/drawable-xhdpi/banner.png")
print("ok", logo.size)
