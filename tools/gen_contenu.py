#!/usr/bin/env python3
"""Ressources des titans, briques, lampes et objets (textures de remplacement, recettes, butin, textes).
Usage : python tools/gen_contenu.py  (Pillow requis). Appelé aussi à la fin de gen_assets.py."""
import json, os, random
from PIL import Image, ImageDraw

NS = "spacecraft_planets"
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
A, D = f"assets/{NS}", f"data/{NS}"

def path(p):
    p = os.path.join(ROOT, p)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    return p

def w(p, data):
    with open(path(p), "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)

def shade(c, k): return tuple(max(0, min(255, int(v * k))) for v in c) + (255,)

def texture(kind, name, color):
    p = path(f"{A}/textures/{kind}/{name}.png")
    if os.path.exists(p):
        return  # ne jamais écraser une texture personnalisée
    rnd = random.Random(name)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    if name.endswith("_bricks"):
        for y in range(16):
            for x in range(16):
                edge = y % 4 == 3 or (x + (y // 4) * 4) % 8 == 7
                img.putpixel((x, y), shade(color, 0.6 if edge else rnd.uniform(0.9, 1.1)))
    elif name.endswith("_lamp"):
        for y in range(16):
            for x in range(16):
                r = max(abs(x - 7.5), abs(y - 7.5))
                img.putpixel((x, y), shade(color, 0.45 if r > 6 else 1.6 - r * 0.1))
    elif name.endswith("_heart"):
        for y in range(16):
            for x in range(16):
                u, v = (x - 7.5) / 6.5, (7.5 - y) / 6.0
                if (u * u + v * v - 1) ** 3 - u * u * v ** 3 <= 0:
                    img.putpixel((x, y), shade(color, 1.25 - (x + y) / 45 + rnd.uniform(-0.08, 0.08)))
    elif name == "universal_module":
        d.polygon([(8, 1), (14, 8), (8, 15), (2, 8)], fill=shade(color, 0.7), outline=shade(color, 0.35))
        d.rectangle([6, 6, 9, 9], fill=(255, 255, 255, 255))
    elif name == "weather_radar":
        d.rectangle([2, 3, 13, 14], fill=shade(color, 0.6), outline=shade(color, 0.3))
        d.ellipse([4, 5, 11, 12], fill=(20, 70, 40, 255), outline=(90, 255, 140, 255))
        d.line([8, 9, 11, 6], fill=(160, 255, 190, 255))
    else:  # totem
        d.rectangle([5, 2, 10, 14], fill=shade(color, 0.9), outline=shade(color, 0.4))
        d.rectangle([2, 6, 13, 8], fill=shade(color, 1.1))
        d.point([(6, 4), (9, 4)], fill=(255, 255, 255, 255))
    img.save(p)

lang = {"fr_fr": {}, "en_us": {}}
def tr(key, fr, en):
    lang["fr_fr"][key], lang["en_us"][key] = fr, en

def shaped(rid, pattern, key, result, count=1):
    w(f"{D}/recipe/{rid}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
                                 "key": key, "result": {"id": f"{NS}:{result}", "count": count}})

def item(name, fr, en, color):
    texture("item", name, color)
    w(f"{A}/models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{name}"}})
    w(f"{A}/items/{name}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/{name}"}})
    tr(f"item.{NS}.{name}", fr, en)

def block(name, fr, en, color):
    texture("block", name, color)
    ref = f"{NS}:block/{name}"
    w(f"{A}/models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": ref}})
    w(f"{A}/blockstates/{name}.json", {"variants": {"": {"model": ref}}})
    w(f"{A}/items/{name}.json", {"model": {"type": "minecraft:model", "model": ref}})
    w(f"{D}/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1.0,
        "conditions": [{"condition": "minecraft:survives_explosion"}],
        "entries": [{"type": "minecraft:item", "name": f"{NS}:{name}"}]}]})
    tr(f"block.{NS}.{name}", fr, en)

