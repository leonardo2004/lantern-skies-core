#!/usr/bin/env python3
"""Tool overlays for the Lantern Skies modifiers, and the overlays Modern Foundry's tool models ask for but never shipped
(Luck and Experienced on the sword, kama, mattock... render as the purple-and-black missing texture).

Needs Pillow:  <venv>/bin/python core/textures.py

Each overlay reuses the shape of an overlay Modern Foundry already draws on that same tool (MIT, from its jar) and
recolors it: our modifiers with their own color ramp, the missing Modern Foundry ones with the colors that modifier has
on the tools where it exists. Writes into src/main/resources/assets/modernfoundry (never wiped by data.py):
  textures/item/tool/<tool>/modifiers/caminhos_<id>.png   and the missing modernfoundry_<id>.png
  tinkering/modifier_models/<tool>.json                    Modern Foundry's file plus our entries, minus layers
                                                           whose texture does not exist anywhere
"""
import glob, io, json, os, zipfile
from PIL import Image

AQUI = os.path.dirname(os.path.abspath(__file__))
R = os.path.join(AQUI, "src/main/resources/assets/modernfoundry")
JAR = zipfile.ZipFile(glob.glob(os.path.join(AQUI, "../dist/mods/TinkersConstruct-*.jar"))[0])
NOMES = set(JAR.namelist())
TEX = "assets/modernfoundry/textures/"

# our modifiers drawn on held tools: color, donor shapes in order of preference
NOSSOS = {
    "mending": ("#7FD0FF", ["reinforced", "overforced", "diamond"]),
    "life_mending": ("#FF6F8F", ["overforced", "reinforced", "emerald"]),
    "boon_of_the_earth": ("#7FBF5F", ["haste", "luck", "emerald"]),
    "miners_fervor": ("#E0B040", ["lightspeed", "haste", "hydraulic"]),
    "chainsaw": ("#B05A2A", ["blasting", "sharpness", "haste"]),
    "natures_blessing": ("#5FD35F", ["hydraulic", "emerald", "haste"]),
    "tempting": ("#F0D070", ["magnetic", "luck", "emerald"]),
    "knowledge_of_the_ages": ("#7FFF5F", ["experienced", "necrotic", "luck"]),
    "scavenger": ("#D0A040", ["luck", "necrotic", "magnetic"]),
    "capturing": ("#F0F0A0", ["necrotic", "severing", "magnetic"]),
    "arcane_affinity": ("#B38CFF", ["soulbound", "netherite", "diamond"]),
}
for orbe, cor in (("fire", "#FF6A2A"), ("ice", "#9FE3FF"), ("lightning", "#7FB8FF"), ("holy", "#FFE58A"), ("ender", "#B05CFF"),
                  ("blood", "#C0202A"), ("evocation", "#8FD8B0"), ("nature", "#6FCF4A"), ("mana", "#4FA0FF"),
                  ("cooldown", "#C9C9C9"), ("protection", "#E0E0FF")):
    NOSSOS[f"orb_{orbe}"] = (cor, ["diamond", "emerald", "netherite"])
# shapes for the Modern Foundry overlays that are missing on some tools
DOADOR_FALTANTE = {"luck": ["necrotic", "magnetic", "emerald", "haste"], "experienced": ["necrotic", "luck", "haste", "reinforced"]}
DOADOR_PADRAO = ["haste", "reinforced", "diamond", "emerald", "sharpness", "magnetic"]


def png(caminho):
    return Image.open(io.BytesIO(JAR.read(caminho))).convert("RGBA")


def luz(p):
    return 0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2]


def rampa_de_cor(hexa):
    r, g, b = (int(hexa[i:i + 2], 16) for i in (1, 3, 5))
    def mix(f, alvo):
        return tuple(round(c + (a - c) * f) for c, a in zip((r, g, b), alvo))
    return [mix(0.55, (0, 0, 0)), mix(0.3, (0, 0, 0)), (r, g, b), mix(0.35, (255, 255, 255)), mix(0.65, (255, 255, 255))]


