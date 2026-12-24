#!/usr/bin/env python3
"""Génère toutes les données JSON et textures de l'addon (créé par Feroz).
Usage : python tools/gen_assets.py   (nécessite Pillow : pip install pillow)
Les textures sont des PLACEHOLDERS procéduraux : remplace-les par les tiennes si tu veux."""
import json, os, random
from PIL import Image

NS = "spacecraft_planets"
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")

def w(path, data):
    p = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8") as f:
        if isinstance(data, str):
            f.write(data)
        else:
            json.dump(data, f, indent=2, ensure_ascii=False)

# ---------------------------------------------------------------- planètes
PLANETS = {
    "sylvara": dict(fr="Sylvara", desc="Jungle toxique", sky="#7fb36a", fog="#8fbf74", amb="#2b4a2b",
        water="#4f9d63", grass="#5cc24a", foliage="#8a3fc4",
        biomes=[("sylvara_jungle", -2, 0.0, -2, 0.0, "#5cc24a", "#8a3fc4", "#4f9d63"),
                ("sylvara_spore_forest", -2, 0.0, 0.0, 2, "#8f6fd0", "#b060e0", "#6a4fa0"),
                ("sylvara_bloom_meadow", 0.0, 2, -2, 0.0, "#a0d850", "#e070b0", "#4fa09d"),
                ("sylvara_marsh", 0.0, 2, 0.0, 2, "#7aa83a", "#b04fd0", "#3e7d4b")]),
    "cryon": dict(fr="Cryon", desc="Monde de glace", sky="#a6c8ff", fog="#d6e8ff", amb="#3a4560",
        water="#6fa8ff", grass="#cfe8ff", foliage="#bfe0ff",
        biomes=[("cryon_tundra", -2, 0.0, -2, 0.0, "#cfe8ff", "#bfe0ff", "#6fa8ff"),
                ("cryon_glacier", 0.0, 2, -2, 0.0, "#e4f4ff", "#d8eeff", "#8fc0ff"),
                ("cryon_crystal_forest", -2, 0.0, 0.0, 2, "#b8d8ff", "#a0d0ff", "#5f98ff"),
                ("cryon_aurora_basin", 0.0, 2, 0.0, 2, "#c8f0e8", "#b0f0d8", "#70c0e8")]),
    "pyrax": dict(fr="Pyrax", desc="Désert volcanique", sky="#c2563a", fog="#8a2f1c", amb="#4a2418",
        water="#b04020", grass="#6b5a4e", foliage="#7a4a2e",
        biomes=[("pyrax_ashlands", -2, 0.0, -2, 0.0, "#6b5a4e", "#7a4a2e", "#b04020"),
                ("pyrax_caldera", 0.0, 2, -2, 0.0, "#4a3a34", "#5a2e1e", "#d05a20"),
                ("pyrax_obsidian_flats", -2, 0.0, 0.0, 2, "#2e2a36", "#3a2e44", "#a03018"),
                ("pyrax_sulfur_fields", 0.0, 2, 0.0, 2, "#b8a030", "#a09030", "#c07020")]),
    "thalassa": dict(fr="Thalassa", desc="Océan bioluminescent", sky="#2a6fb0", fog="#1b4f86", amb="#143a66",
        water="#12b5c4", grass="#3fd0a8", foliage="#3fd0a8",
        biomes=[("thalassa_reef", -2, 0.0, -2, 0.0, "#3fd0a8", "#3fd0a8", "#12b5c4"),
                ("thalassa_deep", 0.0, 2, -2, 0.0, "#2aa0c8", "#2aa0c8", "#0d8fb0"),
                ("thalassa_kelp_forest", -2, 0.0, 0.0, 2, "#30c070", "#30c070", "#10a0a0"),
                ("thalassa_lagoon", 0.0, 2, 0.0, 2, "#60f0e0", "#60f0e0", "#30d8e8")]),
    "aridia": dict(fr="Aridia", desc="Désert de dunes", sky="#e8c078", fog="#d8a860", amb="#5a4020",
        water="#c8a860", grass="#c8a050", foliage="#a88038",
        biomes=[("aridia_dunes", -2, 0.0, -2, 2, "#c8a050", "#a88038", "#c8a860"),
                ("aridia_mesa", 0.0, 2, -2, 0.0, "#b06838", "#985028", "#b88048"),
                ("aridia_salt_flats", 0.0, 2, 0.0, 2, "#e8e0c8", "#d0c8a8", "#d8e0d0")]),
    "umbra": dict(fr="Umbra", desc="Ténèbres cristallines", sky="#0b0618", fog="#160c2c", amb="#2a1a4a",
        water="#3a2070", grass="#4a3878", foliage="#6a40b0",
        biomes=[("umbra_hollow", -2, 0.0, -2, 2, "#4a3878", "#6a40b0", "#3a2070"),
                ("umbra_crystal_grove", 0.0, 2, -2, 0.0, "#6a50b0", "#9060e0", "#5030a0"),
                ("umbra_wastes", 0.0, 2, 0.0, 2, "#282830", "#303040", "#202030")]),
    "selene": dict(fr="Selene", desc="Lune sans atmosphère", sky="#000000", fog="#050508", amb="#40404c",
        water="#808090", grass="#a0a0a8", foliage="#a0a0a8",
        biomes=[("selene_highlands", -2, 0.0, -2, 2, "#b8b8b8", "#a0a0a8", "#808090"),
                ("selene_mare", 0.0, 2, -2, 0.0, "#5c5c66", "#5c5c66", "#606070"),
                ("selene_crystal_fields", 0.0, 2, 0.0, 2, "#9ab8c8", "#9ab8c8", "#80a0b0")]),
}

