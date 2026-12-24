#!/usr/bin/env python3
"""Génère le relief propre à chaque planète (noise_settings + bruits).
Usage : python tools/gen_worldgen.py
Principe : une fonction H(x, z) donne l'altitude du sol ; la densité est positive sous H.
Après un changement, seuls les NOUVEAUX chunks sont concernés."""
import json, os

NS = "spacecraft_planets"
DATA = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "data", NS)

def w(path, data):
    p = os.path.join(DATA, path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)

# ------------------------------------------------------------- fonctions de densité
def T(t, **kw): return {"type": "minecraft:" + t, **kw}
def add(a, b): return T("add", argument1=a, argument2=b)
def mul(a, b): return T("mul", argument1=a, argument2=b)

def noise(name, octave, amps=(1.0,), y_scale=0.0):
    w(f"worldgen/noise/{name}.json", {"firstOctave": octave, "amplitudes": list(amps)})
    return T("noise", noise=f"{NS}:{name}", xz_scale=1.0, y_scale=y_scale)

def flat(a): return T("flat_cache", argument=T("cache_2d", argument=a))

def spline(coord, points):
    return T("spline", spline={"coordinate": coord,
             "points": [{"location": x, "value": float(y), "derivative": 0.0} for x, y in points]})

def density(height, overhang=None):
    # (H - y) / 128
    d = add(T("y_clamped_gradient", from_y=-64, to_y=320, from_value=0.5, to_value=-2.5),
            mul(1.0 / 128.0, flat(height)))
    return d if overhang is None else add(d, overhang)

# ------------------------------------------------------------- règles de surface
def block(name):
    n = name if ":" in name else "minecraft:" + name
    st = {"Name": n}
    if n.endswith(("basalt", "deepslate")):
        st["Properties"] = {"axis": "y"}
    if n.endswith("lava"):
        st["Properties"] = {"level": "0"}
    return T("block", result_state=st)

def when(cond, rule): return T("condition", if_true=cond, then_run=rule)
def seq(*rules): return T("sequence", sequence=list(rules))
def biome(*names): return T("biome", biome_is=[f"{NS}:{n}" for n in names])
def above(y): return T("y_above", anchor={"absolute": y}, surface_depth_multiplier=0, add_stone_depth=False)
def patch(name, lo, hi=10.0): return T("noise_threshold", noise=name, min_threshold=lo, max_threshold=hi)
FLOOR = T("stone_depth", offset=0, add_surface_depth=False, secondary_depth_range=0, surface_type="floor")
UNDER = T("stone_depth", offset=3, add_surface_depth=True, secondary_depth_range=0, surface_type="floor")
DRY = T("water", offset=-1, surface_depth_multiplier=0, add_stone_depth=False)

def gradient(name, low, high):
    return T("vertical_gradient", random_name=name, true_at_and_below=low, false_at_and_above=high)

def surface(top, under, extra=()):
    return seq(
        when(gradient("minecraft:bedrock_floor", {"above_bottom": 0}, {"above_bottom": 5}), block("bedrock")),
        *extra,
        when(FLOOR, top),
        when(UNDER, under),
        when(gradient("minecraft:deepslate", {"absolute": 0}, {"absolute": 8}), block("deepslate")),
    )

def settings(name, height, sea, rule, fluid="water", overhang=None, islands=None):
    d = density(height, overhang)
    router = {k: 0.0 for k in ("barrier", "continents", "depth", "erosion", "fluid_level_floodedness",
              "fluid_level_spread", "lava", "ridges", "vein_gap", "vein_ridged", "vein_toggle")}
    router["temperature"] = noise(f"{name}_temperature", -9, (1.5, 0.0, 1.0))
    router["vegetation"] = noise(f"{name}_humidity", -8, (1.0, 1.0))
    router["preliminary_surface_level"] = T("find_top_surface", density=density(height), cell_height=8,
                                            lower_bound=-64, upper_bound=256.0)
    if islands is not None:
        d = T("max", argument1=d, argument2=islands)
    router["final_density"] = T("interpolated", argument=d)
    w(f"worldgen/noise_settings/{name}.json", {
        "aquifers_enabled": False, "ore_veins_enabled": False, "disable_mob_generation": False,
        "legacy_random_source": False, "sea_level": sea,
        "default_block": {"Name": "minecraft:stone"},
        "default_fluid": {"Name": "minecraft:" + fluid, "Properties": {"level": "0"}},
        "noise": {"height": 384, "min_y": -64, "size_horizontal": 1, "size_vertical": 2},
        "noise_router": router, "spawn_target": [], "surface_rule": rule})

