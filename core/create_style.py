#!/usr/bin/env python3
"""Builds the Core's always-on client pack "Lantern Skies: Create Style" (resourcepacks/create_style in the jar):

- AE2 textures from Create Energistics 1.1.2 by Halex (MIT, art/source/create-energistics-1.1.2-mc1.20.4.zip), only
  the ae2 namespace (its other addons aren't in the pack), with the model references fixed for AE2 19;
- the pack's own Create-style textures for Tinkers (Modern Foundry) and Oritech, from art/create_style/.

Run by build.py before compiling. Paths missing from the installed AE2 are kept: the pack's own models use them."""
import io
import json
import shutil
import sys
import zipfile
from pathlib import Path

AQUI = Path(__file__).resolve().parent
RAIZ = AQUI.parent
DESTINO = AQUI / "src/main/resources/resourcepacks/create_style"
CE = RAIZ / "art/source/create-energistics-1.1.2-mc1.20.4.zip"
PROPRIAS = RAIZ / "art/create_style/out"

CREDITO = """Lantern Skies: Create Style

AE2 textures: Create Energistics 1.1.2 by Halex (https://modrinth.com/resourcepack/create-energistics), MIT licence.
Tinkers (Modern Foundry) and Oritech textures: Create: Lantern Skies, after the style of Create.

MIT licence (Create Energistics):
Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated
documentation files (the "Software"), to deal in the Software without restriction, including without limitation the
rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit
persons to whom the Software is furnished to do so, subject to the following conditions: The above copyright notice and
this permission notice shall be included in all copies or substantial portions of the Software.
THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND.
"""


def modelo(dados):
    """namespace-less particle textures ("charged_staff_modified") point at minecraft:, so give them ae2:item/"""
    for k, v in list(dados.get("textures", {}).items()):
        if isinstance(v, str) and ":" not in v and not v.startswith("#"):
            dados["textures"][k] = "ae2:item/" + v
        elif v == "ae2:block/drive/drive_side":  # not in the pack nor in AE2 19: only the particle used it
            dados["textures"][k] = "ae2:block/drive/drive_left_side"
    return dados


AE2 = RAIZ / "thirdparty/appliedenergistics2-19.2.20.jar"
LISTA = RAIZ / "art/create_style/ae2_incompatible.json"  # written by `create_style.py --verificar` (needs Pillow)


def texturas_de_modelos_3d(ae):
    """Textures used by AE2 models that have their own elements (not a flat generated icon)."""
    usadas = set()
    for nome in ae.namelist():
        if nome.startswith("assets/ae2/models/") and nome.endswith(".json"):
            try:
                dados = json.loads(ae.read(nome))
            except ValueError:
                continue
            if "elements" in dados and nome.startswith("assets/ae2/models/item/"):
                for v in dados.get("textures", {}).values():
                    if isinstance(v, str) and v.startswith("ae2:"):
                        usadas.add(f"assets/ae2/textures/{v[4:]}.png")
    return usadas


def incompativeis(ce):
    """CE textures made for an older AE2 whose layout AE2 19 changed (size, transparency mask or animation): they
    would draw broken (cables, charger, inscriber, crafting CPU lights...). Those keep AE2's own texture. Items are
    kept: an item's silhouette may differ freely."""
    from PIL import Image
    fora = set()
    with zipfile.ZipFile(AE2) as ae:
        nomes = set(ae.namelist())
        modelado = texturas_de_modelos_3d(ae)
        for nome in ce.namelist():
            if not nome.startswith("assets/ae2/textures/") or not nome.endswith(".png") or nome not in nomes:
                continue
            # a flat item icon may change silhouette freely; an item drawn by a 3D model (meteorite compass...) samples
            # fixed UV areas of its texture, so it is judged like a block
            item = nome.startswith("assets/ae2/textures/item/") and nome not in modelado
            a = Image.open(io.BytesIO(ae.read(nome))).convert("RGBA")
            c = Image.open(io.BytesIO(ce.read(nome))).convert("RGBA")
            if a.size != c.size:
                fora.add(nome)
                continue
            if item:
                continue
            diferentes = sum((p[3] > 0) != (q[3] > 0) for p, q in zip(a.getdata(), c.getdata()))
            animacao = (nome + ".mcmeta" in nomes) != (nome + ".mcmeta" in ce.namelist())
            if diferentes > a.size[0] * a.size[1] * 0.08 or animacao:
                fora.add(nome)
        fora |= {n for n in ce.namelist() if n.startswith("assets/ae2/textures/guis/")}
    return fora


def usa(modelo, fora):
    for v in modelo.get("textures", {}).values():
        if isinstance(v, str) and ":" in v:
            ns, p = v.split(":", 1)
            if f"assets/{ns}/textures/{p}.png" in fora:
                return True
    return False


def main():
    shutil.rmtree(DESTINO, ignore_errors=True)
    DESTINO.mkdir(parents=True)
    n = 0
    with zipfile.ZipFile(CE) as z:
        if "--verificar" in sys.argv or not LISTA.exists():
            LISTA.write_text(json.dumps(sorted(incompativeis(z)), indent=1))
        fora = set(json.loads(LISTA.read_text()))
        for nome in z.namelist():
            if not nome.startswith("assets/ae2/") or nome.endswith("/"):
                continue
            if nome in fora or (nome.endswith(".mcmeta") and nome[:-7] in fora):
                continue
            if nome.endswith(".json") and "/models/" in nome and usa(modelo(json.loads(z.read(nome))), fora):
                print("  model left to AE2:", nome)
                continue
            alvo = DESTINO / nome
            alvo.parent.mkdir(parents=True, exist_ok=True)
            if nome.endswith(".json") and "/models/" in nome:
                alvo.write_text(json.dumps(modelo(json.loads(z.read(nome))), indent=1))
            else:
                alvo.write_bytes(z.read(nome))
            n += 1
    m = 0
    if PROPRIAS.is_dir():
        for arq in PROPRIAS.rglob("*"):
            if arq.is_file():
                alvo = DESTINO / arq.relative_to(PROPRIAS)
                alvo.parent.mkdir(parents=True, exist_ok=True)
                shutil.copy(arq, alvo)
                m += 1
    (DESTINO / "pack.mcmeta").write_text(json.dumps({"pack": {"pack_format": 34, "description": "Lantern Skies: Create Style (AE2, Tinkers, Oritech)"}}, indent=1))
    (DESTINO / "CREDITS.txt").write_text(CREDITO)
    print(f"create_style: {n} files from Create Energistics ({len(fora)} left to AE2 19), {m} of our own")


if __name__ == "__main__":
    main()