def rampa_de_imagem(img):
    cores = sorted({p[:3] for p in img.get_flattened_data() if p[3] > 0}, key=luz)
    if not cores:
        return None
    return [cores[round(i * (len(cores) - 1) / 4)] for i in range(5)]


def recolorir(forma, rampa):
    lums = sorted({luz(p) for p in forma.get_flattened_data() if p[3] > 0})
    saida = Image.new("RGBA", forma.size)
    for i, p in enumerate(forma.get_flattened_data()):
        if p[3] == 0:
            continue
        pos = lums.index(luz(p)) / max(1, len(lums) - 1)
        saida.putpixel((i % forma.width, i // forma.width), rampa[round(pos * 4)] + (p[3],))
    return saida


def existe(ref):
    ns, caminho = ref.split(":")
    return f"assets/{ns}/textures/{caminho}.png" in NOMES or os.path.exists(os.path.join(R, "textures", caminho + ".png"))


def refs(valor, chave="texture"):
    """(key, texture reference) pairs of a model entry: texture / texture_large / mask / mask_large"""
    if isinstance(valor, str):
        yield chave, valor
    elif isinstance(valor, dict):
        for k, v in valor.items():
            if k in ("texture", "texture_large", "mask", "mask_large"):
                yield k, v
            else:
                yield from refs(v, chave)
    elif isinstance(valor, list):
        for v in valor:
            yield from refs(v, chave)


def grava_png(img, rel):
    p = os.path.join(R, "textures", rel + ".png")
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)


def pasta_de(ref):
    return ref.split(":")[1].rsplit("/modifiers/", 1)[0]


# colors of each Modern Foundry overlay, from any tool that has it
RAMPA_MF = {}
for n in sorted(NOMES):
    if n.startswith(TEX + "item/tool/") and "/modifiers/modernfoundry_" in n and n.endswith(".png"):
        mod = n.rsplit("/modernfoundry_", 1)[1][:-4]
        RAMPA_MF.setdefault(mod, rampa_de_imagem(png(n)))

feitos, faltantes, removidos = 0, 0, 0
for caminho in sorted(n for n in NOMES if n.startswith("assets/modernfoundry/tinkering/modifier_models/") and n.endswith(".json")):
    dados = json.loads(JAR.read(caminho))
    modelos = dados.get("modifiers", {})
    pastas = {pasta_de(r) for _, r in refs(modelos) if "/modifiers/modernfoundry_" in r}
    pequena = {p for p in pastas if not p.endswith("/large")}
    if len(pequena) != 1:
        continue  # armor, ammo and the like: no per-modifier overlays to extend
    pequena = pequena.pop()                       # item/tool/<tool>
    grande = pequena + "/large" if pequena + "/large" in pastas else None

    def doador(pasta, preferidos):
        d_tex = TEX + pasta + "/modifiers/modernfoundry_"
        for d in preferidos + DOADOR_PADRAO:
            if d_tex + d + ".png" in NOMES:
                return png(d_tex + d + ".png")
        return None

    novo = {}
    for mid, valor in modelos.items():
        faltam = [(k, r) for k, r in refs(valor) if not existe(r)]
        nome = mid.split(":")[1]
        consertavel = all(k.startswith("texture") and nome in RAMPA_MF for k, _ in faltam)
        for _, r in (faltam if consertavel else []):
            forma = doador(pasta_de(r), DOADOR_FALTANTE.get(nome, []))
            if forma is None:
                consertavel = False
                break
            grava_png(recolorir(forma, RAMPA_MF[nome]), r.split(":")[1])
            faltantes += 1
        if consertavel or not faltam:
            novo[mid] = valor
        else:
            removidos += 1  # a fluid mask (tanks, buckets) is missing: drop the layer rather than draw purple
    for mid, (cor, preferidos) in NOSSOS.items():
        entrada = {}
        for chave, pasta in (("texture", pequena), ("texture_large", grande)):
            forma = pasta and doador(pasta, preferidos)
            if forma is not None:
                rel = pasta + f"/modifiers/caminhos_{mid}"
                grava_png(recolorir(forma, rampa_de_cor(cor)), rel)
                entrada[chave] = f"modernfoundry:{rel}"
                feitos += 1
        if entrada:
            novo[f"caminhos:{mid}"] = entrada["texture"] if list(entrada) == ["texture"] else entrada
    destino = os.path.join(R, caminho[len("assets/modernfoundry/"):])
    os.makedirs(os.path.dirname(destino), exist_ok=True)
    json.dump({**dados, "modifiers": novo}, open(destino, "w"), indent=1)
print(f"{feitos} overlays of our modifiers, {faltantes} missing Modern Foundry overlays drawn, {removidos} broken layers dropped")

# Diamond and emerald nuggets (caminhos:diamond_nugget, caminhos:emerald_nugget; what mobs drop instead of whole gems):
# Modern Foundry's cobalt shard recolored with each gem's colors. Written into assets/caminhos/textures/item.
for gema, cor in (("diamond", "#4AEDD9"), ("emerald", "#17DD62")):
    destino = os.path.join(AQUI, f"src/main/resources/assets/caminhos/textures/item/{gema}_nugget.png")
    recolorir(png(TEX + "item/materials/cobalt_shard.png"), rampa_de_cor(cor)).save(destino)
print("diamond and emerald nugget textures written")

# Oritech resource nodes for other metals (caminhos:resource_node_<metal>): Oritech's iron node (CC0, from its jar in the
# workspace's base/mods) with the ore specks, its saturated pixels, recolored with each metal's colors.
import colorsys
ORITECH = zipfile.ZipFile(glob.glob(os.path.join(AQUI, "../../base/mods/oritech-neoforge-*.jar"))[0])
no_ferro = Image.open(io.BytesIO(ORITECH.read("assets/oritech/textures/block/resource_node_iron.png"))).convert("RGBA")
def saturado(p):
    return colorsys.rgb_to_hsv(*(c / 255 for c in p[:3]))[1] > 0.12
mascara = Image.new("RGBA", no_ferro.size)
for i, p in enumerate(no_ferro.get_flattened_data()):
    if saturado(p):
        mascara.putpixel((i % no_ferro.width, i // no_ferro.width), p)
for metal, cor in (("zinc", "#A9C9B4"), ("lead", "#6A7499"), ("titanium", "#C8C0DA"), ("lithium", "#E8D3D8"),
                   ("thorium", "#5E7A4E"), ("mithril", "#8FD3EE"), ("cobalt", "#2F6FE0"),
                   ("cinnabar", "#C8323C"), ("quartz", "#EDE6DA"), ("ancient_debris", "#7A4E3A")):
    pintado = recolorir(mascara, rampa_de_cor(cor))
    no = no_ferro.copy()
    no.alpha_composite(pintado)
    destino = os.path.join(AQUI, f"src/main/resources/assets/caminhos/textures/block/resource_node_{metal}.png")
    os.makedirs(os.path.dirname(destino), exist_ok=True)
    no.save(destino)
print("resource node textures written")

# Cobalt ore in blackstone: only Modern Foundry's cobalt specks (its blue pixels); the model draws them over Minecraft's blackstone
cobalto = png(TEX + "block/cobalt_ore.png")
pintas = Image.new("RGBA", cobalto.size)
for i, p in enumerate(cobalto.get_flattened_data()):
    if p[2] > p[0] + 10:
        pintas.putpixel((i % cobalto.width, i // cobalto.width), p)
pintas.save(os.path.join(AQUI, "src/main/resources/assets/caminhos/textures/block/blackstone_cobalt_ore_overlay.png"))
print("blackstone cobalt ore overlay written")
