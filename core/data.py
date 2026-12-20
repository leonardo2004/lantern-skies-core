#!/usr/bin/env python3
"""Generates the recipes, tags, advancements and charge messages of the mod. Run by build.py."""
import json, os, shutil
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "src/main/resources")
shutil.rmtree(os.path.join(R, "data"), ignore_errors=True)  # assets/ also holds hand-made art: never wipe it
def grava(rel, dado):
    p = os.path.join(R, rel); os.makedirs(os.path.dirname(p), exist_ok=True)
    json.dump(dado, open(p, "w"), indent=1, ensure_ascii=False)
grava("pack.mcmeta", {"pack": {"pack_format": 34, "description": "Lantern Skies Core"}})
def cond(*mods): return [{"type": "neoforge:mod_loaded", "modid": m} for m in mods]
def sem(*mods): return [{"type": "neoforge:not", "value": c} for c in cond(*mods)]
def receita(nome, tipo, mods, ausentes=(), **campos):  # ausentes: mods whose presence turns the recipe off
    grava(f"data/caminhos/recipe/{nome}.json", {"neoforge:conditions": cond(*mods) + sem(*ausentes), "type": tipo, **campos})

# Liquid light: lunar block + colour item + glowstone dust + water in a heated Create mixer
LUZ = {  # colour: (common Cosmonautics lunar block, colour item)
    "green": ("rocketnautics:lunar_shattered_regolith", "minecraft:emerald"),
    "white": ("rocketnautics:lunar_fragmented_rock", "minecraft:quartz_block"),
    "red": ("rocketnautics:lunar_aged_basalt", "minecraft:redstone_block"),
    "orange": ("rocketnautics:lunar_aged_basalt", "minecraft:copper_block"),
    "yellow": ("rocketnautics:lunar_loose_regolith", "minecraft:gold_ingot"),
    "black": ("rocketnautics:lunar_fragmented_rock", "minecraft:echo_shard"),
    "blue": ("rocketnautics:lunar_shattered_regolith", "minecraft:lapis_block"),
    "indigo": ("rocketnautics:lunar_loose_regolith", "minecraft:crying_obsidian"),
    "violet": ("rocketnautics:lunar_fragmented_rock", "minecraft:amethyst_block"),
}
for cor, (planeta, chave) in LUZ.items():
    receita(f"luz_liquida/{cor}", "create:mixing", ["create", "rocketnautics"], heat_requirement="heated",
            ingredients=[{"item": planeta}, {"item": chave}, {"item": "minecraft:glowstone_dust"},
                         {"type": "neoforge:single", "fluid": "minecraft:water", "amount": 500}],
            results=[{"id": f"createlanterns:{cor}_liquid_light", "amount": 500}])

# Advancements granted by the mod (checked by quests)
for nome in ["anel"] + ["cor_" + c for c in LUZ]:
    grava(f"data/caminhos/advancement/{nome}.json", {"criteria": {"a": {"trigger": "minecraft:impossible"}}})

CORES = {"red": "vermelha", "orange": "laranja", "yellow": "amarela", "green": "verde", "blue": "azul",
         "indigo": "índigo", "violet": "violeta", "white": "branca", "black": "negra"}
for idioma, texto, nomes in [("pt_br", "A luz %s está carregando o anel de luz %s", CORES),
                             ("en_us", "The %s light is charging the %s ring", {c: c for c in CORES})]:
    arquivo = os.path.join(R, f"assets/caminhos/lang/{idioma}.json")
    atual = json.load(open(arquivo)) if os.path.exists(arquivo) else {}
    atual.update({"caminhos.carregando": texto, **{f"caminhos.cor.{c}": n for c, n in nomes.items()}})
    grava(f"assets/caminhos/lang/{idioma}.json", atual)

# ---------------- Thaumaturge aspects for raw materials of other mods
# (crafted items get aspects on their own, derived from the recipe)
def a(**k): return [{"aspect": f"thaumaturge:{n}", "amount": v} for n, v in k.items()]
ASPECTOS = {
    "create:raw_zinc": a(metallum=10, terra=5, ordo=2),
    "oritech:raw_nickel": a(metallum=10, terra=5, potentia=2),
    "oritech:raw_platinum": a(metallum=10, desiderium=6, ordo=4),
    "oritech:raw_uranium": a(metallum=8, potentia=15, mortuus=4),
    "oritech:fluxite": a(vitreus=8, potentia=10, praecantatio=4),
    "modernfoundry:raw_cobalt": a(metallum=10, ignis=5, instrumentum=4),
    "ars_nouveau:source_gem": a(vitreus=5, praecantatio=10),
    "ars_nouveau:wilden_horn": a(bestia=5, praecantatio=5, aversio=3),
    "ars_nouveau:wilden_spike": a(bestia=5, praecantatio=5, praemunio=3),
    "ars_nouveau:wilden_wing": a(bestia=5, praecantatio=5, volatus=5),
    "ars_nouveau:sourceberry_bush": a(herba=5, praecantatio=3, victus=2),
    "irons_spellbooks:arcane_essence": a(praecantatio=8, auram=3),
    "irons_spellbooks:hogskin": a(bestia=5, praemunio=4, ignis=2),
    "irons_spellbooks:frozen_bone": a(mortuus=5, gelum=8),
    "irons_spellbooks:blood_vial": a(victus=8, mortuus=3, praecantatio=3),
    "irons_spellbooks:cinder_essence": a(ignis=10, praecantatio=5),
    "irons_spellbooks:raw_mithril": a(metallum=10, praecantatio=10, vitreus=3),
    "farmersdelight:tomato": a(herba=5, victus=3, aqua=2),
    "farmersdelight:onion": a(herba=5, victus=3, terra=2),
    "farmersdelight:cabbage": a(herba=5, victus=3, aqua=2),
    "farmersdelight:rice": a(herba=5, victus=3, aqua=3),
    "rocketnautics:raw_titanium": a(metallum=10, praemunio=5, volatus=2),
    "createlanterns:oa_flower": a(herba=5, lux=5, alienis=3),
    "createlanterns:star_shard": a(lux=10, alienis=5, potentia=8),
}
for bloco in ("lunar_shattered_regolith", "lunar_fragmented_rock", "lunar_loose_regolith", "lunar_aged_basalt"):
    ASPECTOS[f"rocketnautics:{bloco}"] = a(terra=5, alienis=2)
# Liquid light carries the emotion of its colour
EMOCAO = {"green": "potentia", "yellow": "tenebrae", "red": "ignis", "orange": "desiderium", "blue": "victus",
          "indigo": "ordo", "violet": "sensus", "white": "lux", "black": "mortuus"}
for cor, asp in EMOCAO.items():
    ASPECTOS[f"createlanterns:{cor}_liquid_light_bucket"] = a(**{"lux": 5} if asp == "lux" else {asp: 15, "lux": 5}) + a(spiritus=5, metallum=3)
grava("data/thaumaturge/data_maps/item/base_aspects.json",
      {"values": {i: {"neoforge:conditions": cond(i.split(":")[0]), "neoforge:value": v} for i, v in ASPECTOS.items()}})

# Gaps: world ores some machines did not accept
# (JAOPCA, when loaded, gives these ores its own crushed ore and Oritech chain, so ours turn off)
def triturar(nome, minerio, bruto, mod):
    receita(f"triturar/{nome}", "create:crushing", ["create", mod], ("jaopca",), ingredients=[{"tag": minerio}], processing_time=400,
            results=[{"id": bruto}, {"id": bruto, "chance": 0.75}, {"id": "create:experience_nugget", "chance": 0.75}])
def pulverizar(nome, minerio, bruto, mod):
    receita(f"pulverizar/{nome}", "oritech:pulverizer", ["oritech", mod], ("jaopca",), ingredients=[{"tag": minerio}],
            results=[{"id": bruto, "count": 2}], time=100)
triturar("mithril", "c:ores/mithril", "irons_spellbooks:raw_mithril", "irons_spellbooks")
triturar("cobalto", "c:ores/cobalt", "modernfoundry:raw_cobalt", "modernfoundry")
pulverizar("cobalto", "c:ores/cobalt", "modernfoundry:raw_cobalt", "modernfoundry")
pulverizar("titanio", "c:ores/titanium", "rocketnautics:raw_titanium", "rocketnautics")

# Thaumaturge ores in Oritech (Create: Thaumaturgy already covers Create)
for nome, entrada, saida, n_pulv, extras in [
        ("ambar", {"tag": "c:ores/amber"}, "thaumaturge:amber", 2, [{"id": "thaumaturge:amber", "count": 3}]),
        ("cinabrio", {"tag": "c:ores/cinnabar"}, "thaumaturge:raw_cinnabar", 2,
         [{"id": "thaumaturge:raw_cinnabar", "count": 2}, {"id": "thaumaturge:nugget_quicksilver", "count": 2}]),
        ("quartzo", {"item": "thaumaturge:ore_quartz"}, "minecraft:quartz", 2, [{"id": "minecraft:quartz", "count": 3}]),
        ("quartzo_ardosia", {"item": "thaumaturge:deepslate_ore_quartz"}, "minecraft:quartz", 2, [{"id": "minecraft:quartz", "count": 3}])]:
    for maquina, tempo, saidas in [("pulverizer", 100, [{"id": saida, "count": n_pulv}]), ("grinder", 40, extras)]:
        receita(f"oritech_{maquina}/{nome}", f"oritech:{maquina}", ["oritech", "thaumaturge"], ingredients=[entrada], results=saidas, time=tempo)

# Non-comic lantern corps are disabled in the Create: Lanterns config; hide them from EMI and JEI
FORA_DAS_HQS = ["xbox", "playstation", "steam", "whatsapp", "miku"]
def ocultar(tipo, ids):
    grava(f"data/c/tags/{tipo}/hidden_from_recipe_viewers.json", {"values": [{"id": f"createlanterns:{i}", "required": False} for i in ids]})
ocultar("item", [f"{c}_{s}" for c in FORA_DAS_HQS for s in ("power_ring", "power_battery", "dust", "liquid_light_bucket")] + ["miku_leek"])
ocultar("fluid", [f"{p}{c}_liquid_light" for c in FORA_DAS_HQS for p in ("", "flowing_")])

# Cosmonautics: any fuel worth burning goes in the rocket. Blazing blood (Modern Foundry) is rated better than
# lava by caminhos.mixin.CosmosFuelMixin; the fuels of TFMG and Diesel Generators are already covered by c:* tags.
grava("data/rocketnautics/tags/fluid/rocket_fuel.json", {"replace": False, "values": [
    {"id": "#modernfoundry:blazing_blood", "required": False}, {"id": "#c:fuel", "required": False},
    {"id": "#c:biodiesel", "required": False}, {"id": "#c:ethanol", "required": False},
    {"id": "#c:crude_oil", "required": False}]})

# Modern Foundry (Tinkers) materials for the metals of Cosmonautics. No molten form exists for them, so tools are
# made with the Part Builder from ingots, nuggets and blocks (the same material recipes the other metals have).
CORES_REAIS = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "colors.json")))
def material(nome, nome_en, tier, cor, paleta, dur, ataque, minerar, nivel, grip, manusear, arco, tenacidade, resist, tracos_padrao, traco_armadura,
             pecas=(2.0, 7.0, 5.0, 2.0), tracos_extra=(), armadura_extra=()):
    cor, paleta = CORES_REAIS[nome]["color"], CORES_REAIS[nome]["palette"]   # measured from the real ingot texture (colors.py)
    base = "data/modernfoundry/tinkering/materials/"
    grava(f"{base}definition/{nome}.json", {"craftable": False, "hidden": False, "sortOrder": 10, "tier": tier})
    placa = lambda f: round(dur * f)
    armadura = lambda pecas, f: {"armor": pecas, "durability": placa(f), "toughness": tenacidade, **({"knockback_resistance": resist} if resist else {})}
    grava(f"{base}stats/{nome}.json", {"stats": {
        "modernfoundry:binding": {}, "modernfoundry:maille": {},
        "modernfoundry:grip": {"accuracy": grip[0], "durability": grip[1], "melee_damage": ataque},
        "modernfoundry:handle": {"durability": manusear[0], "melee_damage": manusear[1], "melee_speed": manusear[2], "mining_speed": manusear[3]},
        "modernfoundry:head": {"durability": dur, "melee_attack": ataque, "mining_speed": minerar, "mining_tier": nivel},
        "modernfoundry:limb": {"accuracy": arco[0], "draw_speed": arco[1], "durability": dur, "velocity": arco[2]},
        "modernfoundry:plating_boots": armadura(pecas[3], 0.486), "modernfoundry:plating_chestplate": armadura(pecas[1], 0.599),
        "modernfoundry:plating_helmet": armadura(pecas[0], 0.412), "modernfoundry:plating_leggings": armadura(pecas[2], 0.561),
        "modernfoundry:plating_shield": {"durability": placa(0.674), "toughness": tenacidade, **({"knockback_resistance": resist} if resist else {})}}})
    grava(f"{base}traits/{nome}.json", {"default": [{"level": 1, "name": tracos_padrao}] + [{"level": n, "name": t} for t, n in tracos_extra],
                                        "perStat": {"modernfoundry:armor": [{"level": 1, "name": traco_armadura}] + [{"level": n, "name": t} for t, n in armadura_extra]}})
    grava(f"assets/modernfoundry/tinkering/materials/{nome}.json", {"color": cor, "fallbacks": ["metal"], "generator": {
        "supported_stats": ["modernfoundry:head", "modernfoundry:handle", "modernfoundry:binding", "modernfoundry:repair_kit",
                            "modernfoundry:limb", "modernfoundry:grip", "modernfoundry:armor_plating", "modernfoundry:plating_helmet",
                            "modernfoundry:plating_chestplate", "modernfoundry:plating_leggings", "modernfoundry:plating_boots",
                            "modernfoundry:plating_shield", "modernfoundry:maille", "modernfoundry:armor_maille",
                            "modernfoundry:arrow_head", "modernfoundry:shell"],
        "transformer": {"type": "modernfoundry:recolor_sprite", "color_mapping": {"type": "modernfoundry:grey_to_color", "palette": paleta}}}})
    for parte, tag, precisa, valor in (("ingot", f"c:ingots/{nome}", 1, 1), ("nugget", f"c:nuggets/{nome}", 9, 1), ("block", f"c:storage_blocks/{nome}", 1, 9)):
        receita_material = {"type": "modernfoundry:material", "id": f"modernfoundry:tools/materials/{nome}/{parte}", "neoforge:conditions": [{"type": "hilt:tag_filled", "tag": tag}],
                            "ingredient": {"tag": tag}, "material": f"modernfoundry:{nome}", "needed": precisa, "value": valor}
        if parte == "block":
            receita_material["leftover"] = {"count": 1, "tag": f"c:ingots/{nome}"}
        grava(f"data/modernfoundry/recipe/tools/materials/{nome}/{parte}.json", receita_material)
    LANG_MATERIAIS[f"material.modernfoundry.{nome}"] = nome_en