def dim_type(p):
    return {
        "ambient_light": 0.1,
        "attributes": {
            "minecraft:gameplay/bed_rule": {
                "can_set_spawn": "always", "can_sleep": "when_dark",
                "error_message": {"translate": "block.minecraft.bed.no_sleep"}},
            "minecraft:visual/ambient_light_color": p["amb"],
            "minecraft:visual/fog_color": p["fog"],
            "minecraft:visual/sky_color": p["sky"],
        },
        "coordinate_scale": 1.0, "has_ceiling": False, "has_ender_dragon_fight": False,
        "has_fixed_time": False, "has_skylight": True, "height": 384,
        "infiniburn": "#minecraft:infiniburn_overworld", "logical_height": 384, "min_y": -64,
        "monster_spawn_block_light_limit": 0,
        "monster_spawn_light_level": {"type": "minecraft:uniform", "min_inclusive": 0, "max_inclusive": 7},
    }

ORES = ["minecraft:ore_coal_upper", "minecraft:ore_iron_upper", "minecraft:ore_iron_middle", "minecraft:ore_copper",
        "minecraft:ore_gold", "minecraft:ore_redstone", "minecraft:ore_lapis", "minecraft:ore_diamond",
        "spacecraft:ore_nickel", "spacecraft:ore_cobalt", "spacecraft:ore_silicon", "spacecraft:ore_magnesium",
        "spacecraft:ore_silver", "spacecraft:ore_platinum", "spacecraft:ore_uranium"]

SPAWNS = {
    "sylvara": {"creature": [("spore_hopper", 20, 2, 4), ("moss_sloth", 10, 1, 2)], "monster": [("venom_stalker", 25, 1, 2)]},
    "cryon": {"creature": [("frost_yak", 12, 2, 4)], "ambient": [("ice_wisp", 10, 2, 3)], "monster": [("blizzard_wraith", 8, 1, 1)]},
    "pyrax": {"monster": [("cinder_crawler", 40, 2, 3)], "creature": [("ash_drake", 8, 1, 2), ("magma_hog", 12, 2, 3)]},
    "thalassa": {"water_ambient": [("glow_ray", 15, 2, 4)], "monster": [("abyss_angler", 6, 1, 1), ("tide_crab", 18, 2, 3)]},
    "aridia": {"creature": [("dune_hopper", 12, 2, 3)], "monster": [("sand_scorpion", 25, 1, 2)]},
    "umbra": {"ambient": [("shade_moth", 10, 2, 3)], "monster": [("void_stalker", 25, 1, 2)]},
    "selene": {"creature": [("moon_hopper", 8, 1, 3)], "monster": [("regolith_mite", 15, 1, 2)]},
}

def biome(grass, foliage, water, snow, planet):
    feats = [[] for _ in range(11)]
    feats[6] = ORES
    return {
        "carvers": ["minecraft:cave", "minecraft:cave_extra_underground", "minecraft:canyon"],
        "downfall": 0.8 if snow else 0.5,
        "effects": {"foliage_color": foliage, "grass_color": grass, "water_color": water},
        "features": feats,
        "has_precipitation": planet not in ("aridia", "umbra", "selene"),
        "spawn_costs": {},
        "spawners": {k: [{"type": f"{NS}:{t}", "weight": wgt, "minCount": mn, "maxCount": mx}
                         for (t, wgt, mn, mx) in SPAWNS[planet].get(k, [])]
                     for k in ["ambient", "axolotls", "creature", "misc", "monster",
                               "underground_water_creature", "water_ambient", "water_creature"]},
        "temperature": -0.5 if snow else 0.8,
    }

def multi_noise(p, name):
    full = [-2.0, 2.0]
    out = []
    for bid, t0, t1, h0, h1, *_ in p["biomes"]:
        out.append({"biome": f"{NS}:{bid}",
                    "parameters": {"temperature": [t0, t1], "humidity": [h0, h1], "continentalness": full,
                                   "erosion": full, "depth": full, "weirdness": full, "offset": 0.0}})
    return out