# planète : couleur, nom, bloc de base, ressource, titan
P = {
    "sylvara": ((140, 90, 190), "Sylvara", "sylvara_moss", "spore_essence", "spore_matriarch", "spore_heart",
                "Matriarche des spores", "Spore Matriarch", "Cœur de spores", "Spore Heart"),
    "cryon": ((150, 200, 240), "Cryon", "cryon_frost", "cryo_shard", "frost_sovereign", "frost_heart",
              "Souverain du givre", "Frost Sovereign", "Cœur de givre ancien", "Ancient Frost Heart"),
    "pyrax": ((210, 90, 40), "Pyrax", "pyrax_ash", "ember_core", "magma_colossus", "magma_heart",
              "Colosse de magma", "Magma Colossus", "Cœur de magma", "Magma Heart"),
    "thalassa": ((40, 180, 190), "Thalassa", "thalassa_sand", "abyss_pearl", "abyss_leviathan", "abyss_heart",
                 "Léviathan abyssal", "Abyssal Leviathan", "Cœur abyssal", "Abyssal Heart"),
    "aridia": ((220, 160, 70), "Aridia", "aridia_sand", "solar_amber", "scorpion_emperor", "dune_heart",
               "Empereur scorpion", "Scorpion Emperor", "Cœur des dunes", "Dune Heart"),
    "umbra": ((110, 70, 190), "Umbra", "umbra_soil", "void_shard", "shadow_devourer", "umbra_heart",
              "Dévoreur d'ombre", "Shadow Devourer", "Cœur d'ombre", "Shadow Heart"),
    "selene": ((170, 180, 195), "Selene", "selene_regolith", "helium_pearl", "regolith_colossus", "lunar_heart",
               "Colosse de régolithe", "Regolith Colossus", "Cœur lunaire", "Lunar Heart"),
}
for pid, (col, pname, base, res, titan, heart, tfr, ten, hfr, hen) in P.items():
    block(f"{pid}_bricks", f"Briques de {pname}", f"{pname} Bricks", col)
    block(f"{pid}_lamp", f"Lampe de {pname}", f"{pname} Lamp", col)
    shaped(f"{pid}_bricks", ["BB", "BB"], {"B": f"{NS}:{base}"}, f"{pid}_bricks", 4)
    shaped(f"{pid}_lamp", [" G ", "GRG", " G "], {"G": "minecraft:glass", "R": f"{NS}:{res}"}, f"{pid}_lamp", 4)
    item(heart, hfr, hen, col)
    tr(f"entity.{NS}.{titan}", tfr, ten)
    tr(f"message.{NS}.titan.{pid}", f"⚠ {tfr} vient de surgir !", f"⚠ The {ten} has emerged!")
    w(f"{D}/loot_table/entities/{titan}.json", {"type": "minecraft:entity", "pools": [
        {"rolls": 1.0, "entries": [{"type": "minecraft:item", "name": f"{NS}:{heart}"}]},
        {"rolls": 1.0, "entries": [{"type": "minecraft:item", "name": f"{NS}:{res}", "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 8.0, "max": 16.0}}]}]},
        {"rolls": 1.0, "entries": [{"type": "minecraft:item", "name": "minecraft:diamond", "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 2.0, "max": 5.0}}]}]}]})

item("universal_module", "Module universel", "Universal Module", (240, 200, 80))
item("weather_radar", "Radar météo", "Weather Radar", (150, 160, 175))
item("storm_totem", "Totem des tempêtes", "Storm Totem", (120, 90, 170))
shaped("universal_module", ["SFM", "UDL", "RA "], {"R": f"{NS}:dune_heart", "S": f"{NS}:spore_heart", "F": f"{NS}:frost_heart",
       "D": "minecraft:diamond_block", "M": f"{NS}:magma_heart", "A": f"{NS}:abyss_heart", "U": f"{NS}:umbra_heart",
       "L": f"{NS}:lunar_heart"}, "universal_module")
shaped("weather_radar", [" C ", "IRI", " I "], {"C": "minecraft:copper_ingot", "I": "minecraft:iron_ingot",
       "R": "minecraft:redstone"}, "weather_radar")
shaped("storm_totem", ["AGA", "GEG", "AGA"], {"A": "minecraft:amethyst_shard", "G": "minecraft:gold_ingot",
       "E": "minecraft:ender_pearl"}, "storm_totem")

tr(f"message.{NS}.radar.no_planet", "Aucun signal météo ici.", "No weather signal here.")
tr(f"message.{NS}.radar.calm", "Ciel calme", "Calm skies")
tr(f"message.{NS}.radar.report", "Radar : %s. Changement dans %s min %s s.", "Radar: %s. Change in %s min %s s.")
tr(f"message.{NS}.totem.cooldown", "Le totem se recharge (%s s).", "The totem is recharging (%s s).")
tr(f"message.{NS}.totem.fail", "Le totem reste inerte (hors planète, mode paisible, titan déjà présent ou pas d'eau).",
   "The totem stays silent (not on a planet, peaceful mode, titan already here or no water).")
for pid, events in {"sylvara": [("spore_storm", "Tempête de spores", "Spore storm"), ("acid_rain", "Pluie acide", "Acid rain")],
                    "cryon": [("blizzard", "Blizzard", "Blizzard"), ("aurora", "Aurore polaire", "Polar aurora")],
                    "pyrax": [("eruption", "Éruption volcanique", "Volcanic eruption"), ("ash_storm", "Tempête de cendres", "Ash storm")],
                    "thalassa": [("electric_storm", "Orage électrique", "Electric storm"), ("glow_tide", "Marée lumineuse", "Glowing tide")],
                    "aridia": [("sandstorm", "Tempête de sable", "Sandstorm"), ("heatwave", "Canicule", "Heatwave")],
                    "umbra": [("eclipse", "Éclipse", "Eclipse"), ("starfall", "Pluie d'étoiles", "Starfall")],
                    "selene": [("meteor_shower", "Pluie de météores", "Meteor shower"), ("solar_flare", "Éruption solaire", "Solar flare")]}.items():
    for eid, fr, en in events:
        tr(f"weather.{NS}.{pid}.{eid}.name", fr, en)

# ------------------------------------------------ exploration : scanner, fragments, balise de saut
item("signal_scanner", "Scanner de signaux", "Signal Scanner", (190, 140, 70))
item("signal_fragment", "Fragment de signal", "Signal Fragment", (120, 230, 255))
item("stellar_beacon", "Balise de saut", "Jump Beacon", (255, 220, 120))
shaped("signal_scanner", [" A ", "CSC", " R "], {"A": "minecraft:amethyst_shard", "C": "minecraft:copper_ingot",
       "S": "minecraft:spyglass", "R": "minecraft:redstone"}, "signal_scanner")
shaped("stellar_beacon", ["FFF", "FDF", "FEF"], {"F": f"{NS}:signal_fragment", "D": "minecraft:diamond_block",
       "E": "minecraft:ender_pearl"}, "stellar_beacon")
for pid, v in P.items():
    res = v[3]
    w(f"{D}/loot_table/chests/{pid}_beacon.json", {"type": "minecraft:chest", "pools": [
        {"rolls": 1.0, "entries": [{"type": "minecraft:item", "name": f"{NS}:signal_fragment"}]},
        {"rolls": 1.0, "entries": [{"type": "minecraft:item", "name": f"{NS}:{res}", "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 6.0, "max": 12.0}}]}]},
        {"rolls": 1.0, "entries": [{"type": "minecraft:item", "name": "minecraft:diamond", "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1.0, "max": 3.0}}]}]}]})
tr(f"message.{NS}.discovered", "Nouveau monde découvert : %s. Il apparaît maintenant sur ton GPS.", "New world discovered: %s. It now shows on your GPS.")
tr(f"message.{NS}.jump.fail", "La balise ne fonctionne que dans l'espace, à pied.", "The beacon only works in space, on foot.")
tr(f"message.{NS}.jump.no_target", "Regarde en direction d'une planète déjà découverte.", "Look toward a discovered planet.")
H = f"hud.{NS}.scanner"
tr(f"{H}.unknown", "Signal inconnu", "Unknown signal")
tr(f"{H}.beacon", "Balise", "Beacon")
tr(f"{H}.surface", "Balise ancienne : %s m", "Ancient beacon: %s m")
tr(f"{H}.out_of_range", "Aucun signal : monte dans l'espace", "No signal: get into space")
tr(f"{H}.sweep", "Balaie le ciel pour capter un signal", "Sweep the sky to pick up a signal")
tr(f"{H}.listening", "À l'écoute de %s MHz", "Listening on %s MHz")
tr(f"{H}.signal", "%s MHz  %s  %s m", "%s MHz  %s  %s m")

for code, entries in lang.items():
    p = path(f"{A}/lang/{code}.json")
    with open(p, encoding="utf-8") as f:
        d = json.load(f)
    d.update(entries)
    w(f"{A}/lang/{code}.json", d)

# Radar et totem dans les coffres des ruines.
for pid in P:
    p = f"{D}/loot_table/chests/{pid}_ruin.json"
    with open(path(p), encoding="utf-8") as f:
        d = json.load(f)
    if len(d["pools"]) == 1:
        d["pools"].append({"rolls": 1.0, "entries": [
            {"type": "minecraft:item", "name": f"{NS}:weather_radar", "weight": 3},
            {"type": "minecraft:item", "name": f"{NS}:storm_totem", "weight": 2},
            {"type": "minecraft:item", "name": f"{NS}:signal_scanner", "weight": 3},
            {"type": "minecraft:empty", "weight": 5}]})
        w(p, d)
print("OK contenu")