LANG_MATERIAIS = {}
def paleta_de(cor):
    r, g, b = (int(cor[i:i + 2], 16) for i in (2, 4, 6))
    def tom(f):
        if f <= 1: return "FF%02X%02X%02X" % (round(r * f), round(g * f), round(b * f))
        k = f - 1
        return "FF%02X%02X%02X" % (round(r + (255 - r) * k), round(g + (255 - g) * k), round(b + (255 - b) * k))
    return {"000": "FF000000", "063": tom(0.42), "102": tom(0.6), "140": tom(0.8), "178": tom(1.0), "216": tom(1.25), "255": tom(1.55)}
material("titanium", "Titanium", 3, "FF9AA6B4", {"000": "FF000000", "063": "FF4A525C", "102": "FF6C7682", "140": "FF8E9AA8", "178": "FFAEBAC8", "216": "FFCDD7E3", "255": "FFEEF3F8"},
         900, 2.75, 7.0, "minecraft:diamond", (0.05, 0.05), (0.1, 0.0, 0.1, 0.1), (0.05, 0.1, 0.1), 2.0, 0.0, "modernfoundry:lightweight", "modernfoundry:melee_protection")
material("titanium_alloy", "Titanium Alloy", 4, "FF8490B4", {"000": "FF000000", "063": "FF3A3F52", "102": "FF565D78", "140": "FF737C9C", "178": "FF929CBE", "216": "FFB4BEDC", "255": "FFDCE3F5"},
         1300, 3.25, 7.5, "minecraft:netherite", (0.0, 0.1), (0.1, 0.15, 0.05, 0.1), (0.05, 0.0, 0.2), 3.0, 0.05, "modernfoundry:ductile", "modernfoundry:recurrent_protection")

# Create Propulsion: Blazing Blood is a thruster fuel too, a little better than the refined fuels (same format as the mod's own files)
grava("data/createpropulsion/thruster_fuels/caminhos/blazing_blood.json", {"fluid": "modernfoundry:blazing_blood", "thrust_multiplier": 1.15,
      "consumption_multiplier": 0.8, "required_mod": "modernfoundry"})

# More metals for the Part Builder, balanced by what each one costs to make in this pack (head durability on the scale of
# iron 250, steel 775, manyullyn 1250). Metals with close numbers differ in their handle, bow, armor and traits.
# Oritech: adamant is nickel + diamond (even in a crafting table), so a little below manyullyn; duratium is platinum +
# netherite, on par with manyullyn but a mining metal where manyullyn is a weapon metal; prometheum takes a Heisenberg
# compensator (2 adamant + an AI chip) and 2 overcharged crystals from the particle accelerator in the atomic forge,
# the most expensive metal of the pack, so it is the best by a wide margin. Only traits that Modern Foundry already uses.
# handle = (durability, attack, attack speed, mining speed) multipliers; grip = (accuracy, durability); bow = (accuracy,
# draw speed, velocity); armor = helmet, chestplate, leggings, boots
k = lambda x: "modernfoundry:" + x
for nome, nome_en, tier, cor, dur, atq, vel, nivel, cabo, grip, arco, pecas, tenac, resist, traco, armadura, extra, extra_arm in [
    ("cast_iron", "Cast Iron", 2, "FF6E6A68", 420, 2.0, 5.5, "minecraft:iron", (0.1, 0.05, -0.05, -0.05), (0.0, 0.05), (0.0, -0.05, 0.05),
     (2.0, 6.0, 5.0, 2.0), 1.0, 0.05, "dense", "projectile_protection", (), ()),
    ("nickel", "Nickel", 2, "FFB8B59C", 340, 1.75, 6.0, "minecraft:iron", (0.05, 0.0, 0.0, 0.05), (0.05, 0.0), (0.05, 0.0, 0.0),
     (2.0, 6.0, 5.0, 2.0), 1.0, 0.0, "solid", "sturdy", (), ()),
    ("thaumium", "Thaumium", 3, "FF6C57C9", 780, 2.5, 6.5, "minecraft:diamond", (0.0, 0.05, 0.05, 0.05), (0.05, 0.05), (0.1, 0.05, 0.05),
     (2.0, 6.0, 5.0, 2.0), 1.5, 0.0, "enhanced", "magic_protection", (), ()),
    ("biosteel", "Biosteel", 3, "FF6FB06A", 700, 2.5, 6.0, "minecraft:diamond", (0.15, 0.0, 0.0, 0.0), (0.0, 0.15), (0.0, 0.0, 0.05),
     (2.0, 6.0, 5.0, 2.0), 2.0, 0.0, "maintained", "vital_protection", (), ()),
    ("energite", "Energite", 3, "FF37D6E0", 500, 2.25, 7.5, "minecraft:diamond", (-0.05, 0.0, 0.1, 0.15), (0.0, -0.05), (0.0, 0.15, 0.1),
     (2.0, 6.0, 5.0, 2.0), 1.0, 0.0, "shock", "kinetic", (), ()),
    ("mithril", "Mithril", 3, "FF8FC8F0", 700, 2.5, 8.5, "minecraft:diamond", (0.0, 0.0, 0.1, 0.1), (0.1, 0.05), (0.1, 0.1, 0.1),
     (2.0, 6.0, 5.0, 2.0), 2.0, 0.0, "lightweight", "melee_protection", (), ()),
    # netherite tier: manyullyn (1250, 3.5, 6.5, weapon handle, toughness 3) is the yardstick
    ("adamant", "Adamant", 4, "FF9B2B2B", 1150, 3.25, 7.0, "minecraft:netherite", (0.05, 0.1, -0.05, 0.0), (0.0, 0.1), (0.0, -0.05, 0.1),
     (3.0, 7.0, 5.0, 2.0), 2.5, 0.1, "dense", "stalwart", (), ()),
    ("duratium", "Duratium", 4, "FFB5BCC9", 1250, 3.25, 8.5, "minecraft:netherite", (0.15, 0.0, 0.05, 0.2), (0.05, 0.15), (0.05, 0.05, 0.15),
     (3.0, 7.0, 6.0, 2.0), 3.0, 0.05, "lightweight", "melee_protection", (), ()),
    ("nethersteel", "Nethersteel", 4, "FF5A3A3A", 1150, 3.25, 7.0, "minecraft:netherite", (0.0, 0.15, 0.0, -0.05), (-0.05, 0.05), (-0.05, -0.1, 0.2),
     (3.0, 7.0, 5.0, 2.0), 3.0, 0.1, "raging", "vital_protection", (), ()),
    ("pyrium", "Pyrium", 4, "FFE8553A", 1000, 3.0, 7.0, "minecraft:netherite", (0.0, 0.1, 0.1, 0.0), (0.05, 0.0), (0.05, 0.15, 0.1),
     (2.0, 7.0, 5.0, 2.0), 2.5, 0.0, "valiant", "recurrent_protection", (), ()),
    ("void_metal", "Void Metal", 4, "FF2F1F4F", 900, 3.5, 7.5, "minecraft:netherite", (-0.05, 0.1, 0.1, 0.05), (0.1, -0.05), (0.15, 0.05, 0.15),
     (2.0, 7.0, 5.0, 2.0), 2.0, 0.0, "insatiable", "warded", (), ()),
    # the best metal of the pack
    ("prometheum", "Prometheum", 4, "FFE0803A", 9000, 9.0, 20.0, "minecraft:netherite", (0.25, 0.25, 0.45, 0.25), (0.15, 0.25), (0.2, 0.2, 0.35),
     (4.0, 9.0, 7.0, 4.0), 5.0, 0.2, "momentum", "recurrent_protection", (("reinforced", 2),), (("revitalizing", 1),)),
]:
    material(nome, nome_en, tier, cor, paleta_de(cor), dur, atq, vel, nivel, grip, cabo, arco, tenac, resist, k(traco), k(armadura),
             pecas=pecas, tracos_extra=[(k(t), n) for t, n in extra], armadura_extra=[(k(t), n) for t, n in extra_arm])

# Molten forms: fluids are registered by Metais.java from data/caminhos/metais.json; here are the tags, the smeltery
# melting and casting recipes (same amounts and times as Modern Foundry's own metals) and the material fluid recipes
# that let the smeltery cast tool parts. temperature = melting point of ingots (iron 800, cobalt 950, netherite 1250).
TEMPERATURA = {"cast_iron": 800, "nickel": 750, "titanium": 1000, "thaumium": 900, "biosteel": 900, "energite": 950,
               "prometheum": 950, "mithril": 950, "titanium_alloy": 1150, "duratium": 1100, "nethersteel": 1200,
               "pyrium": 1100, "void_metal": 1200, "adamant": 1250, "lithium": 400}
NOMES_EN = {"cast_iron": "Cast Iron", "nickel": "Nickel", "titanium": "Titanium", "thaumium": "Thaumium", "biosteel": "Biosteel",
            "energite": "Energite", "prometheum": "Prometheum", "mithril": "Mithril", "titanium_alloy": "Titanium Alloy",
            "duratium": "Duratium", "nethersteel": "Nethersteel", "pyrium": "Pyrium", "void_metal": "Void Metal", "adamant": "Adamant",
            "lithium": "Lithium"}