for name, p in PLANETS.items():
    w(f"data/{NS}/dimension_type/{name}.json", dim_type(p))
    w(f"data/{NS}/dimension/{name}.json", {
        "type": f"{NS}:{name}",
        "generator": {"type": "minecraft:noise",
                      "biome_source": {"type": "minecraft:multi_noise", "biomes": multi_noise(p, name)},
                      "settings": f"{NS}:{name}"}})  # relief : tools/gen_worldgen.py
    for bid, _, _, _, _, g, f, wt in p["biomes"]:
        w(f"data/{NS}/worldgen/biome/{bid}.json", biome(g, f, wt, name == "cryon", name))

# ---------------------------------------------------------------- blocs
# kind: top (herbe), pillar, cube, glass, plant
BLOCKS = [
    # id, nom fr, nom en, kind, couleur de base, lumière
    ("sylvara_moss",   "Mousse de Sylvara",       "Sylvara Moss",        "top",    (70, 150, 90),   0),
    ("sylvara_fern",   "Fougère toxique",         "Toxic Fern",          "plant",  (120, 220, 90),  6),
    ("sylvara_log",    "Tronc de spore",          "Spore Log",           "pillar", (85, 60, 100),   0),
    ("sylvara_leaves", "Feuillage de Sylvara",    "Sylvara Leaves",      "leaves", (140, 70, 190),  3),
    ("cryon_frost",    "Givre de Cryon",          "Cryon Frost",         "top",    (215, 235, 250), 0),
    ("frost_bloom",    "Fleur de givre",          "Frost Bloom",         "plant",  (150, 220, 255), 5),
    ("cryon_crystal",  "Cristal de Cryon",        "Cryon Crystal",       "glass",  (140, 200, 255), 8),
    ("frost_core",     "Cœur de givre",           "Frost Core",          "cube",   (200, 245, 255), 12),
    ("pyrax_ash",      "Cendre de Pyrax",         "Pyrax Ash",           "top",    (90, 80, 76),    0),
    ("magma_bloom",    "Fleur de magma",          "Magma Bloom",         "plant",  (255, 120, 40),  10),
    ("pyrax_pillar",   "Pilier de basalte",       "Basalt Pylon",        "pillar", (50, 44, 50),    0),
    ("ember_stone",    "Pierre de braise",        "Ember Stone",         "cube",   (230, 90, 30),   12),
    ("thalassa_sand",  "Sable de Thalassa",       "Thalassa Sand",       "top",    (120, 225, 200), 3),
    ("glow_anemone",   "Anémone luminescente",    "Glow Anemone",        "plant",  (60, 240, 220),  9),
    ("luminous_coral", "Corail luminescent",      "Luminous Coral",      "cube",   (70, 170, 230),  8),
    ("abyssal_coral",  "Corail abyssal",          "Abyssal Coral",       "cube",   (170, 90, 240),  12),
    ("cryo_ice",       "Cryoglace",               "Cryo Ice",            "cube",   (130, 205, 255), 4),
    ("spore_pod",      "Gousse de spores",        "Spore Pod",           "plant",  (190, 110, 240), 7),
    ("sulfur_block",   "Bloc de soufre",          "Sulfur Block",        "cube",   (225, 205, 60),  0),
    ("tide_lantern",   "Lanterne des marées",     "Tide Lantern",        "plant",  (255, 230, 120), 13),
    ("sylvara_ore",    "Minerai de spores",       "Spore Ore",           "ore",    (170, 90, 220),  4),
    ("cryon_ore",      "Minerai de cryo",         "Cryo Ore",            "ore",    (120, 215, 255), 5),
    ("pyrax_ore",      "Minerai de braise",       "Ember Ore",           "ore",    (255, 110, 30),  7),
    ("thalassa_ore",   "Minerai abyssal",         "Abyssal Ore",         "ore",    (40, 235, 215),  6),
    ("aridia_sand",    "Sable d'Aridia",          "Aridia Sand",         "top",    (224, 172, 90),  0),
    ("sun_thorn",      "Ronce solaire",           "Sun Thorn",           "plant",  (150, 150, 50),  4),
    ("aridia_rock",    "Roche rouge d'Aridia",    "Aridia Red Rock",     "cube",   (176, 92, 52),   0),
    ("amber_crystal",  "Cristal d'ambre",         "Amber Crystal",       "cube",   (255, 180, 50),  11),
    ("aridia_ore",     "Minerai d'ambre",         "Amber Ore",           "ore",    (255, 170, 40),  5),
    ("umbra_soil",     "Terre d'Umbra",           "Umbra Soil",          "top",    (70, 50, 110),   0),
    ("void_lily",      "Lys du vide",             "Void Lily",           "plant",  (170, 100, 255), 10),
    ("void_crystal",   "Cristal du vide",         "Void Crystal",        "cube",   (60, 30, 110),   7),
    ("star_glass",     "Verre stellaire",         "Star Glass",          "glass",  (200, 180, 255), 14),
    ("umbra_ore",      "Minerai du vide",         "Void Ore",            "ore",    (130, 70, 230),  6),
    ("selene_regolith","Régolithe de Selene",     "Selene Regolith",     "top",    (178, 178, 184), 0),
    ("lunar_bloom",    "Fleur lunaire",           "Lunar Bloom",         "plant",  (190, 230, 255), 8),
    ("moon_rock",      "Roche lunaire",           "Moon Rock",           "cube",   (130, 130, 140), 0),
    ("helium_crystal", "Cristal d'hélium",        "Helium Crystal",      "cube",   (170, 240, 255), 13),
    ("selene_ore",     "Minerai d'hélium",        "Helium Ore",          "ore",    (180, 250, 255), 6),
]
ORE_DROPS = {"sylvara_ore": "spore_essence", "cryon_ore": "cryo_shard", "pyrax_ore": "ember_core", "thalassa_ore": "abyss_pearl",
             "aridia_ore": "solar_amber", "umbra_ore": "void_shard", "selene_ore": "helium_pearl"}
