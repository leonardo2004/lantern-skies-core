#!/usr/bin/env python3
"""Draws the Skybound Core and its incomplete form (16x16).  Needs Pillow:  <venv>/bin/python core/parts.py"""
import math, os
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "src/main/resources/assets/caminhos/textures/item")
def c(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)
TITANIO = [c(x) for x in ("2b3240", "566175", "8b98ad", "c3cedd", "f2f7ff")]
LATAO = [c(x) for x in ("76462d", "b57849", "fbcc68", "fff9c7")]
LUZ = [c(x) for x in ("1a7f8c", "35d0c4", "a4fff0", "ffffff")]


def desenhar(completo):
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r, lado = math.hypot(dx, dy), -(dx + dy) / 11  # light from the top left
            if abs(dx) <= 1.5 and 5.8 < abs(dy) <= 7.5 or abs(dy) <= 1.5 and 5.8 < abs(dx) <= 7.5:  # four brass teeth
                im.putpixel((x, y), LATAO[0] if max(abs(dx), abs(dy)) > 7 and lado < 0 else LATAO[2 if lado > 0 else 1])
            elif r <= 6.6:
                if r > 5.6: cor = TITANIO[1 if lado > .25 else 0]
                elif r > 4.2: cor = TITANIO[max(1, min(4, round(2.6 + lado * 2.6)))]
                elif r > 3.1: cor = LATAO[0 if lado > 0 else 1]
                elif completo: cor = LUZ[3 if r < 1 else 2 if r < 2 else 1 if lado > -.1 else 0]
                else: cor = TITANIO[0]
                im.putpixel((x, y), cor)
    if completo:  # a four-pointed star
        for x, y in ((7, 4), (8, 4), (7, 11), (8, 11), (4, 7), (4, 8), (11, 7), (11, 8)): im.putpixel((x, y), LUZ[2])
    return im


desenhar(True).save(os.path.join(OUT, "skybound_core.png"))
desenhar(False).save(os.path.join(OUT, "incomplete_skybound_core.png"))
