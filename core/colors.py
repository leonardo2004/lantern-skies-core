#!/usr/bin/env python3
"""Reads each metal's real ingot texture and writes core/colors.json: the metal's colour (mean of the opaque pixels) and a
7-step palette for Modern Foundry's grey_to_color recolour (percentiles of the pixel brightness, darkest to lightest).
Only numbers come out of the textures, no image data. Run with a Python that has Pillow, then rebuild the core."""
import io, json, sys, zipfile
from pathlib import Path
from PIL import Image

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent / "tools"))
import pack

TEXTURA = {  # material -> texture path inside the jar that has the item
    "titanium": "assets/rocketnautics/textures/item/titanium_ingot.png",
    "lithium": "assets/tfmg/textures/item/lithium_ingot.png",
    "titanium_alloy": "assets/rocketnautics/textures/item/titanium_alloy.png",
    "cast_iron": "assets/tfmg/textures/item/cast_iron_ingot.png",
    "nickel": "assets/tfmg/textures/item/nickel_ingot.png",
    "thaumium": "assets/thaumaturge/textures/item/ingot_thaumium.png",
    "biosteel": "assets/oritech/textures/item/biosteel_ingot.png",
    "energite": "assets/oritech/textures/item/energite_ingot.png",
    "prometheum": "assets/oritech/textures/item/prometheum_ingot.png",
    "mithril": "assets/irons_spellbooks/textures/item/mithril_ingot.png",
    "duratium": "assets/oritech/textures/item/duratium_ingot.png",
    "nethersteel": "assets/createbigcannons/textures/item/nethersteel_ingot.png",
    "pyrium": "assets/irons_spellbooks/textures/item/pyrium_ingot.png",
    "void_metal": "assets/thaumaturge/textures/item/ingot_void.png",
    "adamant": "assets/oritech/textures/item/adamant_ingot.png",
}
CHAVES = ["000", "063", "102", "140", "178", "216", "255"]


def carrega(caminho):
    for jar in pack.mod_jars():
        with zipfile.ZipFile(jar) as z:
            if caminho in z.namelist():
                return Image.open(io.BytesIO(z.read(caminho))).convert("RGBA")
    sys.exit(f"texture not found: {caminho}")


def fluido():
    """Grey molten-metal textures (from Modern Foundry's molten iron, MIT) that the game tints with each metal's colour."""
    jar = next(j for j in (HERE.parent / "dist/mods").glob("TinkersConstruct-*.jar"))
    destino = HERE / "src/main/resources/assets/caminhos/textures/fluid"
    destino.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(jar) as z:
        for nome in ("still", "flowing"):
            base = f"assets/modernfoundry/textures/fluid/molten/ore/iron/{nome}.png"
            img = Image.open(io.BytesIO(z.read(base))).convert("RGBA")
            lum = [0.299 * r + 0.587 * g + 0.114 * b for r, g, b, a in img.getdata()]
            alto = sorted(lum)[int(len(lum) * 0.97)] or 1
            img.putdata([(v, v, v, a) for v, (r, g, b, a) in zip((min(255, round(l / alto * 235)) for l in lum), img.getdata())])
            img.save(destino / f"molten_{nome}.png")
            (destino / f"molten_{nome}.png.mcmeta").write_bytes(z.read(base + ".mcmeta"))


def main():
    fluido()
    saida = {}
    for nome, caminho in TEXTURA.items():
        img = carrega(caminho)
        px = [p[:3] for p in img.getdata() if p[3] > 200]
        px.sort(key=lambda c: 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2])
        media = tuple(round(sum(c[i] for c in px) / len(px)) for i in range(3))
        # ingot outlines are dark and shine is white: take the 10th to 98th percentile for the ramp
        passos = [px[min(len(px) - 1, int(len(px) * f))] for f in (0.02, 0.12, 0.30, 0.50, 0.70, 0.88, 0.98)]
        paleta = {k: "FF%02X%02X%02X" % c for k, c in zip(CHAVES, passos)}
        paleta["000"] = "FF000000"
        saida[nome] = {"color": "FF%02X%02X%02X" % media, "palette": paleta}
        print(f"{nome:15s} {saida[nome]['color']}  {len(px)} px")
    (HERE / "colors.json").write_text(json.dumps(saida, indent=1) + "\n")


if __name__ == "__main__":
    main()