PLANT_DROPS = {"spore_pod": "spore_fruit", "tide_lantern": "lantern_fruit"}

def clamp(v): return max(0, min(255, int(v)))

def tex(path, base, kind, seed, var=22):
    rnd = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            d = rnd.randint(-var, var)
            px[x, y] = (clamp(base[0] + d), clamp(base[1] + d), clamp(base[2] + d), 255)
    if kind == "ore":
        for y in range(16):
            for x in range(16):
                d = rnd.randint(-14, 14)
                px[x, y] = (clamp(125 + d), clamp(125 + d), clamp(128 + d), 255)
        for _ in range(9):
            cx, cy = rnd.randrange(1, 15), rnd.randrange(1, 15)
            for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
                px[min(15, cx + dx), min(15, cy + dy)] = (clamp(base[0] + rnd.randint(-15, 15)), clamp(base[1] + rnd.randint(-15, 15)), clamp(base[2] + rnd.randint(-15, 15)), 255)
    if kind == "leaves":
        for _ in range(34):
            px[rnd.randrange(16), rnd.randrange(16)] = (0, 0, 0, 0)
    if kind == "glass":
        for y in range(16):
            for x in range(16):
                r, g, b, _ = px[x, y]
                edge = x in (0, 15) or y in (0, 15)
                px[x, y] = (r, g, b, 230 if edge else 150)
    if kind == "plant":
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        px = img.load()
        for stem in range(5):
            cx = 3 + stem * 2 + rnd.randint(-1, 1)
            h = rnd.randint(7, 15)
            for y in range(16 - h, 16):
                for dx in (0, 1 if y < 16 - h + 4 else 0):
                    x = cx + dx
                    if 0 <= x < 16:
                        d = rnd.randint(-15, 15)
                        px[x, y] = (clamp(base[0] + d), clamp(base[1] + d), clamp(base[2] + d), 255)
            tip = 16 - h
            for dx in (-1, 0, 1):
                if 0 <= cx + dx < 16:
                    px[cx + dx, tip] = (255, 255, 255, 255) if rnd.random() < 0.5 else (clamp(base[0] + 40), clamp(base[1] + 40), clamp(base[2] + 40), 255)
    p = os.path.join(ROOT, "assets", NS, "textures", "block", path + ".png")
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)

SUBS = {"sylvara_moss": (95, 70, 55), "cryon_frost": (150, 190, 230), "pyrax_ash": (45, 38, 36), "thalassa_sand": (90, 170, 160),
        "aridia_sand": (190, 130, 70), "umbra_soil": (40, 30, 62), "selene_regolith": (120, 120, 128)}