# ------------------------------------------------------------- SYLVARA : plateaux en terrasses, gorges, surplombs
terraces = spline(noise("sylvara_terraces", -8, (1.0, 0.5)), [
    (-1.0, 46), (-0.45, 58), (-0.3, 66), (-0.08, 69), (-0.01, 86), (0.17, 89), (0.24, 108), (0.4, 111), (0.47, 132), (1.2, 138)])
gorge = spline(T("abs", argument=noise("sylvara_gorge", -8)), [(0.0, -38), (0.025, -34), (0.06, 0), (1.5, 0)])
settings("sylvara",
    add(add(terraces, gorge), mul(5.0, noise("sylvara_detail", -5, (1.0, 0.5)))), 63,
    surface(
        seq(when(T("not", invert=DRY), block("clay")),
            when(biome("sylvara_marsh"), block("mud")),
            block(f"{NS}:sylvara_moss")),
        seq(when(patch("minecraft:surface", 0.25), block("mossy_cobblestone")), block("mud"))),
    overhang=mul(0.07, noise("sylvara_overhang", -5, (1.0, 1.0), y_scale=1.6)))

# ------------------------------------------------------------- CRYON : chaînes de pics acérés, crevasses
crest = spline(T("abs", argument=noise("cryon_crest", -8, (1.0, 0.5))), [(0.0, 105), (0.05, 72), (0.14, 30), (0.3, 0), (1.5, 0)])
ranges = spline(noise("cryon_ranges", -9), [(-1.5, 0.0), (-0.12, 0.0), (0.22, 1.0), (1.5, 1.0)])
crevasse = spline(T("abs", argument=noise("cryon_crevasse", -7)), [(0.0, -48), (0.014, -44), (0.028, 0), (1.5, 0)])
settings("cryon",
    add(add(add(70.0, mul(crest, ranges)), crevasse), mul(4.0, noise("cryon_detail", -5, (1.0, 0.5)))), 40,
    surface(
        seq(when(above(138), block("blue_ice")),
            when(biome("cryon_glacier"), block("packed_ice")),
            when(biome("cryon_aurora_basin"), block("snow_block")),
            when(patch("minecraft:surface", 0.35), block("blue_ice")),
            block(f"{NS}:cryon_frost")),
        block("packed_ice"),
        extra=(when(T("not", invert=above(20)), block("stone")),)))

# ------------------------------------------------------------- PYRAX : volcans à cratère de lave, mers de lave
volcano_noise = noise("pyrax_volcano", -8)
volcano = spline(volcano_noise, [(-1.5, 38), (-0.38, 46), (-0.25, 62), (0.18, 66), (0.34, 84), (0.55, 152),
                                 (0.6, 148), (0.64, 126), (1.5, 126)])
rivers = spline(T("abs", argument=noise("pyrax_rivers", -8)), [(0.0, -24), (0.025, -20), (0.055, 0), (1.5, 0)])
settings("pyrax",
    add(add(volcano, rivers), mul(4.0, noise("pyrax_detail", -4, (1.0, 1.0)))), 56,
    surface(
        seq(when(patch(f"{NS}:pyrax_volcano", 0.64), when(above(115), block("lava"))),
            when(above(138), block("magma_block")),
            when(above(96), block("blackstone")),
            when(biome("pyrax_obsidian_flats"), seq(when(patch("minecraft:surface", 0.2), block("obsidian")), block("blackstone"))),
            when(biome("pyrax_caldera"), seq(when(patch("minecraft:surface", 0.4), block("magma_block")), block(f"{NS}:pyrax_ash"))),
            when(biome("pyrax_sulfur_fields"), block(f"{NS}:sulfur_block")),
            block(f"{NS}:pyrax_ash")),
        block("basalt")),
    fluid="lava")

# ------------------------------------------------------------- THALASSA : océan profond, atolls, fosses
atolls = spline(noise("thalassa_atolls", -8, (1.0, 0.4)), [
    (-1.5, 4), (-0.5, 24), (-0.34, 62), (0.1, 74), (0.26, 90), (0.32, 101), (0.43, 102), (0.52, 86), (1.5, 80)])
trench = spline(T("abs", argument=noise("thalassa_trench", -9)), [(0.0, -46), (0.02, -40), (0.07, 0), (1.5, 0)])
settings("thalassa",
    add(add(atolls, trench), mul(5.0, noise("thalassa_detail", -5, (1.0, 0.5)))), 96,
    surface(
        seq(when(above(55), block(f"{NS}:thalassa_sand")),
            when(patch("minecraft:surface", 0.2), block("dark_prismarine")),
            block("prismarine")),
        block("sandstone")))