SEM_MATERIAL = {"lithium"}  # molten only (melts and casts back), not a tool material
grava("data/caminhos/metais.json", [{"name": n, "color": CORES_REAIS[n]["color"], "temperature": TEMPERATURA[n]} for n in TEMPERATURA])
LANG_FLUIDOS = {}
for nome, temp in TEMPERATURA.items():
    fluido = {"amount": None, "tag": f"c:molten_{nome}"}
    quant = lambda n: {"amount": n, "tag": f"c:molten_{nome}"}
    tag = lambda tipo: {"tag": f"c:{tipo}/{nome}"}
    cond_tag = lambda tipo: [{"type": "hilt:tag_filled", "tag": f"c:{tipo}/{nome}"}]
    grava(f"data/c/tags/fluid/molten_{nome}.json", {"values": [f"caminhos:molten_{nome}"]})
    for parte, tipo, qtd, tempo in (("ingot", "ingots", 90, 54), ("nugget", "nuggets", 10, 18), ("block", "storage_blocks", 810, 161)):
        grava(f"data/modernfoundry/recipe/smeltery/melting/metal/{nome}/{parte}.json", {
            "type": "modernfoundry:melting", "id": f"modernfoundry:smeltery/melting/metal/{nome}/{parte}",
            "neoforge:conditions": cond_tag(tipo), "ingredient": tag(tipo), "result": quant(qtd), "temperature": temp, "time": tempo})
        if parte == "block":
            grava(f"data/modernfoundry/recipe/smeltery/casting/metal/{nome}/block.json", {
                "type": "modernfoundry:casting_basin", "id": f"modernfoundry:smeltery/casting/metal/{nome}/block",
                "neoforge:conditions": cond_tag(tipo), "cooling_time": tempo, "fluid": quant(qtd), "result": tag(tipo)})
        else:
            for molde, nome_molde, consumido in (("multi_use", "gold_cast", False), ("single_use", "sand_cast", True)):
                receita_fundicao = {"type": "modernfoundry:casting_table", "id": f"modernfoundry:smeltery/casting/metal/{nome}/{parte}_{nome_molde}",
                                    "cast": {"tag": f"modernfoundry:casts/{molde}/{parte}"}, "neoforge:conditions": cond_tag(tipo),
                                    "cooling_time": tempo, "fluid": quant(qtd), "result": tag(tipo)}
                if consumido:
                    receita_fundicao["cast_consumed"] = True
                grava(f"data/modernfoundry/recipe/smeltery/casting/metal/{nome}/{parte}_{nome_molde}.json", receita_fundicao)
    if nome not in SEM_MATERIAL:
        grava(f"data/modernfoundry/recipe/tools/materials/casting/{nome}.json", {
            "type": "modernfoundry:material_fluid", "id": f"modernfoundry:tools/materials/casting/{nome}",
            "neoforge:conditions": cond_tag("ingots"), "fluid": quant(90), "output": f"modernfoundry:{nome}", "temperature": temp + 300})
        grava(f"data/modernfoundry/recipe/tools/materials/melting/{nome}.json", {
            "type": "modernfoundry:material_melting", "id": f"modernfoundry:tools/materials/melting/{nome}",
            "neoforge:conditions": cond_tag("ingots"), "input": f"modernfoundry:{nome}", "result": quant(90), "temperature": temp + 300})
    # client side of the fluid: block state, particle model and bucket model
    grava(f"assets/caminhos/blockstates/molten_{nome}.json", {"variants": {"": {"model": "caminhos:block/molten_metal"}}})
    grava(f"assets/caminhos/models/item/molten_{nome}_bucket.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "minecraft:item/bucket"}})
    LANG_FLUIDOS.update({f"fluid_type.caminhos.molten_{nome}": f"Molten {NOMES_EN[nome]}", f"block.caminhos.molten_{nome}": f"Molten {NOMES_EN[nome]}",
                         f"item.caminhos.molten_{nome}_bucket": f"Molten {NOMES_EN[nome]} Bucket"})
grava("assets/caminhos/models/block/molten_metal.json", {"textures": {"particle": "minecraft:block/lava_still"}})
for idioma in ("en_us", "pt_br"):
    arquivo = os.path.join(R, f"assets/caminhos/lang/{idioma}.json")
    atual = json.load(open(arquivo))
    if idioma == "pt_br":
        atual.update({k: v.replace("Molten ", "") .replace(" Bucket", "") for k, v in LANG_FLUIDOS.items()})
        for k in LANG_FLUIDOS:
            nome = atual[k]
            atual[k] = ("Balde de " + nome + " derretido") if k.startswith("item.") else (nome + " derretido")
    else:
        atual.update(LANG_FLUIDOS)
    grava(f"assets/caminhos/lang/{idioma}.json", atual)
# Ores of the metals added to the smeltery: same format as Modern Foundry's own ores. "rate": "metal" applies the ore
# rate of the config (12 nuggets per unit by default): raw ore 90 mB -> 1.33 ingots, ore block 180 mB -> 2.67 ingots.
for nome, temp, (t_bruto, t_minerio, t_bloco), subproduto, triturado in [
        ("titanium", 1000, (100, 167, 401), {"amount": 90, "rate": "metal", "tag": "c:molten_iron"}, "rocketnautics:crushed_raw_titanium"),
        ("mithril", 950, (97, 162, 390), {"amount": 25, "rate": "gem", "tag": "modernfoundry:molten_amethyst"}, None),
        ("lithium", 400, (60, 100, 240), None, "tfmg:crushed_raw_lithium"),
        ("platinum", 970, (98, 164, 394), {"amount": 90, "rate": "metal", "tag": "c:molten_gold"}, "createpropulsion:crushed_raw_platinum")]:
    partes = [("raw", {"tag": f"c:raw_materials/{nome}"}, [{"type": "hilt:tag_filled", "tag": f"c:raw_materials/{nome}"}], 90, t_bruto),
              ("raw_block", {"tag": f"c:storage_blocks/raw_{nome}"}, [{"type": "hilt:tag_filled", "tag": f"c:storage_blocks/raw_{nome}"}], 810, t_bloco),
              ("ore_singular", {"type": "neoforge:difference", "base": {"tag": f"c:ores/{nome}"},
                                "subtracted": {"tag": "modernfoundry:non_singular_ore_rates"}}, [{"type": "hilt:tag_filled", "tag": f"c:ores/{nome}"}], 180, t_minerio)]
    if nome == "platinum":
        partes = []  # Modern Foundry melts platinum ores itself; only Propulsion's crushed platinum was missing
    if triturado:  # crushed ore (Create's crushing wheels): same as a raw ore, like Modern Foundry's own crushed recipes
        partes.append((f"crushed_{triturado.split(':')[0]}", {"item": triturado}, [{"type": "neoforge:item_exists", "item": triturado}], 90, t_bruto))
    for parte, ingrediente, condicoes, qtd, tempo in partes:
        escala = qtd // 90
        r = {"type": "modernfoundry:ore_melting", "id": f"modernfoundry:smeltery/melting/metal/{nome}/{parte}", "neoforge:conditions": condicoes,
             "ingredient": ingrediente, "rate": "metal", "result": {"amount": qtd, "tag": f"c:molten_{nome}"}, "temperature": temp, "time": tempo}
        if subproduto:
            r["byproducts"] = [{**subproduto, "amount": subproduto["amount"] * escala}]
        grava(f"data/modernfoundry/recipe/smeltery/melting/metal/{nome}/{parte}.json", r)

# Modern Foundry recipes that point at tags this pack does not fill (1.20 names) or that the port never had
grava("data/modernfoundry/recipe/smeltery/melting/obsidian/block.json", {  # c:obsidian became c:obsidians in 1.21
    "type": "modernfoundry:melting", "id": "modernfoundry:smeltery/melting/obsidian/block", "ingredient": {"tag": "c:obsidians/normal"},
    "result": {"amount": 1000, "fluid": "modernfoundry:molten_obsidian"}, "temperature": 1000, "time": 133})
for nome, ingrediente, qtd, tempo in (("rod", {"tag": "c:rods/blaze"}, 100, 80), ("powder", {"item": "minecraft:blaze_powder"}, 50, 40)):
    grava(f"data/modernfoundry/recipe/smeltery/melting/blaze/{nome}.json", {  # casting a blaze rod takes 100 mB of blazing blood
        "type": "modernfoundry:melting", "id": f"modernfoundry:smeltery/melting/blaze/{nome}", "ingredient": ingrediente,
        "result": {"amount": qtd, "fluid": "modernfoundry:blazing_blood"}, "temperature": 1000, "time": tempo})
grava("data/c/tags/item/coal_coke.json", {"replace": False, "values": [{"id": "tfmg:coal_coke", "required": False}]})  # Create steel alloy
grava("data/modernfoundry/tags/item/modifiable/armor/golden.json", {"values": ["#modernfoundry:modifiable/armor/worn"]})  # Golden modifier

# Mob drops melt into what the mob itself gives when melted alive (entity melting), so a spawner farm (ApotSpawner
# Nexus kills virtually) is enough. Potions: one bottle (250 mB) per drop, about what brewing gets from the same item.
POCAO = lambda efeito: {"amount": 250, "nbt": {"Potion": efeito}, "tag": "c:potion"}
for nome, ingrediente, resultado, tempo in [
        ("phantom_membrane", {"item": "minecraft:phantom_membrane"}, POCAO("minecraft:slow_falling"), 60),   # phantom
        ("ghast_tear", {"item": "minecraft:ghast_tear"}, POCAO("minecraft:regeneration"), 60),               # ghast
        ("shulker_shell", {"item": "minecraft:shulker_shell"}, POCAO("modernfoundry:_levitation"), 80),      # shulker
        ("turtle_scute", {"item": "minecraft:turtle_scute"}, POCAO("minecraft:turtle_master"), 80),          # turtle
        ("glow_ink_sac", {"item": "minecraft:glow_ink_sac"}, POCAO("minecraft:night_vision"), 60),           # glow squid
        ("pufferfish", {"item": "minecraft:pufferfish"}, POCAO("minecraft:water_breathing"), 60),            # pufferfish
        ("raw_meat", {"tag": "c:foods/raw_meat"}, {"amount": 100, "fluid": "modernfoundry:meat_soup"}, 40),  # farm animals
        ("rotten_flesh", {"item": "minecraft:rotten_flesh"}, {"amount": 10, "tag": "c:molten_iron"}, 40)]:   # zombies
    grava(f"data/modernfoundry/recipe/smeltery/melting/mob_drops/{nome}.json", {
        "type": "modernfoundry:melting", "id": f"modernfoundry:smeltery/melting/mob_drops/{nome}", "ingredient": ingrediente,
        "result": resultado, "temperature": 100, "time": tempo})

# Electric smeltery heater (caminhos.Aquecedor): Forge Energy -> "electric heat" in a tank block of the smeltery/foundry
grava("data/modernfoundry/recipe/smeltery/melting/fuel/caminhos_electric_heat.json", {
    "type": "modernfoundry:melting_fuel", "id": "modernfoundry:smeltery/melting/fuel/caminhos_electric_heat", "duration": 100,
    "fluid": {"amount": 10, "fluid": "caminhos:electric_heat"}, "rate": 15, "temperature": 1500})
# a plain heating coil makes mild heat: 1000 degrees, the speed of lava-level fuels
grava("data/modernfoundry/recipe/smeltery/melting/fuel/caminhos_mild_electric_heat.json", {
    "type": "modernfoundry:melting_fuel", "id": "modernfoundry:smeltery/melting/fuel/caminhos_mild_electric_heat", "duration": 100,
    "fluid": {"amount": 10, "fluid": "caminhos:mild_electric_heat"}, "rate": 10, "temperature": 1000})
# Heating coils for the heater (never used up): copper, redstone and iron; the blazing one wraps it in blaze rods and gold
receita("bobina_aquecimento", "minecraft:crafting_shaped", ["modernfoundry"], category="misc",
        pattern=["CRC", "RIR", "CRC"], key={"C": {"tag": "c:ingots/copper"}, "R": {"tag": "c:dusts/redstone"}, "I": {"tag": "c:ingots/iron"}},
        result={"id": "caminhos:heating_coil", "count": 1})
receita("bobina_aquecimento_ardente", "minecraft:crafting_shaped", ["modernfoundry"], category="misc",
        pattern=["BGB", "GHG", "BGB"], key={"B": {"tag": "c:rods/blaze"}, "G": {"tag": "c:ingots/gold"}, "H": {"item": "caminhos:heating_coil"}},
        result={"id": "caminhos:blazing_heating_coil", "count": 1})
for bobina in ("heating_coil", "blazing_heating_coil"):
    grava(f"assets/caminhos/models/item/{bobina}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"caminhos:item/{bobina}"}})
# the seared heater goes in both structures; the scorched one is the foundry's look-alike
grava("data/modernfoundry/tags/block/smeltery/tanks.json", {"replace": False, "values": ["caminhos:electric_heater"]})
grava("data/modernfoundry/tags/block/foundry/tanks.json", {"replace": False, "values": ["caminhos:electric_heater", "caminhos:scorched_electric_heater"]})
grava("data/minecraft/tags/block/mineable/pickaxe.json", {"replace": False, "values": ["caminhos:electric_heater", "caminhos:scorched_electric_heater"]})
for bloco, tijolo in (("electric_heater", "modernfoundry:seared_brick"), ("scorched_electric_heater", "modernfoundry:scorched_brick")):
    grava(f"data/caminhos/loot_table/blocks/{bloco}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:item", "name": f"caminhos:{bloco}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    nome = "aquecedor_eletrico" + ("_queimado" if "scorched" in bloco else "")
    receita(nome, "minecraft:crafting_shaped", ["modernfoundry", "oritech"], category="misc",
            pattern=["BBB", "CMC", "BRB"], key={"B": {"item": tijolo}, "C": {"item": "oritech:magnetic_coil"},
                                                "M": {"item": "oritech:motor"}, "R": {"tag": "c:storage_blocks/redstone"}},
            result={"id": f"caminhos:{bloco}", "count": 1})
    receita(nome + "_sem_oritech", "minecraft:crafting_shaped", ["modernfoundry"], category="misc",
            pattern=["BBB", "CGC", "BRB"], key={"B": {"item": tijolo}, "C": {"tag": "c:ingots/copper"},
                                                "G": {"tag": "c:ingots/gold"}, "R": {"tag": "c:storage_blocks/redstone"}},
            result={"id": f"caminhos:{bloco}", "count": 1})
    grava(f"assets/caminhos/blockstates/{bloco}.json", {"variants": {"in_structure=false": {"model": f"caminhos:block/{bloco}"},
                                                                    "in_structure=true": {"model": f"caminhos:block/{bloco}"}}})
    grava(f"assets/caminhos/models/block/{bloco}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"caminhos:block/{bloco}"}})
    grava(f"assets/caminhos/models/item/{bloco}.json", {"parent": f"caminhos:block/{bloco}"})

# The Tinkers port ships its global loot modifiers but not NeoForge's list that turns them on, so none of them ran:
# Severing heads, Autosmelt, Melting, Lustrous, Chrysophilite, Tasty bacon, necrotic bones. Same order as Tinkers' own list.
import glob, zipfile
TINKERS_JAR = glob.glob(os.path.join(R, "../../../../dist/mods/TinkersConstruct-*.jar"))[0]
PREFIXO_LUSTROUS = "data/modernfoundry/loot_modifiers/lustrous/"
LUSTROUS = sorted(n[len(PREFIXO_LUSTROUS):-5] for n in zipfile.ZipFile(TINKERS_JAR).namelist()
                  if n.startswith(PREFIXO_LUSTROUS) and n.endswith(".json"))
grava("data/neoforge/loot_modifiers/global_loot_modifiers.json", {"replace": False, "entries":
    ["modernfoundry:wither_bone", "modernfoundry:modifier_hook", "modernfoundry:tasty_bacon", "modernfoundry:chrysophilite_modifier"]
    + [f"modernfoundry:lustrous/{m}" for m in LUSTROUS] + ["caminhos:mob_nuggets"]})  # ours last: after anything that adds drops

# Tinkers modifiers for the enchantments of Apothic Enchanting / Apothic Spawners: each one puts the enchantment on the
# tool at the modifier's level (the same module the Luck modifier uses for Fortune).
# id, enchantment, English, Portuguese, color, tool tags, slot ("abilities" once / "upgrades" or "defense" per level), inputs per level
G = lambda t: {"tag": t}
I = lambda i: {"item": i}
ARMA = ["modernfoundry:modifiable/melee/weapon"]
ENCANTOS = [
    ("boon_of_the_earth", "apothic_enchanting", "Boon of the Earth", "Dádiva da Terra", "#7FBF5F", ["minecraft:pickaxes"], "abilities",
     [[G("c:storage_blocks/raw_iron"), G("c:storage_blocks/raw_copper"), G("c:gems/emerald")],
      [G("c:storage_blocks/raw_gold"), G("c:storage_blocks/raw_gold"), G("c:gems/emerald")],
      [G("c:gems/diamond"), G("c:gems/diamond"), G("c:storage_blocks/raw_gold")],
      [G("c:storage_blocks/emerald"), G("c:gems/diamond"), G("c:gems/diamond")],
      [G("c:storage_blocks/diamond"), I("minecraft:ancient_debris")]],
     "Ores may be found when mining stone.", "Minérios podem surgir ao minerar pedra."),
    ("miners_fervor", "apothic_enchanting", "Miner's Fervor", "Fervor do Minerador", "#E0B040", ["modernfoundry:modifiable/harvest"], "upgrades",
     [[G("c:storage_blocks/redstone"), I("minecraft:glowstone"), I("minecraft:sugar")]] * 3 +
     [[G("c:storage_blocks/redstone"), I("minecraft:glowstone"), G("c:gems/emerald")]] * 2,
     "You mine very fast, but never instantly.", "Minera muito rápido, mas nunca instantâneo."),
    ("chainsaw", "apothic_enchanting", "Chainsaw", "Motosserra", "#B05A2A", ["minecraft:axes"], "abilities",
     [[G("c:storage_blocks/iron"), G("c:storage_blocks/iron"), I("minecraft:piston"), G("c:gems/diamond")]],
     "Trees will be annihilated.", "Derruba a árvore inteira."),
    ("natures_blessing", "apothic_enchanting", "Nature's Blessing", "Bênção da Natureza", "#5FD35F", ["minecraft:hoes"], "abilities",
     [[I("minecraft:bone_block"), I("minecraft:bone_block"), I("minecraft:moss_block")],
      [I("minecraft:bone_block"), I("minecraft:bone_block"), I("minecraft:bone_block"), I("minecraft:glow_berries")],
      [I("minecraft:bone_block"), I("minecraft:bone_block"), G("c:gems/emerald"), I("minecraft:flowering_azalea")],
      [I("minecraft:bone_block"), I("minecraft:bone_block"), I("minecraft:bone_block"), I("minecraft:glow_berries"), G("c:gems/emerald")],
      [I("minecraft:bone_block"), I("minecraft:bone_block"), I("minecraft:bone_block"), I("minecraft:flowering_azalea"), I("minecraft:golden_carrot")],
      [I("minecraft:bone_block"), I("minecraft:bone_block"), I("minecraft:bone_block"), G("c:storage_blocks/emerald")],
      [I("minecraft:bone_block"), I("minecraft:bone_block"), G("c:storage_blocks/emerald"), I("minecraft:golden_apple"), I("minecraft:glow_berries")]],
     "The tool can bonemeal crops.", "A ferramenta aduba as plantações."),
    ("tempting", "apothic_enchanting", "Tempting", "Tentação", "#F0D070", ["minecraft:hoes"], "abilities",
     [[I("minecraft:wheat"), I("minecraft:carrot"), I("minecraft:wheat_seeds"), I("minecraft:golden_carrot")]],
     "Farm animals follow you while you hold it.", "Animais da fazenda seguem quem a segura."),
    ("knowledge_of_the_ages", "apothic_enchanting", "Knowledge of the Ages", "Conhecimento das Eras", "#7FFF5F", ARMA, "abilities",
     [[I("minecraft:experience_bottle"), I("minecraft:experience_bottle"), G("c:storage_blocks/lapis")],
      [I("minecraft:experience_bottle"), I("minecraft:experience_bottle"), I("minecraft:experience_bottle"), I("minecraft:book")],
      [I("minecraft:experience_bottle"), I("minecraft:experience_bottle"), G("c:gems/diamond"), G("c:storage_blocks/lapis")]],
     "Enemy drops become experience.", "Os drops dos inimigos viram experiência."),
    ("scavenger", "apothic_enchanting", "Scavenger", "Saqueador", "#D0A040", ARMA, "abilities",
     [[G("c:ingots/gold"), G("c:ingots/gold"), G("c:leathers")],
      [G("c:storage_blocks/gold"), I("minecraft:rabbit_foot")],
      [G("c:storage_blocks/gold"), G("c:storage_blocks/gold"), G("c:gems/emerald")]],
     "Mobs may roll their loot twice.", "Mobs podem dropar o saque duas vezes."),
    ("capturing", "apothic_spawners", "Capturing", "Captura", "#F0F0A0", ARMA, "abilities",
     [[I("minecraft:egg"), I("minecraft:egg"), G("c:ender_pearls")],
      [I("minecraft:egg"), I("minecraft:egg"), I("minecraft:egg"), I("minecraft:ghast_tear")],
      [I("minecraft:egg"), I("minecraft:egg"), I("minecraft:dragon_breath")],
      [I("minecraft:egg"), I("minecraft:egg"), I("minecraft:egg"), I("minecraft:ghast_tear"), G("c:ender_pearls")],
      [I("minecraft:egg"), I("minecraft:egg"), I("minecraft:ghast_tear"), I("minecraft:ghast_tear"), I("minecraft:dragon_breath")],
      [I("minecraft:egg"), I("minecraft:egg"), I("minecraft:dragon_breath"), I("minecraft:dragon_breath"), G("c:gems/diamond")],
      [I("minecraft:egg"), I("minecraft:egg"), I("minecraft:dragon_breath"), I("minecraft:dragon_breath"), G("c:nether_stars")]],
     "Mobs may drop their spawn egg.", "Mobs podem dropar o próprio ovo."),
    ("life_mending", "apothic_enchanting", "Life Mending", "Reparo Vital", "#FF6F8F", ["modernfoundry:modifiable/durability"], "upgrades",
     [[I("minecraft:golden_apple"), I("minecraft:glistering_melon_slice")],
      [I("minecraft:golden_apple"), I("minecraft:golden_apple"), I("minecraft:ghast_tear")],
      [I("minecraft:totem_of_undying"), I("minecraft:golden_apple")]],
     "Healing you receive repairs the tool.", "A cura recebida repara a ferramenta."),
    ("icy_thorns", "apothic_enchanting", "Icy Thorns", "Espinhos Gélidos", "#8FD8FF", ["modernfoundry:modifiable/armor/chestplate"], "defense",
     [[I("minecraft:packed_ice"), I("minecraft:packed_ice"), I("minecraft:cactus")],
      [I("minecraft:blue_ice"), I("minecraft:cactus"), I("minecraft:cactus")],
      [I("minecraft:blue_ice"), I("minecraft:blue_ice"), I("minecraft:cactus")],
      [I("minecraft:blue_ice"), I("minecraft:blue_ice"), I("minecraft:cactus"), G("c:gems/diamond")],
      [I("minecraft:blue_ice"), I("minecraft:blue_ice"), I("minecraft:blue_ice"), I("minecraft:cactus"), G("c:gems/diamond")]],
     "Slows whoever hits you.", "Deixa lento quem acerta você."),
    ("berserkers_fury", "apothic_enchanting", "Berserker's Fury", "Fúria do Berserker", "#E04030", ["modernfoundry:modifiable/armor/chestplate"], "abilities",
     [[I("minecraft:blaze_powder"), I("minecraft:blaze_powder"), I("minecraft:rotten_flesh")],
      [G("c:rods/blaze"), G("c:rods/blaze"), I("minecraft:nether_wart")],
      [G("c:rods/blaze"), G("c:rods/blaze"), I("minecraft:magma_cream"), I("minecraft:magma_cream")]],
     "Taking damage enrages you.", "Tomar dano deixa você enfurecido."),
    ("rebounding", "apothic_enchanting", "Rebounding", "Ricochete", "#7FE07F",
     ["modernfoundry:modifiable/armor/chestplate", "modernfoundry:modifiable/armor/leggings"], "defense",
     [[I("minecraft:slime_block"), I("minecraft:piston")],
      [I("minecraft:slime_block"), I("minecraft:slime_block"), I("minecraft:piston")],
      [I("minecraft:slime_block"), I("minecraft:slime_block"), I("minecraft:sticky_piston"), G("c:ender_pearls")],
      [I("minecraft:slime_block"), I("minecraft:slime_block"), I("minecraft:sticky_piston"), I("minecraft:sticky_piston"), G("c:ender_pearls")],
      [I("minecraft:slime_block"), I("minecraft:slime_block"), I("minecraft:slime_block"), I("minecraft:sticky_piston"), G("c:gems/diamond")]],
     "Melee attackers are knocked far away.", "Quem ataca de perto é arremessado longe."),
    ("mending", "minecraft", "Mending", "Remendo", "#7FD0FF", ["modernfoundry:modifiable/durability"], "upgrades",
     [[I("minecraft:experience_bottle"), I("minecraft:experience_bottle"), G("c:gems/diamond"), G("c:storage_blocks/lapis"), G("c:storage_blocks/lapis")]],
     "Experience orbs you pick up repair the tool.", "Orbes de experiência coletados reparam a ferramenta."),
    ("stable_footing", "apothic_enchanting", "Stable Footing", "Passo Firme", "#C0C0C0", ["modernfoundry:modifiable/armor/boots"], "upgrades",
     [[I("minecraft:phantom_membrane"), I("minecraft:phantom_membrane"), G("c:feathers"), G("c:feathers")]],
     "No mining speed penalty while flying.", "Sem penalidade de mineração ao voar."),
]
# icon in the Tinker Station: the item that best says what the enchantment does
ICONE = {"boon_of_the_earth": "minecraft:item/raw_gold", "miners_fervor": "minecraft:item/golden_pickaxe",
         "chainsaw": "minecraft:item/iron_axe", "natures_blessing": "minecraft:item/bone_meal", "tempting": "minecraft:item/wheat",
         "knowledge_of_the_ages": "minecraft:item/experience_bottle", "scavenger": "minecraft:item/gold_ingot",
         "capturing": "minecraft:item/egg", "mending": "minecraft:item/enchanted_book", "life_mending": "minecraft:item/golden_apple",
         "icy_thorns": "minecraft:item/snowball", "berserkers_fury": "minecraft:item/blaze_powder",
         "rebounding": "minecraft:item/slime_ball", "stable_footing": "minecraft:item/feather"}
LANG_MOD_EN, LANG_MOD_PT, ICONES, CORES_MOD = {}, {}, {}, {}
for mid, mod, en, pt, cor, ferramentas, slot, niveis, desc_en, desc_pt in ENCANTOS:
    predicado = ({"type": "hilt:tag", "tag": ferramentas[0]} if len(ferramentas) == 1 else
                 {"type": "hilt:or", "predicates": [{"type": "hilt:tag", "tag": t} for t in ferramentas]})
    # no enchantment glint (user, 2026-12-07): each modifier draws its own overlay on the tool instead
    definicao = {"modules": [{"type": "modernfoundry:constant_enchantment", "level": 1, "name": f"{mod}:{mid}", "tool": predicado}]}
    if len(niveis) == 1:
        definicao["level_display"] = "modernfoundry:no_levels"
    grava(f"data/caminhos/tinkering/modifiers/{mid}.json", definicao)
    for n, entradas in enumerate(niveis, 1):
        r = {"type": "modernfoundry:modifier", "id": f"caminhos:tinkers/{mid}_{n}", "allow_crystal": n == 1, "inputs": entradas,
             "level": n, "result": f"caminhos:{mid}", "tools": [{"tag": t} for t in ferramentas]}
        if mod != "minecraft":
            r["neoforge:conditions"] = cond(mod)
        if n == 1:  # only the first level takes a slot; higher levels cost materials only
            r["slots"] = {slot: 1}
        grava(f"data/caminhos/recipe/tinkers/{mid}_{n}.json", r)
    # removing the last level gives the slot back (there was no salvage recipe before 2.5.0)
    grava(f"data/caminhos/recipe/tinkers/salvage/{mid}.json", {"type": "modernfoundry:modifier_salvage", "id": f"caminhos:tinkers/salvage/{mid}",
          "modifier": f"caminhos:{mid}", "level": {"max": 1}, "slots": {slot: 1}, "tools": [{"tag": t} for t in ferramentas],
          **({"neoforge:conditions": cond(mod)} if mod != "minecraft" else {})})
    ICONES[f"caminhos:{mid}"] = [ICONE[mid]]
    CORES_MOD[mid] = cor
    LANG_MOD_EN.update({f"modifier.caminhos.{mid}": en, f"modifier.caminhos.{mid}.flavor": "Old magic, new metal.",
                        f"modifier.caminhos.{mid}.description": desc_en + f" Works as the {en} enchantment."})
    LANG_MOD_PT.update({f"modifier.caminhos.{mid}": pt, f"modifier.caminhos.{mid}.flavor": "Magia antiga, metal novo.",
                        f"modifier.caminhos.{mid}.description": desc_pt + f" Funciona como o encantamento {pt}."})
# Arcane Affinity: slotless, gives the slots enchanted gear would otherwise outgrow Tinkers' tools with.
# +1 upgrade per level, and level 3 adds an ability slot. Apothic Enchanting materials.
grava("data/caminhos/tinkering/modifiers/arcane_affinity.json", {"modules": [
    {"type": "modernfoundry:modifier_slot", "name": "upgrades", "each_level": 1},
    {"type": "modernfoundry:modifier_slot", "name": "abilities", "flat": 1, "modifier_level": {"min": 3}}],
    "level_display": {"type": "modernfoundry:unique", "first_unique": False, "unique_until": 3}})
for n, entradas in enumerate([
        [I("minecraft:enchanted_book"), G("c:storage_blocks/lapis"), G("c:storage_blocks/lapis"), I("minecraft:experience_bottle"), I("minecraft:experience_bottle")],
        [I("apothic_enchanting:infused_breath"), I("apothic_enchanting:infused_breath"), G("c:gems/diamond"), G("c:gems/diamond"), I("minecraft:experience_bottle")],
        [I("apothic_enchanting:warden_tendril"), I("apothic_enchanting:infused_breath"), I("apothic_enchanting:infused_breath"),
         G("c:storage_blocks/diamond"), I("minecraft:echo_shard")]], 1):
    grava(f"data/caminhos/recipe/tinkers/arcane_affinity_{n}.json", {
        "type": "modernfoundry:modifier", "id": f"caminhos:tinkers/arcane_affinity_{n}", "neoforge:conditions": cond("apothic_enchanting"),
        "allow_crystal": n == 1, "inputs": entradas, "level": n, "result": "caminhos:arcane_affinity", "tools": {"tag": "modernfoundry:modifiable"}})
ICONES["caminhos:arcane_affinity"] = ["apothic_enchanting:items/infused_breath"]
CORES_MOD["arcane_affinity"] = "#B38CFF"
LANG_MOD_EN.update({"modifier.caminhos.arcane_affinity": "Arcane Affinity", "modifier.caminhos.arcane_affinity.2": "Arcane Harmony",
                    "modifier.caminhos.arcane_affinity.3": "Arcane Mastery", "modifier.caminhos.arcane_affinity.flavor": "Room for more magic.",
                    "modifier.caminhos.arcane_affinity.description": "Takes no slot. Each level adds an upgrade slot; level 3 also adds an ability slot."})
LANG_MOD_PT.update({"modifier.caminhos.arcane_affinity": "Afinidade Arcana", "modifier.caminhos.arcane_affinity.2": "Harmonia Arcana",
                    "modifier.caminhos.arcane_affinity.3": "Maestria Arcana", "modifier.caminhos.arcane_affinity.flavor": "Espaço para mais magia.",
                    "modifier.caminhos.arcane_affinity.description": "Não ocupa slot. Cada nível dá um slot de upgrade; o nível 3 também dá um de habilidade."})
# Iron's Spells upgrade orbs as Tinkers modifiers: one orb per level, up to 3 (Iron's own limit per piece). Same
# attribute and amount as the arcane anvil gives. On armor they count in the armor's slot; on held tools, in the hand.
ORBES = [  # id, orb item, attribute, amount, operation, English, Portuguese, color
    ("fire", "fire", "fire_spell_power", 0.05, "add_multiplied_base", "Fire Orb", "Orbe de Fogo", "#FF6A2A"),
    ("ice", "ice", "ice_spell_power", 0.05, "add_multiplied_base", "Ice Orb", "Orbe de Gelo", "#9FE3FF"),
    ("lightning", "lightning", "lightning_spell_power", 0.05, "add_multiplied_base", "Lightning Orb", "Orbe do Raio", "#7FB8FF"),
    ("holy", "holy", "holy_spell_power", 0.05, "add_multiplied_base", "Holy Orb", "Orbe Sagrado", "#FFE58A"),
    ("ender", "ender", "ender_spell_power", 0.05, "add_multiplied_base", "Ender Orb", "Orbe do Ender", "#B05CFF"),
    ("blood", "blood", "blood_spell_power", 0.05, "add_multiplied_base", "Blood Orb", "Orbe de Sangue", "#C0202A"),
    ("evocation", "evocation", "evocation_spell_power", 0.05, "add_multiplied_base", "Evocation Orb", "Orbe de Evocação", "#8FD8B0"),
    ("nature", "nature", "nature_spell_power", 0.05, "add_multiplied_base", "Nature Orb", "Orbe da Natureza", "#6FCF4A"),
    ("mana", "mana", "max_mana", 50.0, "add_value", "Mana Orb", "Orbe de Mana", "#4FA0FF"),
    ("cooldown", "cooldown", "cooldown_reduction", 0.05, "add_multiplied_base", "Cooldown Orb", "Orbe de Recarga", "#C9C9C9"),
    ("protection", "protection", "spell_resist", 0.05, "add_multiplied_base", "Protection Orb", "Orbe de Proteção", "#E0E0FF"),
]
ARMADURA = {"type": "hilt:tag", "tag": "modernfoundry:modifiable/armor"}
for oid, orbe, atributo, valor, operacao, en, pt, cor in ORBES:
    mid = f"orb_{oid}"
    modulo = {"type": "modernfoundry:attribute", "attribute": f"irons_spellbooks:{atributo}", "each_level": valor, "operation": operacao}
    grava(f"data/caminhos/tinkering/modifiers/{mid}.json", {"modules": [
        {**modulo, "slots": ["head", "chest", "legs", "feet"], "tool": ARMADURA},
        {**modulo, "slots": ["mainhand"], "tool": {"type": "hilt:inverted", "inverted_type": "hilt:tag", "tag": "modernfoundry:modifiable/armor"}}]})
    for faixa, slot in (({"max": 1}, {"upgrades": 1}), ({"min": 2, "max": 3}, None)):
        nome = f"{mid}" if slot else f"{mid}_more"
        r = {"type": "modernfoundry:modifier", "id": f"caminhos:tinkers/{nome}", "neoforge:conditions": cond("irons_spellbooks"),
             "allow_crystal": bool(slot), "inputs": [I(f"irons_spellbooks:{orbe}_upgrade_orb")], "level": faixa, "result": f"caminhos:{mid}",
             "tools": [{"tag": "modernfoundry:modifiable/armor"}, {"tag": "modernfoundry:modifiable/held"}]}
        if slot:
            r["slots"] = slot
        grava(f"data/caminhos/recipe/tinkers/{nome}.json", r)
    grava(f"data/caminhos/recipe/tinkers/salvage/{mid}.json", {"type": "modernfoundry:modifier_salvage", "id": f"caminhos:tinkers/salvage/{mid}",
          "neoforge:conditions": cond("irons_spellbooks"), "modifier": f"caminhos:{mid}", "level": {"max": 1}, "slots": {"upgrades": 1},
          "tools": [{"tag": "modernfoundry:modifiable/armor"}, {"tag": "modernfoundry:modifiable/held"}]})
    ICONES[f"caminhos:{mid}"] = [f"irons_spellbooks:item/upgrade_orb_{oid}"]
    CORES_MOD[mid] = cor
    LANG_MOD_EN.update({f"modifier.caminhos.{mid}": en, f"modifier.caminhos.{mid}.flavor": "Spellcraft, forged in.",
                        f"modifier.caminhos.{mid}.description": f"Gives what the {en.replace(' Orb', '')} upgrade orb gives at the arcane anvil, one orb per level, up to 3."})
    LANG_MOD_PT.update({f"modifier.caminhos.{mid}": pt, f"modifier.caminhos.{mid}.flavor": "Magia forjada no metal.",
                        f"modifier.caminhos.{mid}.description": f"Dá o mesmo que o orbe de upgrade dá na bigorna arcana, um orbe por nível, até 3."})
# Iron's arcane anvil imbues spells into Tinkers tools and armor. Iron's already casts spells from the four armor slots
# (SpellSelectionManager reads head, chest, legs and feet), it only refused to imbue items that are not swords.
grava("data/irons_spellbooks/tags/item/imbue_whitelist.json", {"replace": False, "values": [
    {"id": "#modernfoundry:modifiable/held", "required": False}, {"id": "#modernfoundry:modifiable/armor", "required": False}]})

# Thaumaturge: Vis Attunement gives the vis discount Thaumaturge's own robes give, through the same attribute.
grava("data/caminhos/tinkering/modifiers/vis_attunement.json", {"modules": [
    {"type": "modernfoundry:attribute", "attribute": "thaumaturge:vis_discount", "each_level": 2.0, "operation": "add_value",
     "slots": ["head", "chest", "legs", "feet"], "tool": ARMADURA}]})
for nome, faixa, entradas, slot in (
        ("vis_attunement", {"max": 1}, [I("thaumaturge:salis_mundus"), G("c:ingots/thaumium"), G("c:ingots/thaumium"), G("thaumaturge:vis_crystals")], {"upgrades": 1}),
        ("vis_attunement_more", {"min": 2, "max": 3}, [I("thaumaturge:salis_mundus"), I("thaumaturge:salis_mundus"), G("c:ingots/void_metal"),
                                                     G("thaumaturge:vis_crystals"), G("thaumaturge:vis_crystals")], None)):
    r = {"type": "modernfoundry:modifier", "id": f"caminhos:tinkers/{nome}", "neoforge:conditions": cond("thaumaturge"),
         "allow_crystal": bool(slot), "inputs": entradas, "level": faixa, "result": "caminhos:vis_attunement",
         "tools": [{"tag": "modernfoundry:modifiable/armor/worn"}]}
    if slot:
        r["slots"] = slot
    grava(f"data/caminhos/recipe/tinkers/{nome}.json", r)
grava("data/caminhos/recipe/tinkers/salvage/vis_attunement.json", {"type": "modernfoundry:modifier_salvage", "id": "caminhos:tinkers/salvage/vis_attunement",
      "neoforge:conditions": cond("thaumaturge"), "modifier": "caminhos:vis_attunement", "level": {"max": 1}, "slots": {"upgrades": 1},
      "tools": [{"tag": "modernfoundry:modifiable/armor/worn"}]})
ICONES["caminhos:vis_attunement"] = ["thaumaturge:item/salis_mundus"]
CORES_MOD["vis_attunement"] = "#C77DFF"
LANG_MOD_EN.update({"modifier.caminhos.vis_attunement": "Vis Attunement", "modifier.caminhos.vis_attunement.flavor": "The aura bends a little.",
                    "modifier.caminhos.vis_attunement.description": "2% vis discount per level, up to 3, like Thaumaturge's robes."})
LANG_MOD_PT.update({"modifier.caminhos.vis_attunement": "Afinação de Vis", "modifier.caminhos.vis_attunement.flavor": "A aura cede um pouco.",
                    "modifier.caminhos.vis_attunement.description": "2% de desconto de vis por nível, até 3, como os mantos do Thaumaturge."})
# Ars Nouveau: Mana Boost and Mana Regen on Tinkers armor, through the attributes the enchantments use (+25 max mana and
# +2 mana regen per level), up to the level Apothic Enchanting allows the enchantments (7). Level 1 takes an upgrade slot.
for mid, atributo, valor, cor, en, pt, desc_en, desc_pt, primeiro, mais in (
        ("mana_boost", "ars_nouveau:ars_nouveau.perk.max_mana", 25.0, "#7B4FD6", "Mana Boost", "Aumento de Mana",
         "+25 max mana (Ars Nouveau) per level, up to 7, like the Mana Boost enchantment.",
         "+25 de mana máxima (Ars Nouveau) por nível, até 7, como o encantamento Aumento de Mana.",
         [I("ars_nouveau:source_gem_block"), I("ars_nouveau:magebloom_fiber"), I("ars_nouveau:magebloom_fiber"), G("c:gems/diamond")],
         [I("ars_nouveau:source_gem_block"), I("ars_nouveau:source_gem_block"), I("ars_nouveau:conjuration_essence")]),
        ("mana_regen", "ars_nouveau:ars_nouveau.perk.mana_regen", 2.0, "#4FA8D6", "Mana Regen", "Regeneração de Mana",
         "+2 mana regen (Ars Nouveau) per level, up to 7, like the Mana Regen enchantment.",
         "+2 de regeneração de mana (Ars Nouveau) por nível, até 7, como o encantamento Regeneração de Mana.",
         [I("ars_nouveau:source_gem_block"), I("ars_nouveau:magebloom_fiber"), I("ars_nouveau:magebloom_fiber"), G("c:gems/emerald")],
         [I("ars_nouveau:source_gem_block"), I("ars_nouveau:source_gem_block"), I("ars_nouveau:abjuration_essence")])):
    grava(f"data/caminhos/tinkering/modifiers/{mid}.json", {"modules": [
        {"type": "modernfoundry:attribute", "attribute": atributo, "each_level": valor, "operation": "add_value",
         "slots": ["head", "chest", "legs", "feet"], "tool": ARMADURA}]})
    for nome, faixa, entradas, slot in ((mid, {"max": 1}, primeiro, {"upgrades": 1}), (mid + "_more", {"min": 2, "max": 7}, mais, None)):
        r = {"type": "modernfoundry:modifier", "id": f"caminhos:tinkers/{nome}", "neoforge:conditions": cond("ars_nouveau"),
             "allow_crystal": bool(slot), "inputs": entradas, "level": faixa, "result": f"caminhos:{mid}",
             "tools": [{"tag": "modernfoundry:modifiable/armor/worn"}]}
        if slot:
            r["slots"] = slot
        grava(f"data/caminhos/recipe/tinkers/{nome}.json", r)
    grava(f"data/caminhos/recipe/tinkers/salvage/{mid}.json", {"type": "modernfoundry:modifier_salvage", "id": f"caminhos:tinkers/salvage/{mid}",
          "neoforge:conditions": cond("ars_nouveau"), "modifier": f"caminhos:{mid}", "level": {"max": 1}, "slots": {"upgrades": 1},
          "tools": [{"tag": "modernfoundry:modifiable/armor/worn"}]})
    ICONES[f"caminhos:{mid}"] = ["ars_nouveau:item/source_gem"]
    CORES_MOD[mid] = cor
    LANG_MOD_EN.update({f"modifier.caminhos.{mid}": en, f"modifier.caminhos.{mid}.flavor": "Source flows through the plates.",
                        f"modifier.caminhos.{mid}.description": desc_en})
    LANG_MOD_PT.update({f"modifier.caminhos.{mid}": pt, f"modifier.caminhos.{mid}.flavor": "A Fonte corre pelas placas.",
                        f"modifier.caminhos.{mid}.description": desc_pt})
# Goggles of Revealing on a Tinkers helmet: the same infusion that puts them on the Fortress helm, which marks the helmet
# with the goggles_upgrade component Thaumaturge reads. And runic shielding on Tinkers armor (Thaumaturge reads the
# four armor slots, but its tag only listed curios).
grava("data/caminhos/recipe/thaumaturge/tinkers_helmet_goggles.json", {"neoforge:conditions": cond("thaumaturge"),
      "type": "thaumaturge:infusion", "aspects": [{"amount": 40, "aspect": "thaumaturge:sensus"}, {"amount": 20, "aspect": "thaumaturge:auram"},
      {"amount": 20, "aspect": "thaumaturge:praemunio"}], "catalyst": {"tag": "modernfoundry:modifiable/armor/helmets"},
      "catalyst_patch": {"thaumaturge:goggles_upgrade": {}}, "components": [{"tag": "c:slime_balls"}, {"item": "thaumaturge:goggles_revealing"}],
      "instability": 5, "research": {"entry": "thaumaturge:fortress_mask"}})
grava("data/thaumaturge/tags/item/runic_shieldable.json", {"replace": False, "values": [{"id": "#modernfoundry:modifiable/armor/worn", "required": False}]})
grava("assets/caminhos/tinkering/modifier_icons.json", ICONES)
grava("assets/caminhos/hilt/colors.json", {"modifier.caminhos": CORES_MOD})
for idioma, extra in (("en_us", {**LANG_MOD_EN, "block.caminhos.electric_heater": "Electric Smeltery Heater", "block.caminhos.scorched_electric_heater": "Electric Foundry Heater",
                                 "fluid_type.caminhos.electric_heat": "Electric Heat", "fluid_type.caminhos.mild_electric_heat": "Mild Electric Heat",
                                 "item.caminhos.heating_coil": "Heating Coil", "item.caminhos.blazing_heating_coil": "Blazing Heating Coil",
                                 "caminhos.aquecedor.bobina": "%s inside: %s degrees", "caminhos.aquecedor.sem_bobina": "No heating coil: put one in to heat the smeltery"}),
                      ("pt_br", {**LANG_MOD_PT, "block.caminhos.electric_heater": "Aquecedor Elétrico de Fundição", "block.caminhos.scorched_electric_heater": "Aquecedor Elétrico da Fundição do Nether",
                                 "fluid_type.caminhos.electric_heat": "Calor Elétrico", "fluid_type.caminhos.mild_electric_heat": "Calor Elétrico Brando",
                                 "item.caminhos.heating_coil": "Bobina de Aquecimento", "item.caminhos.blazing_heating_coil": "Bobina de Aquecimento Ardente",
                                 "caminhos.aquecedor.bobina": "%s dentro: %s graus", "caminhos.aquecedor.sem_bobina": "Sem bobina de aquecimento: coloque uma para aquecer a fundição"})):
    arquivo = os.path.join(R, f"assets/caminhos/lang/{idioma}.json")
    atual = json.load(open(arquivo)); atual.update(extra); grava(f"assets/caminhos/lang/{idioma}.json", atual)

# Oritech: ores and raw ores of other mods that its pulverizer and grinder did not take. Same yields as Oritech's own
# (ore -> 2 raw; raw -> 1 crushed + 3 nuggets = 1.33 ingots); the grinder adds a byproduct on top. The metals JAOPCA
# knows get its full Oritech chain (clump -> gem -> dust) instead, so those recipes turn off when it is loaded.
def it(i, n=1): return {"id": i, "count": n}
def oritech(nome, entrada, mods, pulv, extra, ausentes=()):
    for maquina, tempo, saidas in (("pulverizer", 100, pulv), ("grinder", 40, pulv + extra)):
        if saidas:
            receita(f"oritech_{maquina}/{nome}", f"oritech:{maquina}", ["oritech", *mods], ausentes, ingredients=[entrada], results=saidas, time=tempo)
J = ("jaopca",)
T = lambda t: {"tag": t}
oritech("titanio_bruto", T("c:raw_materials/titanium"), ["rocketnautics"],
        [it("rocketnautics:crushed_raw_titanium"), it("rocketnautics:titanium_nugget", 3)], [it("minecraft:iron_nugget", 2)], J)
receita("oritech_grinder/titanio", "oritech:grinder", ["oritech", "rocketnautics"], ingredients=[T("c:ores/titanium")],
        results=[it("rocketnautics:raw_titanium", 2), it("minecraft:raw_iron")], time=40, ausentes=J)
receita("oritech_grinder/cobalto", "oritech:grinder", ["oritech", "modernfoundry"], ingredients=[T("c:ores/cobalt")],
        results=[it("modernfoundry:raw_cobalt", 2), it("minecraft:gold_nugget", 3)], time=40, ausentes=J)
oritech("litio", T("c:ores/lithium"), ["tfmg"], [it("tfmg:raw_lithium", 2)], [it("tfmg:crushed_raw_lithium")], J)
oritech("litio_bruto", T("c:raw_materials/lithium"), ["tfmg"],
        [it("tfmg:crushed_raw_lithium"), it("tfmg:lithium_nugget", 3)], [it("tfmg:nitrate_dust")], J)
oritech("torio", T("c:ores/thorium"), ["createnuclear"], [it("createnuclear:raw_thorium", 2)], [it("createnuclear:raw_uranium")], J)
oritech("torio_bruto", T("c:raw_materials/thorium"), ["createnuclear"],
        [it("createnuclear:thorium_dust"), it("createnuclear:thorium_nugget", 3)], [it("createnuclear:lead_nugget", 2)], J)
oritech("nitrato", T("c:ores/nitrate"), ["createnuclear"], [it("createnuclear:nitrate", 3)], [it("createnuclear:nitrate"), it("createnuclear:lead_nugget", 2)])
oritech("cinabrio_bruto", T("c:raw_materials/cinnabar"), ["thaumaturge"],
        [it("thaumaturge:quicksilver"), it("thaumaturge:nugget_quicksilver", 3)], [it("minecraft:redstone")])
oritech("zinco_bruto", T("c:raw_materials/zinc"), ["create"], [it("create:crushed_raw_zinc"), it("create:zinc_nugget", 3)], [], J)
for minerio, n in (("cerulean_crystal_ore", 3), ("deep_cerulean_crystal_ore", 4), ("velo_crystal_ore", 3)):
    oritech(f"cristal_{minerio}", {"item": f"planetary_expansion:{minerio}"}, ["planetary_expansion"],
            [it("planetary_expansion:cerulean_crystal", n + 1)], [it("planetary_expansion:cerulean_crystal")])

# Oritech generators burn the fuels of the other tech mods. Seconds of burn per 100 mB, on Oritech's own scale
# (its oil 20, heavy oil and naphtha 40, diesel 80, turbofuel 320; lava 120 in the lava generator).
for nome, fluido, tempo, mods in [
        ("petroleo_bruto", "#c:crude_oil", 20, []), ("oleo_pesado", "#c:heavy_oil", 40, ["tfmg"]),
        ("gasolina", "#c:gasoline", 100, []), ("querosene", "#c:kerosene", 120, ["tfmg"]), ("glp", "#c:lpg", 60, ["tfmg"]),
        ("butano", "tfmg:butane", 50, ["tfmg"]), ("propano", "tfmg:propane", 50, ["tfmg"]),
        ("creosoto", "#c:creosote", 30, ["tfmg"]), ("hidrogenio", "tfmg:hydrogen", 60, ["tfmg"]),
        ("etanol", "#c:ethanol", 50, ["createdieselgenerators"]), ("biodiesel", "#c:biodiesel", 80, ["createdieselgenerators"]),
        ("bioetanol", "createaddition:bioethanol", 60, ["createaddition"]), ("oleo_vegetal", "#c:plantoil", 20, []),
        ("terebintina", "createpropulsion:turpentine", 40, ["createpropulsion"]), ("metano", "planetary_expansion:methane", 40, ["planetary_expansion"])]:
    entrada = {"amount": 100, "fluid": fluido}
    receita(f"oritech_combustivel/{nome}", "oritech:fuel_generator", ["oritech", *mods], fluidInput=entrada, ingredients=[], results=[], time=tempo)
for nome, fluido, tempo, mod in (("sangue_flamejante", "#modernfoundry:blazing_blood", 240, "modernfoundry"),
                                 ("lava_acelerada", "create_thaumaturgy:quickened_lava", 160, "create_thaumaturgy")):
    receita(f"oritech_lava/{nome}", "oritech:lava_generator", ["oritech", mod], fluidInput={"amount": 100, "fluid": fluido},
            ingredients=[], results=[], time=tempo)

# Luck modifier: cheaper, and up to level 8 (Fortune VIII / Looting VIII, the limits of Apothic Enchanting)
FERRAMENTAS_SORTE = [{"tag": "modernfoundry:modifiable/melee/weapon"}, {"tag": "modernfoundry:modifiable/harvest"},
                     {"tag": "modernfoundry:modifiable/ranged/launcher"}]
for nivel, entradas in enumerate([
        [T("c:ingots/copper"), {"ingredient": [{"item": "minecraft:cornflower"}, {"item": "minecraft:blue_orchid"}]}, T("c:ingots/copper"), T("c:gems/lapis"), T("c:gems/lapis")],
        [T("c:ingots/gold"), {"item": "minecraft:golden_carrot"}, T("c:ingots/gold"), T("c:storage_blocks/lapis"), T("c:storage_blocks/lapis")],
        [T("c:ingots/rose_gold"), {"item": "minecraft:rabbit_foot"}, T("c:ingots/rose_gold"), T("c:gems/emerald"), T("c:storage_blocks/lapis")],
        [T("c:storage_blocks/gold"), {"item": "minecraft:rabbit_foot"}, T("c:storage_blocks/gold"), T("c:gems/diamond"), T("c:gems/emerald")],
        [T("c:storage_blocks/rose_gold"), {"item": "minecraft:rabbit_foot"}, T("c:storage_blocks/rose_gold"), T("c:gems/diamond"), T("c:storage_blocks/emerald")],
        [T("c:storage_blocks/diamond"), {"item": "minecraft:rabbit_foot"}, T("c:storage_blocks/diamond"), T("c:storage_blocks/emerald"), T("c:storage_blocks/emerald")],
        [T("c:ingots/netherite"), {"item": "minecraft:rabbit_foot"}, T("c:ingots/netherite"), T("c:storage_blocks/emerald"), {"item": "minecraft:totem_of_undying"}],
        [T("c:nether_stars"), {"item": "minecraft:rabbit_foot"}, T("c:ingots/netherite"), T("c:storage_blocks/diamond"), T("c:storage_blocks/emerald")]], 1):
    r = {"type": "modernfoundry:modifier", "id": f"modernfoundry:tools/modifiers/ability/luck_level_{nivel}", "allow_crystal": nivel == 1,
         "inputs": entradas, "level": nivel, "result": "modernfoundry:luck", "tools": FERRAMENTAS_SORTE}
    if nivel == 1:
        r["slots"] = {"abilities": 1}
    grava(f"data/modernfoundry/recipe/tools/modifiers/ability/luck_level_{nivel}.json", r)
grava("data/modernfoundry/tinkering/modifiers/luck.json", {
    "level_display": {"type": "modernfoundry:unique", "first_unique": False, "unique_until": 8}, "modules": [
        {"type": "modernfoundry:constant_enchantment", "level": 1, "name": "minecraft:fortune", "tool": {"type": "hilt:tag", "tag": "modernfoundry:modifiable/harvest"}},
        {"type": "modernfoundry:armor_harvest_enchantment", "level": 1, "name": "minecraft:fortune", "slots": ["feet", "legs", "chest", "head"],
         "tool": {"type": "hilt:tag", "tag": "modernfoundry:modifiable/armor/worn"}},
        {"type": "modernfoundry:weapon_looting", "level": 1, "tool": {"type": "hilt:or", "predicates": [
            {"type": "hilt:set", "items": ["minecraft:air"]}, {"type": "hilt:tag", "tag": "modernfoundry:modifiable/melee"}]}},
        {"type": "modernfoundry:armor_looting", "level": 1, "slots": ["feet", "legs", "chest", "head"], "tool": {"type": "hilt:tag", "tag": "modernfoundry:modifiable/armor/worn"}},
        {"type": "modernfoundry:stat_boost", "each_level": 1.0, "operation": "add", "stat": "modernfoundry:sea_luck"},
        {"type": "modernfoundry:attribute", "attribute": "minecraft:generic.luck", "each_level": 1.0, "operation": "addition",
         "slots": ["mainhand", "offhand", "feet", "legs", "chest", "head"], "tool": {"type": "hilt:tag", "tag": "modernfoundry:modifiable/armor/worn"}}]})
LANG_MATERIAIS.update({"modifier.modernfoundry.luck.4": "Fortunate", "modifier.modernfoundry.luck.5": "Blessed by Fortune",
                       "modifier.modernfoundry.luck.6": "Charmed", "modifier.modernfoundry.luck.7": "Fortune's Favorite",
                       "modifier.modernfoundry.luck.8": "Jackpot"})
grava("assets/modernfoundry/lang/pt_br.json", {"modifier.modernfoundry.luck.4": "Afortunado", "modifier.modernfoundry.luck.5": "Abençoado pela Sorte",
                                               "modifier.modernfoundry.luck.6": "Pé-Quente", "modifier.modernfoundry.luck.7": "Favorito da Sorte",
                                               "modifier.modernfoundry.luck.8": "Bilhete Premiado"})

# Modifiers that mirror a vanilla enchantment go as high as Apothic Enchanting takes that enchantment (its default
# config). Same recipe as Modern Foundry's, only the level cap changes. Each level still costs its slot and materials.
# Sweeping Edge stays at 4: at 100% the sweep already deals the full hit (SweepWeaponAttack), more levels do nothing.
NIVEL_APOTHIC = {  # recipe in Modern Foundry -> new max level (Apothic enchantment it mirrors)
    "sharpness_from_block": 9, "sharpness_from_shard": 9,        # sharpness 9
    "smite": 10, "bane_of_sssss": 10,                            # smite, bane of arthropods 10
    "antiaquatic": 10, "killager": 10, "killager_from_block": 10, "killager_from_dust": 10, "cooling": 10,  # impaling 10 and the same damage-vs-mob family
    "haste_from_block": 9, "haste_from_dust": 9,                 # efficiency 9
    "reinforced": 8,                                             # unbreaking 8 (5% more per level past 5: 90% at 8)
    "knockback": 5, "punch": 5, "thorns": 5, "quick_charge": 5,  # knockback, punch, thorns, quick charge 5
    "power": 9,                                                  # power 9
    "impaling": 8,                                               # arrows pass through: piercing 8
    "pierce": 8,                                                 # ignores armor: breach 8
    "lure": 8,                                                   # lure 8
    "depth_strider": 7, "respiration": 7, "soulspeed": 7,        # depth strider, respiration, soul speed 7
    "sweeping_edge": 4,
}
# Defense modifiers stop where Apothic Enchanting stops the enchantment they mirror (protection 8, fire/blast 9,
# projectile 11), and their points are scaled to Apothic's protection formula: 2.5% per point instead of vanilla's 4%
# (Tinkers armor uses its own formula, so Apothic's config never reached it). Defenses without an enchantment stop at 8.
DEFESA_NIVEL = {"melee_protection": 8, "magic_protection": 8, "fire_protection": 9, "blast_protection": 9,
                "projectile_protection": 11, "dragonborn": 8, "shulking": 8, "turtle_shell": 8, "revitalizing": 5}
ESCALA_PROTECAO = 2.5 / 4
# Every upgrade and defense modifier takes its slot at level 1 only; the levels after it cost materials only. Each
# recipe becomes two: level 1 with the slot, and levels 2+ (the "_more" recipe) without it. Removing a modifier
# gives the slot back only when its last level goes.
# REEMBOLSO: modifiers that used to cost a slot per level, so Java can refund tools made before this change.
REEMBOLSO = {}
PREFIXO_RECEITA = "data/modernfoundry/recipe/tools/modifiers/"
with zipfile.ZipFile(TINKERS_JAR) as jar:
    nomes = sorted(n for n in jar.namelist() if n.startswith(PREFIXO_RECEITA) and n.endswith(".json"))
    for caminho in nomes:
        rel = caminho[len(PREFIXO_RECEITA):]
        nome = rel.rsplit("/", 1)[-1][:-5]
        if rel.startswith("salvage/"):
            continue
        r = json.loads(jar.read(caminho))
        tipo_slot = next((t for t in ("upgrades", "defense") if t in (r.get("slots") or {})), None)
        if r["type"] not in ("modernfoundry:modifier", "modernfoundry:incremental_modifier") or not tipo_slot:
            continue
        nivel = r.get("level")
        if isinstance(nivel, int):
            if nivel > 1:
                del r["slots"]
                grava(caminho, r)
            continue
        nivel = dict(nivel or {})
        if rel.startswith("upgrade/") and nome in NIVEL_APOTHIC:
            assert nivel["max"] < NIVEL_APOTHIC[nome] or nome == "sweeping_edge", (nome, nivel)
            nivel["max"] = NIVEL_APOTHIC[nome]
        if rel.startswith("defense/") and nome in DEFESA_NIVEL:
            nivel["max"] = DEFESA_NIVEL[nome]
        if nome == "experienced":  # every armor piece, so armor earns tool experience faster too
            r["tools"] = [t for t in r["tools"] if not t.get("tag", "").startswith("modernfoundry:modifiable/armor")] + [
                {"tag": "modernfoundry:modifiable/armor"}]
        if nome == "hydraulic_from_shard":
            # the port asks for c:gems/prismarine, which on NeoForge is the crystals: Cooling's item, not the shard
            r["input"] = {"item": "minecraft:prismarine_shard"}
        minimo, maximo = nivel.get("min", 1), nivel.get("max")
        if maximo is None:  # no level cap (Item Frame, Minimap, Shield Strap, Tank): each level is capacity and keeps its slot
            continue
        if minimo > 1 or maximo == 1:
            if minimo > 1:
                del r["slots"]
            r["level"] = nivel
            grava(caminho, r)
            continue
        REEMBOLSO[r["result"]] = tipo_slot
        grava(caminho, {**r, "level": {"max": 1}})
        mais = {k: v for k, v in r.items() if k != "slots"}
        mais.update(id=r["id"] + "_more", allow_crystal=False, level={"min": 2, **({"max": maximo} if maximo else {})})
        grava(caminho[:-5] + "_more.json", mais)
    for caminho in nomes:
        if not caminho[len(PREFIXO_RECEITA):].startswith("salvage/"):
            continue
        r = json.loads(jar.read(caminho))
        if r.get("modifier") in REEMBOLSO and "level" not in r:
            r["level"] = {"max": 1}
            grava(caminho, r)
    for nome in DEFESA_NIVEL:
        d = json.loads(jar.read(f"data/modernfoundry/tinkering/modifiers/{nome}.json"))
        for m in d["modules"]:
            if m["type"] == "modernfoundry:protection":
                for campo in ("each_level", "flat"):
                    if campo in m:
                        m[campo] = round(m[campo] * ESCALA_PROTECAO, 4)
        grava(f"data/modernfoundry/tinkering/modifiers/{nome}.json", d)
# Tinkers books. Materials up to tier 3 are listed by tier on their own (Materials and You, Puny and Mighty Smelting);
# tier 4 only shows in Fantastic Foundry through this tag, so ours were missing. Plus pages for the electric heaters
# and for the metals this pack adds to the smeltery.
grava("data/modernfoundry/tinkering/tags/materials/book/blazing_blood.json", {"replace": False, "values": [
    {"id": f"modernfoundry:{m}", "required": False} for m in ("titanium_alloy", "adamant", "duratium", "nethersteel", "pyrium", "void_metal", "prometheum")]})
METAIS_EXTRA = "Cast Iron, Nickel, Titanium, Thaumium, Biosteel, Energite, Mithril, Titanium Alloy, Adamant, Duratium, Nethersteel, Pyrium, Void Metal and Prometheum"
PAGINAS = {
    "mighty_smelting": ("smeltery", "seared_tanks", "caminhos:electric_heater", "electric_heater", "metals"),
    "fantastic_foundry": ("foundry", "scorched_tanks", "caminhos:scorched_electric_heater", "electric_heater", "metals"),
}
TEXTOS = {
    "en_us": {"heater": ("Electric Heater", ["A tank block of the structure that turns Forge Energy into heat. How hot depends on the coil inside it, which is never used up: a Heating Coil gives 1000 degrees, a Blazing Heating Coil 1500, enough for every alloy.",
                                              "Right-click it with a coil to put it in; sneak with an empty hand to take it out. Power it with any FE cable. It counts as one of the tanks of the structure."]),
              "metals": ("Metals of This World", ["Besides the usual metals, the smeltery melts and casts " + METAIS_EXTRA + ", from Oritech, Create addons, Iron's Spells and Thaumaturge.",
                                                  "Their ores and raw ores melt too. Every one of them is a tool and armor material: see the Encyclopedia and the quest book (Tinkers' Material Rankings)."])},
    "pt_br": {"heater": ("Aquecedor Elétrico", ["Um bloco de tanque da estrutura que transforma energia (FE) em calor. A temperatura depende da bobina dentro dele, que nunca é gasta: a Bobina de Aquecimento dá 1000 graus, a Ardente 1500, o bastante para todas as ligas.",
                                                 "Clique com a bobina para colocá-la; agachado e de mão vazia, para tirar. Ligue em qualquer cabo de FE. Ele conta como um dos tanques da estrutura."]),
              "metals": ("Metais deste Mundo", ["Além dos metais de sempre, a fundição derrete e molda " + METAIS_EXTRA.replace(" and ", " e ") + ", do Oritech, dos addons do Create, do Iron's Spells e do Thaumaturge.",
                                                "Os minérios e minérios brutos deles também derretem. Todos são materiais de ferramenta e armadura: veja a Encyclopedia e o livro de quests."])},
}
with zipfile.ZipFile(TINKERS_JAR) as jar:
    for livro, (secao, depois, item, pagina_aq, pagina_metais) in PAGINAS.items():
        caminho = f"assets/modernfoundry/book/{livro}/sections/{secao}.json"
        paginas = json.loads(jar.read(caminho))
        i = next(n for n, p in enumerate(paginas) if p["name"] == depois) + 1
        paginas[i:i] = [{"name": pagina_aq, "type": "hilt:showcase", "data": f"{secao}/caminhos_{pagina_aq}.json"},
                        {"name": pagina_metais, "type": "hilt:text", "data": f"{secao}/caminhos_{pagina_metais}.json"}]
        grava(caminho, paginas)
        for idioma, t in TEXTOS.items():
            titulo, linhas = t["heater"]
            grava(f"assets/modernfoundry/book/{livro}/{idioma}/{secao}/caminhos_{pagina_aq}.json",
                  {"title": titulo, "item": {"item": item}, "text": [{"text": x, "paragraph": True} for x in linhas]})
            titulo, linhas = t["metals"]
            grava(f"assets/modernfoundry/book/{livro}/{idioma}/{secao}/caminhos_{pagina_metais}.json",
                  {"title": titulo, "text": [{"text": x, "paragraph": True} for x in linhas]})
grava("caminhos_reembolso_slots.json", REEMBOLSO)
grava("assets/modernfoundry/lang/en_us.json", LANG_MATERIAIS)

# Mobs never drop a whole ore, raw ore, ingot or gem: caminhos.Drops turns each one into 1-3 nuggets of the same material
# (spawner farms are a side source, not the main one). Diamond and emerald get nuggets for it: 9 make a gem, and a nugget
# melts into a ninth of a gem, rounded down (Modern Foundry: 100 mB per gem).
grava("data/caminhos/loot_modifiers/mob_nuggets.json", {"type": "caminhos:mob_nuggets", "conditions": [], "min": 1, "max": 3})
grava("data/c/tags/item/nuggets.json", {"replace": False, "values": ["#c:nuggets/diamond", "#c:nuggets/emerald"]})
for gema, temperatura, tempo, en, pt in (("diamond", 1450, 26, "Diamond Nugget", "Pepita de Diamante"),
                                         ("emerald", 934, 21, "Emerald Nugget", "Pepita de Esmeralda")):
    grava(f"data/c/tags/item/nuggets/{gema}.json", {"values": [f"caminhos:{gema}_nugget"]})
    grava(f"data/caminhos/recipe/pepitas/{gema}_from_nuggets.json", {"type": "minecraft:crafting_shaped", "category": "misc",
          "pattern": ["###", "###", "###"], "key": {"#": {"tag": f"c:nuggets/{gema}"}}, "result": {"id": f"minecraft:{gema}", "count": 1}})
    grava(f"data/caminhos/recipe/pepitas/{gema}_nugget.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
          "ingredients": [{"tag": f"c:gems/{gema}"}], "result": {"id": f"caminhos:{gema}_nugget", "count": 9}})
    grava(f"data/modernfoundry/recipe/smeltery/melting/{gema}/caminhos_nugget.json", {
        "type": "modernfoundry:melting", "id": f"modernfoundry:smeltery/melting/{gema}/caminhos_nugget",
        "neoforge:conditions": cond("modernfoundry"), "ingredient": {"tag": f"c:nuggets/{gema}"},
        "result": {"amount": 11, "fluid": f"modernfoundry:molten_{gema}"}, "temperature": temperatura, "time": tempo})
    grava(f"assets/caminhos/models/item/{gema}_nugget.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"caminhos:item/{gema}_nugget"}})
    for idioma, nome in (("en_us", en), ("pt_br", pt)):
        arquivo = os.path.join(R, f"assets/caminhos/lang/{idioma}.json")
        atual = json.load(open(arquivo)); atual[f"item.caminhos.{gema}_nugget"] = nome; grava(f"assets/caminhos/lang/{idioma}.json", atual)

# ---------------- Ore processing across mods (1.1.0). JAOPCA gives every metal of the pack Oritech's full chain (grinder:
# raw ore -> 1 clump + 3 small clumps; centrifuge: clump -> 1 gem dry, 2 with water, 3 with sulfuric acid; atomic forge:
# gem -> 2 dusts) and Create's crushed ores. Nothing is a dead end: every step smelts or melts, and each machine added
# multiplies what the player already gets. Per raw ore: furnace 1; grinder 1.33; Thaumaturge cluster 2; centrifuge with
# acid 4; atomic forge 8; Create's crushing wheels before the grinder x1.25 (crushed ore -> 1 clump + 6 small clumps);
# refinery (sheol fire) 2 clumps -> 12; a cluster crushes into 2.5 crushed ores -> 2.5 x 1.67 x 3 x 2 = 25 at the top.
# Oritech already counts Create's crushed ores as clumps in the centrifuge.
# JAOPCA's refinery gives 3 clumps per raw ore where Oritech's own gives 2: the pack's config/jaopca/main.toml turns it off
# and here it comes back with Oritech's numbers.
GRINDER = {"iron": [("oritech:iron_clump", 1), ("oritech:small_iron_clump", 3), ("oritech:small_nickel_clump", 3)],
           "copper": [("oritech:copper_clump", 1), ("oritech:small_copper_clump", 3), ("oritech:small_gold_clump", 3)],
           "gold": [("oritech:gold_clump", 1), ("oritech:small_gold_clump", 3), ("oritech:small_copper_clump", 3)],
           "nickel": [("oritech:nickel_clump", 1), ("oritech:small_nickel_clump", 3), ("oritech:small_platinum_clump", 2)],
           "platinum": [("oritech:platinum_clump", 1), ("oritech:small_platinum_clump", 3), ("oritech:fluxite", 1)]}
JAOPCA_GRINDER = {"zinc": [], "lead": [], "lithium": [], "mithril": [], "thorium": [],
                  "titanium": [("oritech:small_iron_clump", 3)], "cobalt": [("oritech:small_gold_clump", 3)]}
for metal, extra in JAOPCA_GRINDER.items():
    GRINDER[metal] = [(f"jaopca:oritech_clumps.{metal}", 1), (f"jaopca:oritech_small_clumps.{metal}", 3)] + extra
for metal, saidas in GRINDER.items():
    mods = ["oritech", "create"] + (["jaopca"] if metal in JAOPCA_GRINDER else [])
    if metal != "thorium":  # thorium has no crushed ore (Create Nuclear crushes it into dust)
        triturado = [(i, 6 if k == 1 else n) for k, (i, n) in enumerate(saidas)]  # 1 clump + 6 small: Create first is worth +25%
        receita(f"oritech_grinder/crushed_{metal}", "oritech:grinder", mods,
                ingredients=[{"tag": f"create:crushed_raw_materials/{metal}"}], results=[it(i, n) for i, n in triturado], time=40)
    if metal in JAOPCA_GRINDER:
        receita(f"oritech_refinery/raw_{metal}", "oritech:refinery", ["oritech", "jaopca"],
                fluidInput={"amount": 250, "fluid": "oritech:still_sheol_fire"}, fluidOutputs=[{"amount": 100, "fluid": "minecraft:lava"}],
                ingredients=[{"tag": f"c:raw_materials/{metal}"}], results=[it(saidas[0][0], 2)], time=80)
# Cosmonautics and TFMG have crushed titanium and lithium but leave them out of Create's tag, so JAOPCA made copies of
# its own (turned off in the pack's config/jaopca/modules/create.toml): the tag makes theirs the crushed ore of the metal.
for metal, item in (("titanium", "rocketnautics:crushed_raw_titanium"), ("lithium", "tfmg:crushed_raw_lithium")):
    grava(f"data/create/tags/item/crushed_raw_materials/{metal}.json", {"replace": False, "values": [{"id": item, "required": False}]})
# Modern Foundry melts each step of the chain at what it holds before the machines multiply it: a clump or crushed ore
# like a raw ore (ore rate), a gem or a dust like an ingot. (temperature, ingot melting time) of each metal.
FUSAO = {"iron": (800, 60), "copper": (500, 50), "gold": (700, 57), "nickel": (950, 65), "platinum": (970, 65), "zinc": (420, 47),
         "lead": (330, 43), "cobalt": (950, 65), "titanium": (1000, 54), "lithium": (400, 54), "mithril": (950, 54)}
for metal, (temp, tempo) in FUSAO.items():
    partes = [("oritech_clump", "modernfoundry:ore_melting", f"oritech:clumps/{metal}", 90, tempo * 3 // 2),
              ("oritech_small_clump", "modernfoundry:ore_melting", f"oritech:small_clumps/{metal}", 10, tempo // 3),
              ("oritech_gem", "modernfoundry:melting", f"oritech:gems/{metal}", 90, tempo)]
    if metal in ("titanium", "lithium", "mithril"):  # Modern Foundry melts the dusts of its own metals already
        partes.append(("dust", "modernfoundry:melting", f"c:dusts/{metal}", 90, tempo * 3 // 4))
    if metal in ("cobalt", "mithril"):  # crushed ores JAOPCA adds (Modern Foundry only knows Create's own by item)
        partes.append(("crushed_jaopca", "modernfoundry:ore_melting", f"create:crushed_raw_materials/{metal}", 90, tempo * 3 // 2))
    for parte, tipo, tag, qtd, t in partes:
        r = {"type": tipo, "id": f"modernfoundry:smeltery/melting/metal/{metal}/{parte}",
             "neoforge:conditions": [{"type": "hilt:tag_filled", "tag": tag}],  # (hilt:tag_filled only reads item tags)
             "ingredient": {"tag": tag}, "result": {"amount": qtd, "tag": f"c:molten_{metal}"}, "temperature": temp, "time": t}
        if tipo == "modernfoundry:ore_melting":
            r["rate"] = "metal"
        grava(f"data/modernfoundry/recipe/smeltery/melting/metal/{metal}/{parte}.json", r)

# Resource nodes for the metals Oritech has none of (blocks: caminhos.Nodes), placed by Oritech's own resource_node feature
# like its nodes: a node patch on the bedrock with a boulder of the ores above it. The Deep Drill mines the raw ore
# Almost Unified keeps for each metal.
NOS = {"zinc": ("create:raw_zinc", "create:deepslate_zinc_ore", "Zinc", "Zinco"),
       "lead": ("createnuclear:raw_lead", "createnuclear:deepslate_lead_ore", "Lead", "Chumbo"),
       "titanium": ("rocketnautics:raw_titanium", "rocketnautics:deepslate_titanium_ore", "Titanium", "Titânio"),
       "lithium": ("tfmg:raw_lithium", "tfmg:deepslate_lithium_ore", "Lithium", "Lítio"),
       "thorium": ("createnuclear:raw_thorium", "createnuclear:deepslate_thorium_ore", "Thorium", "Tório"),
       "mithril": ("irons_spellbooks:raw_mithril", "irons_spellbooks:deepslate_mithril_ore", "Mithril", "Mithril"),
       "cobalt": ("modernfoundry:raw_cobalt", "modernfoundry:cobalt_ore", "Cobalt", "Cobalto"),
       "cinnabar": ("thaumaturge:raw_cinnabar", "thaumaturge:deepslate_ore_cinnabar", "Cinnabar", "Cinábrio"),
       "quartz": ("minecraft:quartz", "minecraft:nether_quartz_ore", "Quartz", "Quartzo"),
       "ancient_debris": ("minecraft:ancient_debris", "minecraft:ancient_debris", "Ancient Debris", "Detritos Ancestrais")}
grava("data/oritech/tags/block/resource_nodes.json", {"replace": False, "values": [f"caminhos:resource_node_{m}" for m in NOS]})
LANG_NOS = {"en_us": {}, "pt_br": {}}
for metal, (bruto, minerio, en, pt) in NOS.items():
    receita(f"deep_drill/{metal}", "oritech:deep_drill", ["oritech", bruto.split(":")[0]],
            ingredients=[{"item": f"caminhos:resource_node_{metal}"}], results=[it(bruto)], time=4 if metal == "ancient_debris" else 1)
    grava(f"assets/caminhos/blockstates/resource_node_{metal}.json", {"variants": {"": {"model": f"caminhos:block/resource_node_{metal}"}}})
    grava(f"assets/caminhos/models/block/resource_node_{metal}.json", {"parent": "minecraft:block/cube_all",
          "textures": {"all": f"caminhos:block/resource_node_{metal}"}})
    grava(f"assets/caminhos/models/item/resource_node_{metal}.json", {"parent": f"caminhos:block/resource_node_{metal}"})
    LANG_NOS["en_us"][f"block.caminhos.resource_node_{metal}"] = f"{en} Resource Node"
    LANG_NOS["pt_br"][f"block.caminhos.resource_node_{metal}"] = f"Nó de Recurso de {pt}"
for idioma, extra in LANG_NOS.items():
    arquivo = os.path.join(R, f"assets/caminhos/lang/{idioma}.json")
    atual = json.load(open(arquivo)); atual.update(extra); grava(f"assets/caminhos/lang/{idioma}.json", atual)
def no(nome, nos, rochas, recheio, chance_no, sobreposto, colocacao, biomas, recheio_por=3):
    """nos: metals of ours or full block ids, repeated by weight; rochas: ore blocks of the boulder, repeated by weight
    and mixed with recheio_por filler blocks per ore"""
    bloco_no = lambda m: m if ":" in m else f"caminhos:resource_node_{m}"
    bloco_rocha = lambda m: m if ":" in m else NOS[m][1]
    grava(f"data/caminhos/worldgen/configured_feature/{nome}.json", {"neoforge:conditions": cond("oritech"), "type": "oritech:resource_node", "config": {
        "nodeSize": 6, "nodeOreChance": chance_no, "boulderRadius": 3, "nodeOres": [bloco_no(m) for m in nos],
        "boulderOres": [bloco_rocha(m) for m in rochas] + [recheio] * recheio_por * len(rochas), "overlayBlock": sobreposto, "overlayHeight": 5}})
    grava(f"data/caminhos/worldgen/placed_feature/{nome}.json", {"neoforge:conditions": cond("oritech"), "feature": f"caminhos:{nome}", "placement": colocacao})
    grava(f"data/caminhos/neoforge/biome_modifier/{nome}.json", {"neoforge:conditions": cond("oritech"),
          "type": "neoforge:add_features", "biomes": biomas, "features": f"caminhos:{nome}", "step": "top_layer_modification"})
SUPERFICIE = [{"type": "minecraft:in_square"}, {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"}]
# Groups of ores that belong together, each node's share of a group following how rare the ore is, and the rarer the
# group, the rarer its nodes and the fewer node blocks hold ore. Overworld (oil over the node, like Oritech's; Oritech's own
# groups are 1 in 380 and 1 in 500 chunks): base metals zinc 3 : lead 2 (they occur together in nature), light metals
# lithium 2 : titanium 1, nuclear fuels thorium 2 : Oritech's uranium 1, arcane cinnabar 2 : mithril 1.
OW = lambda raridade: [{"type": "minecraft:rarity_filter", "chance": raridade}] + SUPERFICIE
no("resource_node_base_metals", ["zinc"] * 3 + ["lead"] * 2, ["zinc"] * 3 + ["lead"] * 2, "minecraft:deepslate", 0.3,
   "oritech:still_oil_block", OW(380), "#minecraft:is_overworld")
no("resource_node_light_metals", ["lithium"] * 2 + ["titanium"], ["lithium"] * 2 + ["titanium"], "minecraft:deepslate", 0.25,
   "oritech:still_oil_block", OW(450), "#minecraft:is_overworld")
no("resource_node_nuclear", ["thorium"] * 2 + ["oritech:resource_node_uranium"],
   ["thorium"] * 2 + ["createnuclear:deepslate_uranium_ore"], "minecraft:deepslate", 0.2,
   "oritech:still_oil_block", OW(500), "#minecraft:is_overworld")
no("resource_node_arcane", ["cinnabar"] * 2 + ["mithril"], ["cinnabar"] * 2 + ["mithril"], "minecraft:deepslate", 0.2,
   "oritech:still_oil_block", OW(600), "#minecraft:is_overworld")
# Nether: the feature walks down from its start to the first bedrock and draws the boulder at its start, so it starts on a
# floor inside the Nether (from a point in the air between y 32 and 100, straight down to the first solid block; starts in
# rock or over lava place nothing), not on top of the bedrock roof. Nodes lie on the bedrock floor under magma blocks:
# quartz 4 : Oritech's gold 3 : cobalt 2 under a blackstone boulder (nether quartz ore, gilded blackstone, cobalt ore in
# blackstone), and, very rarely, ancient debris alone under a basalt boulder with a few debris in it. Only about 1 start in
# 5 finds a floor (the rest are in rock or over the lava seas), so 1 in 12 and 1 in 300 starts are about 1 node in 60
# and 1 in 1500 chunks.
NETHER = lambda raridade: [{"type": "minecraft:rarity_filter", "chance": raridade}, {"type": "minecraft:in_square"},
    {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": 32}, "max_inclusive": {"absolute": 100}}},
    {"type": "minecraft:environment_scan", "direction_of_search": "down", "max_steps": 32, "target_condition": {"type": "minecraft:solid"},
     "allowed_search_condition": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}},
    {"type": "minecraft:random_offset", "xz_spread": 0, "y_spread": 1}]
no("resource_node_nether", ["quartz"] * 4 + ["oritech:resource_node_gold"] * 3 + ["cobalt"] * 2,
   ["minecraft:nether_quartz_ore"] * 4 + ["minecraft:gilded_blackstone"] * 3 + ["caminhos:blackstone_cobalt_ore"] * 2,
   "minecraft:blackstone", 0.3, "minecraft:magma_block", NETHER(12), "#minecraft:is_nether")
no("resource_node_ancient_debris", ["ancient_debris"], ["minecraft:ancient_debris"], "minecraft:basalt", 0.1,
   "minecraft:magma_block", NETHER(300), "#minecraft:is_nether", recheio_por=15)

# Thaumaturge's clusters as a step of their own (crucible: a raw ore and 10 essentia -> 1 cluster, which smelts into 2
# ingots). A cluster crushes into 2.5 crushed ores on average (a raw ore: 1) and goes in the grinder as 2 raw ores, so
# exploring Thaumaturge pays in any setup: crucible -> crushing -> grinder -> acid centrifuge -> atomic forge is
# 2.5 x 1.67 x 3 x 2 = 25 ingots per raw ore. Create: Thaumaturgy's own cluster crushing (2 crushed, 7 metals) is turned
# off in the pack's config; JAOPCA makes the clusters Thaumaturge lacks (not lead and zinc, which have theirs).
# metal: (native cluster or None, crushed ore it crushes into, ingot)
CLUSTERS = {"iron": ("thaumaturge:cluster_iron", "create:crushed_raw_iron", "minecraft:iron_ingot"),
            "copper": ("thaumaturge:cluster_copper", "create:crushed_raw_copper", "minecraft:copper_ingot"),
            "gold": ("thaumaturge:cluster_gold", "create:crushed_raw_gold", "minecraft:gold_ingot"),
            "lead": ("thaumaturge:cluster_lead", "create:crushed_raw_lead", "createnuclear:lead_ingot"),
            "zinc": ("create_thaumaturgy:cluster_zinc", "create:crushed_raw_zinc", "create:zinc_ingot"),
            "nickel": (None, "create:crushed_raw_nickel", "oritech:nickel_ingot"),
            "platinum": (None, "create:crushed_raw_platinum", "oritech:platinum_ingot"),
            "titanium": (None, "rocketnautics:crushed_raw_titanium", "rocketnautics:titanium_ingot"),
            "lithium": (None, "tfmg:crushed_raw_lithium", "tfmg:lithium_ingot"),
            "cobalt": (None, "jaopca:create_crushed.cobalt", "modernfoundry:cobalt_ingot"),
            "thorium": (None, "createnuclear:thorium_dust", "createnuclear:thorium_ingot"),  # no crushed thorium: its dust
            "mithril": (None, "jaopca:create_crushed.mithril", "irons_spellbooks:mithril_ingot")}
for metal, (nativo, triturado, lingote) in CLUSTERS.items():
    tag = f"thaumaturge:clusters/{metal}"
    if nativo:
        grava(f"data/thaumaturge/tags/item/clusters/{metal}.json", {"replace": False, "values": [{"id": nativo, "required": False}]})
    cond_cluster = [{"type": "hilt:tag_filled", "tag": tag}]
    grava(f"data/caminhos/recipe/cluster/crushing_{metal}.json", {"neoforge:conditions": cond("create", "thaumaturge") + cond_cluster,
          "type": "create:crushing", "ingredients": [{"tag": tag}], "processing_time": 400,
          "results": [{"id": triturado, "count": 2}, {"id": triturado, "chance": 0.5}]})
    clump, pequeno = GRINDER[metal][0][0], GRINDER[metal][1][0]
    grava(f"data/caminhos/recipe/cluster/grinder_{metal}.json", {"neoforge:conditions": cond("oritech", "thaumaturge") + cond_cluster,
          "type": "oritech:grinder", "ingredients": [{"tag": tag}], "results": [it(clump, 2), it(pequeno, 6)], "time": 60})
    if metal in FUSAO:  # Modern Foundry: a cluster is 2 ingots, as in the furnace
        temp, tempo = FUSAO[metal]
        grava(f"data/modernfoundry/recipe/smeltery/melting/metal/{metal}/thaumaturge_cluster.json", {
            "type": "modernfoundry:melting", "id": f"modernfoundry:smeltery/melting/metal/{metal}/thaumaturge_cluster",
            "neoforge:conditions": cond_cluster, "ingredient": {"tag": tag}, "result": {"amount": 180, "tag": f"c:molten_{metal}"},
            "temperature": temp, "time": tempo * 2})
    if metal in JAOPCA_GRINDER:  # Create's heated mixer: 2 gems -> 3 ingots, as Oritech has for its own metals
        receita(f"oritech_mixing/{metal}_gem", "create:mixing", ["create", "oritech", "jaopca", lingote.split(":")[0]], heat_requirement="heated",
                ingredients=[{"tag": f"oritech:gems/{metal}"}, {"tag": f"oritech:gems/{metal}"}], results=[it(lingote, 3)])
# Thaumaturge's lead cluster only comes from the ore and never smelts: from a raw ore too, and 2 ingots in a furnace
receita("cluster/crucible_lead", "thaumaturge:crucible", ["thaumaturge"], catalyst={"tag": "c:raw_materials/lead"},
        aspects=[{"amount": 5, "aspect": "thaumaturge:metallum"}, {"amount": 5, "aspect": "thaumaturge:ordo"}],
        research={"entry": "thaumaturge:metal_purification"}, result=it("thaumaturge:cluster_lead"))
for forno, tipo, tempo in (("smelting", "minecraft:smelting", 200), ("blasting", "minecraft:blasting", 100)):
    receita(f"cluster/lead_{forno}", tipo, ["thaumaturge", "createnuclear"], category="misc", cookingtime=tempo, experience=1.0,
            ingredient={"item": "thaumaturge:cluster_lead"}, result=it("createnuclear:lead_ingot", 2))
# Each step of the chain can be the last one: a clump smelts into an ingot (Oritech's only went to the centrifuge), so a
# player with just a grinder already gets 1.33 ingots per raw ore, and every machine added later multiplies that.
for metal, (_, _, lingote) in CLUSTERS.items():
    tag = f"oritech:clumps/{metal}"
    for forno, tipo, tempo in (("smelting", "minecraft:smelting", 200), ("blasting", "minecraft:blasting", 100)):
        grava(f"data/caminhos/recipe/clump/{metal}_{forno}.json", {"neoforge:conditions": cond("oritech", lingote.split(":")[0]) + [{"type": "hilt:tag_filled", "tag": tag}],
              "type": tipo, "category": "misc", "cookingtime": tempo, "experience": 0.7, "ingredient": {"tag": tag}, "result": it(lingote)})

# Cobalt ore in blackstone (caminhos.Nodes): the same tags and drops as Modern Foundry's cobalt ore, so every recipe that
# takes c:ores/cobalt (smeltery, JAOPCA's Oritech and Create chains, the Core's grinder, and Modern Foundry's blasting once
# Almost Unified turns its ingredient into the tag) takes it too. Its model
# draws Minecraft's own blackstone with Modern Foundry's cobalt specks on top (textures.py).
MINERIO = "caminhos:blackstone_cobalt_ore"
for tipo in ("block", "item"):
    for tag in ("ores/cobalt", "ore_rates/singular", "ores_in_ground/blackstone"):
        grava(f"data/c/tags/{tipo}/{tag}.json", {"replace": False, "values": [MINERIO]})
for tag in ("mineable/pickaxe", "needs_diamond_tool"):
    grava(f"data/minecraft/tags/block/{tag}.json", {"replace": False, "values": [MINERIO]})
grava("data/caminhos/loot_table/blocks/blackstone_cobalt_ore.json", {"type": "minecraft:block", "random_sequence": "caminhos:blocks/blackstone_cobalt_ore",
      "pools": [{"rolls": 1.0, "bonus_rolls": 0.0, "entries": [{"type": "minecraft:alternatives", "children": [
          {"type": "minecraft:item", "name": MINERIO, "conditions": [{"condition": "minecraft:match_tool",
           "predicate": {"enchantments": [{"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}]},
          {"type": "minecraft:item", "name": "modernfoundry:raw_cobalt", "functions": [
              {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"},
              {"function": "minecraft:explosion_decay"}]}]}]}]})
grava("assets/caminhos/blockstates/blackstone_cobalt_ore.json", {"variants": {"": {"model": "caminhos:block/blackstone_cobalt_ore"}}})
face = lambda tex: {d: {"texture": tex, "cullface": d} for d in ("down", "up", "north", "south", "west", "east")}
grava("assets/caminhos/models/block/blackstone_cobalt_ore.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
      "textures": {"particle": "minecraft:block/blackstone", "base": "minecraft:block/blackstone", "top": "minecraft:block/blackstone_top",
                   "overlay": "caminhos:block/blackstone_cobalt_ore_overlay"},
      "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {**face("#base"), "up": {"texture": "#top", "cullface": "up"}, "down": {"texture": "#top", "cullface": "down"}}},
                   {"from": [0, 0, 0], "to": [16, 16, 16], "faces": face("#overlay")}]})
grava("assets/caminhos/models/item/blackstone_cobalt_ore.json", {"parent": "caminhos:block/blackstone_cobalt_ore"})
for idioma, nome in (("en_us", "Blackstone Cobalt Ore"), ("pt_br", "Minério de Cobalto em Pedra-negra")):
    arquivo = os.path.join(R, f"assets/caminhos/lang/{idioma}.json")
    atual = json.load(open(arquivo)); atual["block.caminhos.blackstone_cobalt_ore"] = nome; grava(f"assets/caminhos/lang/{idioma}.json", atual)

# Create Ore Excavation veins for the metals it lacks, in the same groups as the Oritech nodes. Balance: the Deep Drill is
# the late-game source (rare nodes, about an ore a second); the drilling machine is the mid-game one, anywhere but slow:
# these veins are slower than its own iron (600 ticks), common groups 900 ticks and 256 stress, rare ones 1200 ticks and
# 512 stress and spread like its diamond veins. The pack also allows only 2 drilling machines per vein. The second ore of
# a group comes half the time. name: (vein of a group, [(output, chance)], ticks, stress, spacing, separation, biomes)
VEIOS = {
    "lead": ("Lead and Zinc", "Chumbo e Zinco", [("createnuclear:raw_lead", 1.0), ("create:raw_zinc", 0.5)], 900, 256, 128, 8, "minecraft:is_overworld"),
    "lithium": ("Lithium and Titanium", "Lítio e Titânio", [("tfmg:raw_lithium", 1.0), ("rocketnautics:raw_titanium", 0.5)], 900, 256, 160, 16, "minecraft:is_overworld"),
    "thorium": ("Thorium and Uranium", "Tório e Urânio", [("createnuclear:raw_thorium", 1.0), ("oritech:raw_uranium", 0.5)], 1200, 512, 256, 64, "minecraft:is_overworld"),
    "cinnabar": ("Cinnabar and Mithril", "Cinábrio e Mithril", [("thaumaturge:raw_cinnabar", 1.0), ("irons_spellbooks:raw_mithril", 0.5)], 1200, 512, 256, 64, "minecraft:is_overworld"),
    "cobalt": ("Cobalt and Quartz", "Cobalto e Quartzo", [("modernfoundry:raw_cobalt", 1.0), ("minecraft:quartz", 0.5)], 1200, 512, 256, 64, "minecraft:is_nether"),
}
LANG_VEIOS = {"en_us": {}, "pt_br": {}}
for i, (veio, (en, pt, saidas, ticks, stress, espaco, separacao, biomas)) in enumerate(VEIOS.items()):
    mods = sorted({"createoreexcavation"} | {s.split(":")[0] for s, _ in saidas} - {"minecraft"})
    receita(f"coe/vein_{veio}", "createoreexcavation:vein", mods, amountMultiplierMin=8.0, amountMultiplierMax=24.0,
            biomeWhitelist=biomas, finite="default", icon=it(saidas[0][0]),
            name=json.dumps({"translate": f"vein.caminhos.{veio}"}),
            placement={"salt": 731904417 + 104729 * i, "separation": separacao, "spacing": espaco}, priority=0)
    receita(f"coe/drilling_{veio}", "createoreexcavation:drilling", mods, drill={"tag": "createoreexcavation:drills"},
            output=[{"id": s} if c == 1.0 else {"id": s, "chance": c} for s, c in saidas], priority=0,
            stress=stress, ticks=ticks, veinId=f"caminhos:coe/vein_{veio}")
    LANG_VEIOS["en_us"][f"vein.caminhos.{veio}"] = en
    LANG_VEIOS["pt_br"][f"vein.caminhos.{veio}"] = pt
for idioma, extra in LANG_VEIOS.items():
    arquivo = os.path.join(R, f"assets/caminhos/lang/{idioma}.json")
    atual = json.load(open(arquivo)); atual.update(extra); grava(f"assets/caminhos/lang/{idioma}.json", atual)

# ---------------- Skybound Core: Create's precision mechanism meets Oritech's flux gate (the pack's rockets ask for it)
MEIO = "caminhos:incomplete_skybound_core"
def passo(peca): return {"type": "create:deploying", "ingredients": [{"item": MEIO}, {"item": peca}], "results": [{"id": MEIO}]}
receita("skybound_core", "create:sequenced_assembly", ["create", "oritech", "rocketnautics"],
        ingredient={"tag": "c:plates/titanium"}, loops=1, transitional_item={"id": MEIO},
        sequence=[passo("create:precision_mechanism"), passo("oritech:flux_gate"), passo("create:electron_tube"),
                  {"type": "create:pressing", "ingredients": [{"item": MEIO}], "results": [{"id": MEIO}]}],
        results=[{"id": "caminhos:skybound_core"}])
for nome, en, pt in (("skybound_core", "Skybound Core", "Núcleo Celeste"),
                     ("incomplete_skybound_core", "Incomplete Skybound Core", "Núcleo Celeste Incompleto")):
    grava(f"assets/caminhos/models/item/{nome}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"caminhos:item/{nome}"}})
    for idioma, texto in (("en_us", en), ("pt_br", pt)):
        arquivo = os.path.join(R, f"assets/caminhos/lang/{idioma}.json")
        atual = json.load(open(arquivo)); atual[f"item.caminhos.{nome}"] = texto; grava(f"assets/caminhos/lang/{idioma}.json", atual)