lang_fr, lang_en = {}, {}
for i, (bid, fr, en, kind, col, light) in enumerate(BLOCKS):
    lang_fr[f"block.{NS}.{bid}"] = fr
    lang_en[f"block.{NS}.{bid}"] = en
    a = f"assets/{NS}"
    if kind == "top":
        sub = SUBS[bid]
        tex(bid + "_top", col, "cube", i)
        tex(bid + "_bottom", sub, "cube", i + 100)
        tex(bid + "_side", sub, "cube", i + 200)
        # frange de surface sur le côté
        p = os.path.join(ROOT, "assets", NS, "textures", "block", bid + "_side.png")
        img = Image.open(p); px = img.load(); rnd = random.Random(i)
        for x in range(16):
            for y in range(rnd.randint(2, 5)):
                d = rnd.randint(-20, 20)
                px[x, y] = (clamp(col[0] + d), clamp(col[1] + d), clamp(col[2] + d), 255)
        img.save(p)
        w(f"{a}/models/block/{bid}.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
            "top": f"{NS}:block/{bid}_top", "side": f"{NS}:block/{bid}_side", "bottom": f"{NS}:block/{bid}_bottom"}})
        w(f"{a}/blockstates/{bid}.json", {"variants": {"": {"model": f"{NS}:block/{bid}"}}})
        item_model = f"{NS}:block/{bid}"
    elif kind == "pillar":
        tex(bid + "_side", col, "cube", i)
        tex(bid + "_end", tuple(min(255, c + 30) for c in col), "cube", i + 50)
        w(f"{a}/models/block/{bid}.json", {"parent": "minecraft:block/cube_column", "textures": {
            "end": f"{NS}:block/{bid}_end", "side": f"{NS}:block/{bid}_side"}})
        w(f"{a}/models/block/{bid}_horizontal.json", {"parent": "minecraft:block/cube_column_horizontal", "textures": {
            "end": f"{NS}:block/{bid}_end", "side": f"{NS}:block/{bid}_side"}})
        w(f"{a}/blockstates/{bid}.json", {"variants": {
            "axis=y": {"model": f"{NS}:block/{bid}"},
            "axis=x": {"model": f"{NS}:block/{bid}_horizontal", "x": 90, "y": 90},
            "axis=z": {"model": f"{NS}:block/{bid}_horizontal", "x": 90}}})
        item_model = f"{NS}:block/{bid}"
    elif kind == "plant":
        tex(bid, col, "plant", i)
        w(f"{a}/models/block/{bid}.json", {"parent": "minecraft:block/cross", "textures": {"cross": f"{NS}:block/{bid}"}})
        w(f"{a}/blockstates/{bid}.json", {"variants": {"": {"model": f"{NS}:block/{bid}"}}})
        w(f"{a}/models/item/{bid}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:block/{bid}"}})
        item_model = f"{NS}:item/{bid}"
    else:  # cube, glass, leaves
        tex(bid, col, kind, i)
        w(f"{a}/models/block/{bid}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{NS}:block/{bid}"}})
        w(f"{a}/blockstates/{bid}.json", {"variants": {"": {"model": f"{NS}:block/{bid}"}}})
        item_model = f"{NS}:block/{bid}"
    w(f"{a}/items/{bid}.json", {"model": {"type": "minecraft:model", "model": item_model}})
    if bid in ORE_DROPS:
        loot = {"type": "minecraft:block", "pools": [{"rolls": 1.0, "conditions": [{"condition": "minecraft:survives_explosion"}],
                "entries": [{"type": "minecraft:item", "name": f"{NS}:{ORE_DROPS[bid]}", "functions": [
                    {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1.0, "max": 3.0}}]}]}]}
    else:
        loot = {"type": "minecraft:block",
                "pools": [{"rolls": 1.0, "conditions": [{"condition": "minecraft:survives_explosion"}],
                           "entries": [{"type": "minecraft:item", "name": f"{NS}:{bid}"}]}]}
        if bid in PLANT_DROPS:
            loot["pools"].append({"rolls": 1.0, "conditions": [{"condition": "minecraft:random_chance", "chance": 0.4}],
                                  "entries": [{"type": "minecraft:item", "name": f"{NS}:{PLANT_DROPS[bid]}"}]})
    w(f"data/{NS}/loot_table/blocks/{bid}.json", loot)

FAUNA = [
    ("spore_hopper", "Bondisseur à spores", "Spore Hopper", "sylvara_fern", "minecraft:rabbit_hide"),
    ("venom_stalker", "Rôdeur venimeux", "Venom Stalker", "sylvara_log", "minecraft:spider_eye"),
    ("frost_yak", "Yak de givre", "Frost Yak", "frost_bloom", "minecraft:white_wool"),
    ("ice_wisp", "Feu follet de glace", "Ice Wisp", "cryon_crystal", "minecraft:snowball"),
    ("cinder_crawler", "Rampant de cendre", "Cinder Crawler", "ember_stone", "minecraft:coal"),
    ("ash_drake", "Draconnet de cendre", "Ash Drake", "magma_bloom", "minecraft:blaze_powder"),
    ("glow_ray", "Raie luminescente", "Glow Ray", "glow_anemone", "minecraft:cod"),
    ("abyss_angler", "Baudroie abyssale", "Abyss Angler", "abyssal_coral", "minecraft:prismarine_shard"),
    ("moss_sloth", "Paresseux des mousses", "Moss Sloth", "spore_pod", "minecraft:leather"),
    ("blizzard_wraith", "Spectre du blizzard", "Blizzard Wraith", "cryo_ice", "minecraft:phantom_membrane"),
    ("magma_hog", "Sanglier de magma", "Magma Hog", "sulfur_block", "minecraft:porkchop"),
    ("tide_crab", "Crabe des marées", "Tide Crab", "tide_lantern", "minecraft:prismarine_crystals"),
    ("dune_hopper", "Gerboise des dunes", "Dune Hopper", "sun_thorn", "minecraft:rabbit_hide"),
    ("sand_scorpion", "Scorpion des sables", "Sand Scorpion", "amber_crystal", "minecraft:spider_eye"),
    ("shade_moth", "Phalène d'ombre", "Shade Moth", "void_lily", "minecraft:glowstone_dust"),
    ("void_stalker", "Rôdeur du vide", "Void Stalker", "void_crystal", "minecraft:string"),
    ("moon_hopper", "Lapin lunaire", "Moon Rabbit", "lunar_bloom", "minecraft:rabbit_hide"),
    ("regolith_mite", "Mite du régolithe", "Regolith Mite", "moon_rock", "minecraft:iron_nugget"),
]
for eid, fr, en, mine, vanilla in FAUNA:
    lang_fr[f"entity.{NS}.{eid}"] = fr
    lang_en[f"entity.{NS}.{eid}"] = en
    w(f"data/{NS}/loot_table/entities/{eid}.json", {
        "type": "minecraft:entity",
        "pools": [
            {"rolls": 1.0, "entries": [{"type": "minecraft:item", "name": vanilla, "functions": [
                {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 0.0, "max": 2.0}}]}]},
            {"rolls": 1.0, "conditions": [{"condition": "minecraft:random_chance", "chance": 0.25}],
             "entries": [{"type": "minecraft:item", "name": f"{NS}:{mine}"}]}]})