# ------------------------------------------------------------- ARIDIA : dunes, mesas à strates, canyons
mesas = spline(noise("aridia_mesas", -8, (1.0, 0.5)), [(-1.5, 68), (0.06, 70), (0.14, 96), (0.3, 98), (0.36, 120), (1.5, 124)])
dunes = spline(T("abs", argument=noise("aridia_dunes", -6)), [(0.0, 12), (0.07, 6), (0.22, 1), (1.5, 0)])
canyon = spline(T("abs", argument=noise("aridia_canyon", -8)), [(0.0, -44), (0.03, -38), (0.065, 0), (1.5, 0)])
def bedrock():
    return when(gradient("minecraft:bedrock_floor", {"above_bottom": 0}, {"above_bottom": 5}), block("bedrock"))
deep = when(gradient("minecraft:deepslate", {"absolute": 0}, {"absolute": 8}), block("deepslate"))
# Bandes de couleur visibles sur les falaises (de la plus haute à la plus basse).
strata = [(116, "red_terracotta"), (111, "white_terracotta"), (105, "orange_terracotta"), (99, "yellow_terracotta"),
          (92, "terracotta"), (86, "red_sandstone"), (80, "orange_terracotta"), (72, "terracotta")]
settings("aridia",
    add(add(add(mesas, dunes), canyon), mul(2.0, noise("aridia_detail", -4, (1.0, 0.5)))), -64,
    seq(bedrock(),
        when(FLOOR, seq(when(above(114), block("red_terracotta")),
                        when(biome("aridia_salt_flats"), block("calcite")),
                        when(biome("aridia_mesa"), when(above(88), block("red_sandstone"))),
                        block(f"{NS}:aridia_sand"))),
        when(UNDER, block("sandstone")),
        *[when(above(y), block(b)) for y, b in strata],
        deep))

# ------------------------------------------------------------- UMBRA : sol bas et sombre, îles flottantes
def y_gradient(from_y, to_y, a, b):
    return T("y_clamped_gradient", from_y=from_y, to_y=to_y, from_value=float(a), to_value=float(b))
band = T("min", argument1=y_gradient(104, 134, -1.2, 0.0), argument2=y_gradient(146, 168, 0.0, -1.2))
islands = add(add(noise("umbra_islands", -6, (1.0, 0.5), y_scale=1.4), -0.27), band)
spikes = spline(noise("umbra_spikes", -5), [(-1.5, 0), (0.3, 0), (0.45, 6), (0.65, 34), (1.5, 40)])
settings("umbra",
    add(add(add(56.0, mul(16.0, noise("umbra_ground", -7, (1.0, 0.5)))), spikes), mul(3.0, noise("umbra_detail", -4, (1.0, 1.0)))), -64,
    seq(bedrock(),
        when(FLOOR, seq(when(biome("umbra_wastes"), block("sculk")), block(f"{NS}:umbra_soil"))),
        when(UNDER, block("deepslate")),
        when(above(90), block("deepslate")),
        deep),
    islands=islands)

# ------------------------------------------------------------- SELENE : cratères à rebords, mers basses et hauts plateaux
maria = spline(noise("selene_maria", -9), [(-1.5, 58), (-0.15, 60), (0.05, 76), (1.5, 86)])
craters = spline(noise("selene_craters", -7), [(-1.5, 0), (0.2, 0), (0.31, 14), (0.4, -4), (0.55, -24), (1.5, -26)])
small = spline(noise("selene_pocks", -5), [(-1.5, 0), (0.28, 0), (0.38, 4), (0.48, -3), (0.68, -8), (1.5, -8)])
settings("selene",
    add(add(add(maria, craters), small), mul(2.0, noise("selene_detail", -4, (1.0, 0.5)))), -64,
    surface(
        seq(when(biome("selene_mare"), seq(when(patch("minecraft:surface", 0.15), block("smooth_basalt")), block("tuff"))),
            when(patch("minecraft:surface", 0.35), block("calcite")),
            block(f"{NS}:selene_regolith")),
        block("tuff")))

# Chaque dimension utilise son propre relief.
for planet in ("sylvara", "cryon", "pyrax", "thalassa", "aridia", "umbra", "selene"):
    p = os.path.join(DATA, "dimension", planet + ".json")
    with open(p, encoding="utf-8") as f:
        d = json.load(f)
    d["generator"]["settings"] = f"{NS}:{planet}"
    w(f"dimension/{planet}.json", d)
print("OK relief")