lang_fr[f"message.{NS}.orbit_arrived"] = "Orbite de %s atteinte."
lang_en[f"message.{NS}.orbit_arrived"] = "Reached orbit of %s."
lang_fr[f"message.{NS}.surface_arrived"] = "Entrée atmosphérique : %s."
lang_en[f"message.{NS}.surface_arrived"] = "Atmospheric entry: %s."
lang_fr[f"itemGroup.{NS}"] = "Planètes SpaceCraft"
lang_en[f"itemGroup.{NS}"] = "SpaceCraft Planets"
for k, p in PLANETS.items():
    lang_fr[f"message.{NS}.planet.{k}"] = f"{p['fr']} — {p['desc']}"
lang_fr[f"message.{NS}.teleported"] = "Atterrissage sur %s."
lang_en[f"message.{NS}.teleported"] = "Landing on %s."
lang_fr[f"message.{NS}.nospot"] = "Aucun point d'atterrissage sûr trouvé."
lang_en[f"message.{NS}.nospot"] = "No safe landing spot found."
for k, p in PLANETS.items():
    lang_en[f"message.{NS}.planet.{k}"] = f"{p['fr']} — {p['desc']}"
ITEMS = [
    ("spore_essence", "Essence de spores", "Spore Essence", (190, 110, 240), "gem"),
    ("cryo_shard", "Éclat de cryo", "Cryo Shard", (130, 215, 255), "gem"),
    ("ember_core", "Noyau de braise", "Ember Core", (255, 120, 40), "gem"),
    ("abyss_pearl", "Perle abyssale", "Abyss Pearl", (50, 235, 215), "gem"),
    ("spore_fruit", "Fruit de spores", "Spore Fruit", (170, 90, 210), "fruit"),
    ("lantern_fruit", "Fruit-lanterne", "Lantern Fruit", (255, 220, 100), "fruit"),
    ("toxin_filter", "Filtre anti-toxines", "Toxin Filter", (150, 230, 110), "module"),
    ("thermal_liner", "Doublure thermique", "Thermal Liner", (200, 235, 255), "module"),
    ("heat_shield", "Bouclier thermique", "Heat Shield", (255, 150, 70), "module"),
    ("insulator_core", "Noyau isolant", "Insulator Core", (90, 200, 255), "module"),
    ("solar_amber", "Ambre solaire", "Solar Amber", (255, 170, 40), "gem"),
    ("void_shard", "Éclat du vide", "Void Shard", (140, 80, 240), "gem"),
    ("helium_pearl", "Perle d'hélium", "Helium Pearl", (190, 245, 255), "gem"),
    ("cooling_vest", "Gilet réfrigérant", "Cooling Vest", (120, 220, 230), "module"),
    ("lumen_charm", "Charme de lumière", "Lumen Charm", (250, 230, 130), "module"),
    ("meteor_plating", "Blindage antimétéorite", "Meteor Plating", (170, 170, 185), "module"),
]
def icon(path, col, kind, seed):
    rnd = random.Random(seed)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); px = img.load()
    def c(k, d=0): return (clamp(col[0]*k + d), clamp(col[1]*k + d), clamp(col[2]*k + d), 255)
    if kind == "gem":
        pts = [(8,2),(5,4),(11,4),(4,7),(12,7),(5,10),(11,10),(8,13)]
        for y in range(16):
            for x in range(16):
                if abs(x-7.5) + abs(y-7.5)*0.8 < 6: px[x, y] = c(1.0 - 0.35*((x+y)%5)/5, rnd.randint(-8, 8))
        for x in range(5, 11): px[x, 4] = (255, 255, 255, 255)
    elif kind == "fruit":
        for y in range(16):
            for x in range(16):
                if (x-7.5)**2 + (y-9)**2 < 27: px[x, y] = c(1.0 - 0.3*(y>11), rnd.randint(-10, 10))
        for y in range(2, 5): px[8, y] = (70, 140, 60, 255)
        px[9, 3] = (90, 170, 70, 255)
    else:
        for y in range(2, 14):
            for x in range(3, 13):
                edge = x in (3, 12) or y in (2, 13)
                px[x, y] = c(0.55) if edge else c(1.0, rnd.randint(-10, 10))
        for y in range(5, 11):
            for x in range(6, 10): px[x, y] = (255, 255, 255, 255) if (x+y) % 2 == 0 else c(1.25)
    p = os.path.join(ROOT, "assets", NS, "textures", "item", path + ".png")
    os.makedirs(os.path.dirname(p), exist_ok=True); img.save(p)

for i, (iid, fr, en, col, kind) in enumerate(ITEMS):
    icon(iid, col, kind, 700 + i)
    lang_fr[f"item.{NS}.{iid}"] = fr; lang_en[f"item.{NS}.{iid}"] = en
    w(f"assets/{NS}/models/item/{iid}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{iid}"}})
    w(f"assets/{NS}/items/{iid}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/{iid}"}})

def shaped(rid, pattern, key, result):
    w(f"data/{NS}/recipe/{rid}.json", {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": pattern,
                                        "key": key, "result": {"id": f"{NS}:{result}", "count": 1}})
shaped("toxin_filter", [" E ", "EIE", " E "], {"E": f"{NS}:spore_essence", "I": "minecraft:iron_ingot"}, "toxin_filter")
shaped("thermal_liner", [" S ", "SWS", " S "], {"S": f"{NS}:cryo_shard", "W": "minecraft:white_wool"}, "thermal_liner")
shaped("heat_shield", [" C ", "COC", " C "], {"C": f"{NS}:ember_core", "O": "minecraft:obsidian"}, "heat_shield")
shaped("insulator_core", [" P ", "PCP", " P "], {"P": f"{NS}:abyss_pearl", "C": "minecraft:copper_ingot"}, "insulator_core")

shaped("cooling_vest", [" A ", "AWA", " A "], {"A": f"{NS}:solar_amber", "W": "minecraft:leather"}, "cooling_vest")
shaped("lumen_charm", [" V ", "VGV", " V "], {"V": f"{NS}:void_shard", "G": "minecraft:glowstone"}, "lumen_charm")
shaped("meteor_plating", [" H ", "HIH", " H "], {"H": f"{NS}:helium_pearl", "I": "minecraft:iron_block"}, "meteor_plating")

def pool(entries, rmin, rmax):
    return {"rolls": {"type": "minecraft:uniform", "min": rmin, "max": rmax}, "entries": [
        {"type": "minecraft:item", "name": n, "weight": wt, "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": a, "max": b}}]}
        for (n, wt, a, b) in entries]}
RUIN_LOOT = {
    "sylvara": [(f"{NS}:spore_essence", 12, 2, 6), (f"{NS}:spore_fruit", 10, 2, 5), (f"{NS}:toxin_filter", 2, 1, 1),
                ("minecraft:iron_ingot", 8, 2, 5), ("minecraft:golden_apple", 1, 1, 1), ("minecraft:diamond", 2, 1, 2)],
    "cryon": [(f"{NS}:cryo_shard", 12, 2, 6), (f"{NS}:cryo_ice", 3, 1, 2), (f"{NS}:thermal_liner", 2, 1, 1),
              ("minecraft:iron_ingot", 8, 2, 5), ("minecraft:diamond", 2, 1, 2), ("minecraft:cooked_beef", 8, 2, 5)],
    "pyrax": [(f"{NS}:ember_core", 12, 2, 6), (f"{NS}:heat_shield", 2, 1, 1), ("minecraft:netherite_scrap", 1, 1, 1),
              ("minecraft:gold_ingot", 8, 2, 5), ("minecraft:blaze_rod", 5, 1, 3), ("minecraft:diamond", 2, 1, 2)],
    "thalassa": [(f"{NS}:abyss_pearl", 12, 2, 6), (f"{NS}:lantern_fruit", 10, 2, 5), (f"{NS}:insulator_core", 2, 1, 1),
                 ("minecraft:prismarine_crystals", 8, 2, 5), ("minecraft:heart_of_the_sea", 1, 1, 1), ("minecraft:diamond", 2, 1, 2)],
    "aridia": [(f"{NS}:solar_amber", 12, 2, 6), (f"{NS}:cooling_vest", 2, 1, 1), ("minecraft:gold_ingot", 8, 2, 5),
               ("minecraft:bread", 8, 2, 5), ("minecraft:diamond", 2, 1, 2), ("minecraft:emerald", 4, 1, 4)],
    "umbra": [(f"{NS}:void_shard", 12, 2, 6), (f"{NS}:lumen_charm", 2, 1, 1), ("minecraft:ender_pearl", 6, 1, 3),
              ("minecraft:glow_berries", 10, 2, 6), ("minecraft:diamond", 3, 1, 3), ("minecraft:echo_shard", 1, 1, 1)],
    "selene": [(f"{NS}:helium_pearl", 12, 2, 6), (f"{NS}:meteor_plating", 2, 1, 1), ("minecraft:iron_ingot", 8, 3, 7),
               ("minecraft:cooked_beef", 8, 2, 5), ("minecraft:diamond", 3, 1, 3)],
}
for k, entries in RUIN_LOOT.items():
    w(f"data/{NS}/loot_table/chests/{k}_ruin.json", {"type": "minecraft:chest", "pools": [pool(entries, 3, 6)]})

WEATHER = {
    "sylvara": [("spore_storm", "Tempête de spores", "Spore storm", "Une tempête de spores toxiques se lève ! Mettez-vous à l'abri.", "Toxic spore storm incoming! Take cover."),
                ("acid_rain", "Pluie acide", "Acid rain", "Une pluie acide commence à tomber. Protégez votre tête.", "Acid rain is starting. Cover your head.")],
    "cryon": [("blizzard", "Blizzard", "Blizzard", "Un blizzard s'abat sur Cryon ! Cherchez un abri.", "A blizzard hits Cryon! Find shelter."),
              ("aurora", "Aurore polaire", "Polar aurora", "Une aurore polaire illumine le ciel. L'air est apaisant.", "A polar aurora lights up the sky. The air is soothing.")],
    "pyrax": [("eruption", "Éruption volcanique", "Volcanic eruption", "ÉRUPTION ! Des bombes de lave tombent du ciel !", "ERUPTION! Lava bombs are raining down!"),
              ("ash_storm", "Tempête de cendres", "Ash storm", "Une tempête de cendres réduit la visibilité.", "An ash storm reduces visibility.")],
    "thalassa": [("electric_storm", "Orage électrique", "Electric storm", "Un orage électrique gronde. Quittez l'eau !", "An electric storm rumbles. Get out of the water!"),
                 ("glow_tide", "Marée lumineuse", "Glowing tide", "Une marée lumineuse illumine l'océan.", "A glowing tide lights up the ocean.")],
    "aridia": [("sandstorm", "Tempête de sable", "Sandstorm", "Un mur de sable arrive ! Mettez-vous à l'abri.", "A wall of sand is coming! Take cover."),
               ("heatwave", "Canicule", "Heatwave", "La canicule s'installe. Restez à l'ombre ou dans l'eau.", "A heatwave sets in. Stay in the shade.")],
    "umbra": [("eclipse", "Éclipse", "Eclipse", "L'éclipse commence. Restez près de la lumière.", "The eclipse begins. Stay near a light."),
              ("starfall", "Pluie d'étoiles", "Starfall", "Des étoiles filantes traversent le ciel. La chance vous sourit.", "Shooting stars cross the sky. Luck is with you.")],
    "selene": [("meteor_shower", "Pluie de météores", "Meteor shower", "ALERTE : pluie de météores ! Abritez-vous.", "ALERT: meteor shower! Take cover."),
               ("solar_flare", "Éruption solaire", "Solar flare", "Éruption solaire : les radiations frappent à découvert.", "Solar flare: radiation hits the open ground.")],
}
for k, evs in WEATHER.items():
    for eid, fr, en, mfr, men in evs:
        lang_fr[f"weather.{NS}.{k}.{eid}.start"] = mfr
        lang_en[f"weather.{NS}.{k}.{eid}.start"] = men
        lang_fr[f"weather.{NS}.{k}.{eid}.warn"] = f"{fr} en approche..."
        lang_en[f"weather.{NS}.{k}.{eid}.warn"] = f"{en} approaching..."
        lang_fr[f"weather.{NS}.{k}.{eid}.end"] = f"{fr} : terminé."
        lang_en[f"weather.{NS}.{k}.{eid}.end"] = f"{en}: over."
w("data/spacecraft/tags/item/ice_sources.json", {"replace": False, "values": [f"{NS}:cryo_ice"]})
w(f"assets/{NS}/lang/fr_fr.json", lang_fr)
w(f"assets/{NS}/lang/en_us.json", lang_en)
print("OK", len(BLOCKS), "blocs,", len(PLANETS), "planètes")

import runpy  # titans, briques, lampes et objets
runpy.run_path(os.path.join(os.path.dirname(os.path.abspath(__file__)), "gen_contenu.py"))
