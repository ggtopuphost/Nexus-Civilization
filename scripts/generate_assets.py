#!/usr/bin/env python3
"""
Deterministic original asset generator for NEXUS INDUSTRIES X (Minecraft 26.2).
Reads directly from MachineSpec.java so every registered block, item, recipe,
model, blockstate, loot table, and lang entry matches the live Java codebase 1:1.
"""
import hashlib
import json
import math
import os
import re
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path("/home/antigravity/nexus-industries-x")
RES = ROOT / "src" / "main" / "resources"
ASSETS = RES / "assets" / "nexusindustries"
DATA = RES / "data" / "nexusindustries"
MODRINTH = ROOT / "modrinth"

RESOURCE_BLOCKS = [
    ("titanium_ore", "Titanium Ore", (120, 128, 140), (190, 225, 255)),
    ("deepslate_titanium_ore", "Deepslate Titanium Ore", (68, 72, 82), (170, 215, 255)),
    ("uranium_ore", "Uranium Ore", (112, 118, 112), (80, 245, 95)),
    ("deepslate_uranium_ore", "Deepslate Uranium Ore", (60, 66, 62), (75, 235, 90)),
    ("steel_block", "Steel Block", (96, 108, 122), (155, 172, 192)),
]

STANDALONE_ITEMS = {
    "steel_ingot": ("Steel Ingot", "ingot", (140, 154, 170), (210, 222, 235)),
    "steel_plate": ("Steel Plate", "plate", (120, 136, 152), (195, 210, 226)),
    "iron_plate": ("Iron Plate", "plate", (180, 184, 190), (235, 238, 242)),
    "copper_plate": ("Copper Plate", "plate", (196, 112, 72), (242, 165, 118)),
    "gold_plate": ("Gold Plate", "plate", (222, 178, 48), (255, 235, 120)),
    "bronze_ingot": ("Bronze Ingot", "ingot", (182, 126, 68), (232, 182, 116)),
    "titanium_ingot": ("Titanium Ingot", "ingot", (130, 175, 212), (215, 240, 255)),
    "titanium_plate": ("Titanium Plate", "plate", (118, 165, 204), (205, 236, 255)),
    "iron_dust": ("Iron Dust", "dust", (165, 165, 172), (220, 224, 230)),
    "copper_dust": ("Copper Dust", "dust", (190, 105, 65), (240, 160, 110)),
    "gold_dust": ("Gold Dust", "dust", (215, 175, 42), (255, 230, 105)),
    "coal_dust": ("Coal Dust", "dust", (36, 38, 44), (82, 86, 98)),
    "silica_dust": ("Silica Dust", "dust", (195, 205, 212), (242, 248, 255)),
    "titanium_dust": ("Titanium Dust", "dust", (132, 178, 215), (210, 240, 255)),
    "uranium_dust": ("Uranium Dust", "dust", (68, 196, 82), (140, 255, 145)),
    "copper_coil": ("Copper Coil", "coil", (198, 108, 62), (250, 175, 110)),
    "machine_casing": ("Machine Casing", "casing", (74, 86, 102), (56, 189, 248)),
    "carbon_composite": ("Carbon Composite", "plate", (44, 48, 58), (98, 114, 136)),
    "superconductor": ("Superconductor", "coil", (34, 211, 238), (195, 250, 255)),
    "basic_circuit": ("Basic Circuit", "circuit", (22, 132, 88), (245, 192, 66)),
    "advanced_circuit": ("Advanced Circuit", "circuit", (26, 96, 182), (56, 218, 255)),
    "nano_circuit": ("Nano Circuit", "circuit", (92, 54, 176), (225, 140, 255)),
    "quantum_chip": ("Quantum Chip", "chip", (18, 168, 192), (185, 255, 250)),
    "robot_chassis": ("Robot Chassis", "casing", (190, 74, 128), (245, 185, 215)),
    "uranium_cell": ("Uranium Fuel Cell", "cell", (48, 190, 74), (165, 255, 130)),
    "deuterium_cell": ("Deuterium Cell", "cell", (92, 118, 242), (190, 215, 255)),
    "antimatter_cell": ("Antimatter Cell", "cell", (210, 56, 224), (255, 185, 255)),
    "coolant_cell": ("Coolant Cell", "cell", (14, 165, 210), (175, 242, 255)),
    "rocket_hull": ("Rocket Hull", "plate", (210, 218, 228), (245, 110, 62)),
    "thruster_module": ("Thruster Module", "thruster", (90, 100, 116), (255, 165, 45)),
    "lunar_regolith": ("Lunar Regolith", "dust", (140, 146, 158), (205, 210, 222)),
    "asteroid_ore": ("Asteroid Ore", "dust", (118, 108, 132), (185, 155, 225)),
    "helium3_pellet": ("Helium-3 Pellet", "chip", (56, 189, 248), (255, 240, 130)),
    "nexus_manual": ("NEXUS Field Manual", "book", (18, 48, 76), (56, 212, 248)),
    "creator_tablet": ("NEXUS Creator Tablet", "tablet", (30, 41, 59), (168, 85, 247)),
    "engineer_wrench": ("Engineer Wrench", "wrench", (148, 163, 184), (245, 158, 11)),
    "diagnostic_scanner": ("Diagnostic Scanner", "tablet", (28, 52, 68), (16, 185, 129)),
    "fuel_canister": ("Fuel Canister", "cell", (212, 130, 24), (255, 225, 95)),
    "rocket_kit": ("Orbital Rocket Kit", "rocket", (226, 232, 240), (56, 189, 248)),
}

CATEGORY_PALETTES = {
    "MECHANICAL": ((96, 86, 74), (217, 119, 6), (251, 191, 36)),
    "INDUSTRIAL": ((82, 88, 98), (234, 88, 12), (245, 158, 11)),
    "ELECTRICAL": ((54, 68, 86), (14, 165, 233), (125, 211, 252)),
    "LOGISTICS": ((64, 78, 82), (16, 185, 129), (110, 231, 183)),
    "AUTOMATION": ((58, 76, 74), (20, 184, 166), (94, 234, 212)),
    "COMPUTING": ((40, 46, 74), (99, 102, 241), (165, 180, 252)),
    "ROBOTICS": ((64, 48, 66), (236, 72, 153), (249, 168, 212)),
    "ENERGY_SCIENCE": ((58, 64, 58), (245, 158, 11), (134, 239, 172)),
    "QUANTUM": ((44, 38, 72), (139, 92, 246), (45, 212, 191)),
    "SPACE": ((48, 58, 74), (56, 189, 248), (226, 232, 240)),
    "GALACTIC": ((28, 36, 56), (34, 211, 238), (217, 70, 239)),
}


def ensure_dirs():
    for d in [
        ASSETS / "textures" / "block",
        ASSETS / "textures" / "item",
        ASSETS / "models" / "block",
        ASSETS / "models" / "item",
        ASSETS / "blockstates",
        ASSETS / "items",
        ASSETS / "lang",
        DATA / "recipe",
        DATA / "loot_table" / "blocks",
        DATA / "dimension_type",
        DATA / "dimension",
        MODRINTH,
    ]:
        d.mkdir(parents=True, exist_ok=True)


def seed_bytes(name: str) -> bytes:
    return hashlib.sha256(name.encode("utf-8")).digest()


def clamp(v):
    return max(0, min(255, int(v)))


def shade(rgb, delta):
    return (clamp(rgb[0] + delta), clamp(rgb[1] + delta), clamp(rgb[2] + delta), 255)


def parse_machine_specs():
    src = (ROOT / "src/main/java/com/nexusindustries/x/core/MachineSpec.java").read_text(encoding="utf-8")
    specs = []
    # Match each m(...) invocation block
    pattern = re.compile(
        r'm\("([^"]+)",\s*"([^"]+)",\s*MachineCategory\.([A-Z_]+),\s*TechTier\.(TIER_\d+),\s*"([^"]+)",\s*"([^"]+)",.*?'
        r'List\.of\(([^)]*)\)(?:,\s*(.*?))?\)\s*[,)]',
        re.S,
    )
    # Simpler reliable splitter on '\n\t\t\tm("'
    chunks = src.split('\n\t\t\tm("')
    for chunk in chunks[1:]:
        head = re.match(
            r'([^"]+)",\s*"([^"]+)",\s*MachineCategory\.([A-Z_]+),\s*TechTier\.(TIER_\d+),\s*"([^"]+)",\s*"([^"]+)"',
            chunk,
        )
        if not head:
            continue
        mid, name, cat, tier, req, mtype = head.groups()
        # Extract recipe pattern (last List.of with 3 strings)
        all_lists = re.findall(r'List\.of\(([^)]*)\)', chunk)
        pat_raw = all_lists[-1] if all_lists else ""
        pat = re.findall(r'"([^"]*)"', pat_raw)
        # Extract recipe key pairs after the last List.of(...)
        tail = chunk[chunk.rfind('List.of('):]
        tail_after = tail[tail.find(')') + 1:]
        tail_after = tail_after.split(');')[0]
        kv_items = re.findall(r'"([^"]*)"', tail_after)
        recipe_key = {}
        for i in range(0, len(kv_items) - 1, 2):
            recipe_key[kv_items[i]] = kv_items[i + 1]
        specs.append({
            "id": mid,
            "name": name,
            "category": cat,
            "tier": tier,
            "type": mtype,
            "pattern": pat if len(pat) == 3 else [],
            "key": recipe_key,
        })
    return specs


def make_ore_texture(name, base, vein, is_metal_block=False):
    img = Image.new("RGBA", (16, 16), base + (255,))
    draw = ImageDraw.Draw(img)
    sb = seed_bytes(name)
    for y in range(16):
        for x in range(16):
            n = (sb[(x * 3 + y * 5) % 32] % 21) - 10
            img.putpixel((x, y), shade(base, n))
    if is_metal_block:
        draw.rectangle([0, 0, 15, 15], outline=shade(base, -28))
        draw.rectangle([1, 1, 14, 14], outline=shade(vein, -8))
        draw.line([2, 13, 13, 2], fill=shade(vein, 16))
        for rx, ry in [(2, 2), (13, 2), (2, 13), (13, 13)]:
            img.putpixel((rx, ry), shade(vein, 30))
    else:
        for i in range(7):
            ox = 2 + (sb[i * 2] % 11)
            oy = 2 + (sb[i * 2 + 1] % 11)
            img.putpixel((ox, oy), vein + (255,))
            if ox + 1 < 15:
                img.putpixel((ox + 1, oy), shade(vein, -24))
            if oy + 1 < 15:
                img.putpixel((ox, oy + 1), shade(vein, 18))
    return img


def make_machine_textures(spec):
    mid = spec["id"]
    cat = spec["category"]
    base, accent, glow = CATEGORY_PALETTES.get(cat, ((80, 88, 96), (56, 189, 248), (200, 240, 255)))
    sb = seed_bytes(mid)
    # Deterministic slight tint per machine so every single block is visually unique!
    jitter = ((sb[0] % 19) - 9, (sb[1] % 19) - 9, (sb[2] % 19) - 9)
    base = (clamp(base[0] + jitter[0]), clamp(base[1] + jitter[1]), clamp(base[2] + jitter[2]))
    accent = (clamp(accent[0] + (sb[3] % 25) - 12), clamp(accent[1] + (sb[4] % 25) - 12), clamp(accent[2] + (sb[5] % 25) - 12))

    # Side texture (industrial paneled casing with rivets + vents + unique accent band)
    side = Image.new("RGBA", (16, 16), shade(base, 0))
    d = ImageDraw.Draw(side)
    for y in range(16):
        for x in range(16):
            side.putpixel((x, y), shade(base, (sb[(x + y * 7) % 32] % 11) - 5))
    d.rectangle([0, 0, 15, 15], outline=shade(base, -34))
    d.rectangle([1, 1, 14, 14], outline=shade(base, 18))
    # Corner rivets
    for rx, ry in [(2, 2), (13, 2), (2, 13), (13, 13)]:
        side.putpixel((rx, ry), shade(glow, -10))
    band_y = 6 + (sb[6] % 4)
    d.line([2, band_y, 13, band_y], fill=accent + (255,))
    # Vent slits
    if sb[7] % 2 == 0:
        for vy in (4, 11):
            d.line([4, vy, 11, vy], fill=shade(base, -38))
    else:
        for vx in (4, 11):
            d.line([vx, 4, vx, 11], fill=shade(base, -38))

    # Top texture (top hatch / coil / port / exhaust)
    top = side.copy()
    dt = ImageDraw.Draw(top)
    dt.rectangle([3, 3, 12, 12], fill=shade(base, -18), outline=shade(accent, -10))
    dt.rectangle([6, 6, 9, 9], fill=accent + (255,))

    # Front texture (distinct motif per machine archetype!)
    front = side.copy()
    df = ImageDraw.Draw(front)
    if "gear" in mid:
        df.ellipse([2, 2, 13, 13], fill=shade(accent, -25), outline=glow + (255,))
        df.ellipse([5, 5, 10, 10], fill=shade(base, -30), outline=accent + (255,))
        for (x1, y1, x2, y2) in [(7, 1, 8, 14), (1, 7, 14, 8)]:
            df.line([x1, y1, x2, y2], fill=glow + (255,))
    elif "shaft" in mid or "bearing" in mid:
        df.rectangle([1, 5, 14, 10], fill=shade(base, 26), outline=shade(base, -30))
        df.rectangle([5, 2, 10, 13], fill=accent + (255,), outline=glow + (255,))
    elif "cable" in mid or "connector" in mid:
        df.rectangle([5, 0, 10, 15], fill=accent + (255,), outline=shade(accent, -45))
        df.rectangle([0, 5, 15, 10], fill=accent + (255,), outline=shade(accent, -45))
        df.rectangle([6, 6, 9, 9], fill=glow + (255,))
    elif "pipe" in mid or "pump" in mid:
        df.rectangle([4, 4, 11, 11], fill=(14, 116, 144, 255), outline=(103, 232, 249, 255))
        df.rectangle([6, 6, 9, 9], fill=(165, 243, 252, 255))
    elif "tank" in mid:
        df.rectangle([3, 2, 12, 13], fill=(18, 42, 62, 255), outline=accent + (255,))
        df.rectangle([4, 6, 11, 12], fill=(6, 182, 212, 255))
        df.line([5, 3, 5, 11], fill=(220, 248, 255, 255))
    elif "battery" in mid or "capacitor" in mid or "storage_facility" in mid:
        df.rectangle([3, 3, 12, 12], fill=(18, 28, 38, 255), outline=accent + (255,))
        for by in (5, 7, 9, 11):
            col = glow if by >= 7 else shade(base, -10)
            df.line([5, by, 10, by], fill=col + (255,) if len(col) == 3 else col)
    elif "display" in mid or "terminal" in mid or "computer" in mid or "panel" in mid or "monitor" in mid:
        df.rectangle([2, 2, 13, 11], fill=(10, 18, 32, 255), outline=accent + (255,))
        df.line([4, 4, 10, 4], fill=glow + (255,))
        df.line([4, 6, 12, 6], fill=accent + (255,))
        df.line([4, 8, 8, 8], fill=(16, 185, 129, 255))
        df.rectangle([3, 12, 12, 13], fill=shade(base, -25))
    elif "reactor" in mid or "high_energy" in mid or "antimatter" in mid or "civilization" in mid:
        df.rectangle([2, 2, 13, 13], fill=(14, 12, 24, 255), outline=accent + (255,))
        df.ellipse([4, 4, 11, 11], fill=glow + (255,), outline=(255, 255, 255, 255))
        df.ellipse([6, 6, 9, 9], fill=(255, 255, 255, 255))
    elif "solar" in mid or "dyson" in mid:
        df.rectangle([1, 2, 14, 13], fill=(12, 34, 82, 255), outline=glow + (255,))
        for sx in (5, 10):
            df.line([sx, 2, sx, 13], fill=(56, 189, 248, 255))
        df.line([1, 7, 14, 7], fill=(56, 189, 248, 255))
    elif "conveyor" in mid or "elevator" in mid:
        df.rectangle([1, 2, 14, 13], fill=(32, 36, 42, 255), outline=accent + (255,))
        for y in (4, 8, 12):
            df.line([3, y, 7, y - 2], fill=glow + (255,))
            df.line([8, y - 2, 12, y], fill=glow + (255,))
    elif "robot" in mid or "drone" in mid or "ai_core" in mid:
        df.rectangle([2, 2, 13, 13], fill=(24, 18, 34, 255), outline=accent + (255,))
        df.rectangle([4, 5, 6, 7], fill=glow + (255,))
        df.rectangle([9, 5, 11, 7], fill=glow + (255,))
        df.line([5, 10, 10, 10], fill=accent + (255,))
    elif "launch" in mid or "rocket" in mid or "warp" in mid or "orbital" in mid:
        df.rectangle([2, 2, 13, 13], fill=(20, 28, 46, 255), outline=accent + (255,))
        df.polygon([(7, 3), (11, 11), (4, 11)], fill=glow + (255,), outline=(255, 255, 255, 255))
    else:
        # Unique geometric industrial emblem per machine ID
        df.rectangle([3, 3, 12, 12], fill=shade(base, -26), outline=accent + (255,))
        ox = 5 + (sb[8] % 3)
        oy = 5 + (sb[9] % 3)
        df.rectangle([ox, oy, ox + 3, oy + 3], fill=glow + (255,))
        df.line([3, 7, 12, 7], fill=accent + (255,))

    # Distinct status indicator pixel (top right) using tier hue
    tier_colors = {
        "TIER_1": (148, 163, 184), "TIER_2": (217, 119, 6), "TIER_3": (14, 165, 233),
        "TIER_4": (16, 185, 129), "TIER_5": (99, 102, 241), "TIER_6": (236, 72, 153),
        "TIER_7": (245, 158, 11), "TIER_8": (139, 92, 246), "TIER_9": (56, 189, 248),
        "TIER_10": (34, 211, 238),
    }
    tc = tier_colors.get(spec["tier"], (56, 189, 248))
    front.putpixel((13, 2), tc + (255,))
    front.putpixel((12, 2), tc + (255,))
    return front, side, top


def make_item_texture(iid, kind, base, glow):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    if kind == "ingot":
        d.polygon([(3, 10), (7, 5), (13, 6), (12, 11), (6, 12)], fill=base + (255,), outline=shade(base, -55))
        d.line([6, 7, 11, 7], fill=glow + (255,))
    elif kind == "plate":
        d.rectangle([2, 3, 13, 12], fill=base + (255,), outline=shade(base, -55))
        d.rectangle([3, 4, 12, 11], outline=glow + (255,))
        for rx, ry in [(4, 5), (11, 5), (4, 10), (11, 10)]:
            img.putpixel((rx, ry), shade(base, -40))
    elif kind == "dust":
        d.polygon([(7, 4), (12, 10), (11, 13), (4, 13), (3, 10)], fill=base + (255,), outline=shade(base, -45))
        for px, py in [(6, 8), (8, 7), (9, 10), (5, 11), (7, 11)]:
            img.putpixel((px, py), glow + (255,))
    elif kind == "coil":
        d.ellipse([2, 3, 13, 12], fill=base + (255,), outline=shade(base, -50))
        d.ellipse([5, 5, 10, 10], fill=(0, 0, 0, 0), outline=glow + (255,))
        d.line([3, 7, 12, 7], fill=glow + (255,))
    elif kind == "circuit":
        d.rectangle([2, 2, 13, 13], fill=base + (255,), outline=shade(base, -45))
        d.rectangle([6, 6, 9, 9], fill=(24, 28, 36, 255), outline=glow + (255,))
        d.line([2, 5, 5, 5], fill=glow + (255,))
        d.line([10, 10, 13, 10], fill=glow + (255,))
        d.line([5, 10, 5, 13], fill=glow + (255,))
    elif kind == "chip":
        d.rectangle([3, 3, 12, 12], fill=(20, 28, 40, 255), outline=glow + (255,))
        d.rectangle([5, 5, 10, 10], fill=base + (255,))
        for p in (4, 7, 10):
            img.putpixel((p, 2), glow + (255,))
            img.putpixel((p, 13), glow + (255,))
            img.putpixel((2, p), glow + (255,))
            img.putpixel((13, p), glow + (255,))
    elif kind == "cell":
        d.rectangle([5, 1, 10, 14], fill=(42, 48, 56, 255), outline=(148, 163, 184, 255))
        d.rectangle([6, 3, 9, 12], fill=base + (255,))
        d.line([7, 4, 7, 11], fill=glow + (255,))
    elif kind == "casing":
        d.rectangle([2, 2, 13, 13], fill=base + (255,), outline=shade(base, -45))
        d.rectangle([4, 4, 11, 11], outline=glow + (255,))
    elif kind == "book":
        d.rectangle([3, 1, 13, 14], fill=base + (255,), outline=glow + (255,))
        d.line([4, 1, 4, 14], fill=shade(base, -25))
        d.rectangle([6, 5, 11, 8], fill=glow + (255,))
        d.line([6, 10, 11, 10], fill=(226, 232, 240, 255))
    elif kind == "tablet":
        d.rectangle([2, 3, 13, 12], fill=(20, 24, 34, 255), outline=(148, 163, 184, 255))
        d.rectangle([3, 4, 12, 11], fill=base + (255,))
        d.line([4, 6, 10, 6], fill=glow + (255,))
        d.line([4, 8, 8, 8], fill=glow + (255,))
    elif kind == "wrench":
        d.line([3, 12, 10, 5], fill=base + (255,), width=2)
        d.ellipse([8, 1, 14, 7], fill=glow + (255,), outline=shade(glow, -45))
        d.rectangle([10, 2, 13, 4], fill=(0, 0, 0, 0))
    elif kind == "thruster":
        d.polygon([(5, 2), (10, 2), (12, 11), (3, 11)], fill=base + (255,), outline=shade(base, -45))
        d.polygon([(5, 11), (10, 11), (8, 15), (7, 15)], fill=glow + (255,))
    elif kind == "rocket":
        d.polygon([(8, 1), (11, 7), (11, 12), (5, 12), (5, 7)], fill=base + (255,), outline=(71, 85, 105, 255))
        d.polygon([(6, 12), (10, 12), (8, 15)], fill=(249, 115, 22, 255))
        d.rectangle([7, 5, 8, 7], fill=glow + (255,))
    return img


def make_icon():
    img = Image.new("RGBA", (256, 256), (10, 16, 28, 255))
    d = ImageDraw.Draw(img)
    # Subtle radial grid glow
    for r in range(120, 10, -4):
        alpha = int(28 * (1 - r / 120))
        d.ellipse([128 - r, 128 - r, 128 + r, 128 + r], fill=(14, 65 + alpha, 110 + alpha, 255))
    # Outer cyan/amber frame
    d.rounded_rectangle([12, 12, 244, 244], radius=28, outline=(56, 189, 248, 255), width=6)
    d.rounded_rectangle([24, 24, 232, 232], radius=20, outline=(30, 64, 96, 255), width=3)
    # Hexagon core
    pts = []
    for i in range(6):
        ang = math.radians(60 * i - 30)
        pts.append((128 + 76 * math.cos(ang), 118 + 76 * math.sin(ang)))
    d.polygon(pts, fill=(14, 28, 48, 255), outline=(34, 211, 238, 255))
    d.line(pts + [pts[0]], fill=(34, 211, 238, 255), width=5)
    # Stylized 'N' + X industrial mark
    d.polygon([(92, 154), (92, 82), (108, 82), (144, 132), (144, 82), (160, 82), (160, 154), (144, 154), (108, 104), (108, 154)],
              fill=(248, 250, 252, 255))
    d.line([86, 168, 170, 168], fill=(245, 158, 11, 255), width=5)
    # Bottom label
    try:
        font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 22)
    except Exception:
        font = ImageFont.load_default()
    d.text((128, 214), "NEXUS X", fill=(56, 189, 248, 255), font=font, anchor="mm")
    img.save(ASSETS / "icon.png")


def make_modrinth_banner(machine_count, item_count):
    img = Image.new("RGBA", (1280, 420), (8, 13, 24, 255))
    d = ImageDraw.Draw(img)
    for x in range(0, 1280, 40):
        d.line([(x, 0), (x, 420)], fill=(18, 30, 48, 255), width=1)
    for y in range(0, 420, 40):
        d.line([(0, y), (1280, y)], fill=(18, 30, 48, 255), width=1)
    d.rectangle([0, 0, 1280, 6], fill=(34, 211, 238, 255))
    d.rectangle([0, 414, 1280, 420], fill=(245, 158, 11, 255))
    icon = Image.open(ASSETS / "icon.png").resize((220, 220))
    img.paste(icon, (80, 100), icon)
    try:
        f_title = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 58)
        f_sub = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 26)
        f_badge = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 20)
    except Exception:
        f_title = f_sub = f_badge = ImageFont.load_default()
    d.text((345, 115), "NEXUS INDUSTRIES X", fill=(248, 250, 252, 255), font=f_title)
    d.text((348, 192), "BUILD. AUTOMATE. INNOVATE. TRANSCEND.", fill=(56, 189, 248, 255), font=f_sub)
    d.text((348, 240), f"Minecraft 26.2  •  Fabric  •  {machine_count} Machines  •  {item_count} Items  •  50 Tech Systems",
           fill=(203, 213, 225, 255), font=f_badge)
    badges = [("Mechanical Engine", (217, 119, 6)), ("Electrical Grids", (14, 165, 233)),
              ("Field Manual + Ponder", (16, 185, 129)), ("Creator Engine", (168, 85, 247))]
    bx = 348
    for label, col in badges:
        bw = 200
        d.rounded_rectangle([bx, 290, bx + bw, 330], radius=8, fill=col + (45,), outline=col + (255,), width=2)
        d.text((bx + bw // 2, 310), label, fill=(248, 250, 252, 255), font=f_badge, anchor="mm")
        bx += bw + 14
    img.save(MODRINTH / "banner.png")


def write_json(path: Path, data: dict):
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def write_loot_table(bid: str):
    write_json(DATA / "loot_table" / "blocks" / f"{bid}.json", {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1.0,
            "conditions": [{"condition": "minecraft:survives_explosion"}],
            "entries": [{"type": "minecraft:item", "name": f"nexusindustries:{bid}"}],
        }],
        "random_sequence": f"nexusindustries:blocks/{bid}",
    })


def write_dimensions():
    write_json(DATA / "dimension_type" / "orbital_station.json", {
        "ambient_light": 0.45,
        "attributes": {
            "minecraft:gameplay/bed_rule": {
                "can_set_spawn": "never",
                "can_sleep": "never",
                "explodes": False,
            },
            "minecraft:gameplay/respawn_anchor_works": False,
            "minecraft:visual/ambient_light_color": "#4f6280",
            "minecraft:visual/fog_color": "#050914",
            "minecraft:visual/sky_color": "#02050d",
            "minecraft:visual/sky_light_color": "#b7d6ff",
            "minecraft:visual/sky_light_factor": 0.85,
        },
        "coordinate_scale": 1.0,
        "default_clock": "minecraft:the_end",
        "has_ceiling": False,
        "has_ender_dragon_fight": False,
        "has_fixed_time": True,
        "has_skylight": True,
        "height": 256,
        "infiniburn": "#minecraft:infiniburn_end",
        "logical_height": 256,
        "min_y": 0,
        "monster_spawn_block_light_limit": 0,
        "monster_spawn_light_level": 0,
        "skybox": "end",
        "timelines": "#minecraft:in_end",
    })
    write_json(DATA / "dimension" / "orbital_station.json", {
        "type": "nexusindustries:orbital_station",
        "generator": {
            "type": "minecraft:flat",
            "settings": {
                "biome": "minecraft:the_void",
                "features": False,
                "lakes": False,
                "layers": [],
            },
        },
    })


def write_material_recipes():
    shaped = [
        ("steel_ingot", ["   ", "IC ", "   "], {"I": "minecraft:iron_ingot", "C": "minecraft:coal"}, 2),
        ("bronze_ingot", ["   ", "CI ", "   "], {"C": "minecraft:copper_ingot", "I": "minecraft:iron_ingot"}, 2),
        ("steel_plate", ["   ", "SS ", "   "], {"S": "nexusindustries:steel_ingot"}, 1),
        ("iron_plate", ["   ", "II ", "   "], {"I": "minecraft:iron_ingot"}, 1),
        ("copper_plate", ["   ", "CC ", "   "], {"C": "minecraft:copper_ingot"}, 1),
        ("gold_plate", ["   ", "GG ", "   "], {"G": "minecraft:gold_ingot"}, 1),
        ("titanium_plate", ["   ", "TT ", "   "], {"T": "nexusindustries:titanium_ingot"}, 1),
        ("titanium_ingot", ["   ", "SIQ", "   "], {"S": "nexusindustries:steel_ingot", "I": "minecraft:iron_ingot", "Q": "minecraft:quartz"}, 1),
        ("copper_coil", ["CCC", "CIC", "CCC"], {"C": "minecraft:copper_ingot", "I": "minecraft:iron_ingot"}, 2),
        ("machine_casing", ["PPP", "P P", "PPP"], {"P": "nexusindustries:steel_plate"}, 1),
        ("carbon_composite", ["CSC", "SSS", "CSC"], {"C": "minecraft:coal", "S": "nexusindustries:steel_ingot"}, 2),
        ("superconductor", ["TCT", "CRC", "TCT"], {"T": "nexusindustries:titanium_ingot", "C": "nexusindustries:carbon_composite", "R": "minecraft:redstone"}, 2),
        ("basic_circuit", ["RCR", "SPS", "RCR"], {"R": "minecraft:redstone", "C": "minecraft:copper_ingot", "S": "nexusindustries:steel_plate", "P": "minecraft:quartz"}, 2),
        ("advanced_circuit", ["GCG", "RBR", "GCG"], {"G": "minecraft:gold_ingot", "C": "nexusindustries:copper_coil", "R": "minecraft:redstone", "B": "nexusindustries:basic_circuit"}, 2),
        ("nano_circuit", ["TAT", "SCS", "TAT"], {"T": "nexusindustries:titanium_plate", "A": "nexusindustries:advanced_circuit", "S": "nexusindustries:carbon_composite", "C": "nexusindustries:superconductor"}, 2),
        ("quantum_chip", ["SNS", "QDQ", "SNS"], {"S": "nexusindustries:superconductor", "N": "nexusindustries:nano_circuit", "Q": "minecraft:quartz", "D": "minecraft:diamond"}, 1),
        ("robot_chassis", ["PPP", "ABA", "P P"], {"P": "nexusindustries:titanium_plate", "A": "nexusindustries:advanced_circuit", "B": "nexusindustries:machine_casing"}, 1),
        ("uranium_cell", ["IUI", "IUI", "IUI"], {"I": "nexusindustries:steel_plate", "U": "minecraft:emerald"}, 1),
        ("deuterium_cell", ["IGI", "GCG", "IGI"], {"I": "nexusindustries:titanium_plate", "G": "minecraft:glass", "C": "minecraft:blue_ice"}, 1),
        ("coolant_cell", ["PGP", "GBG", "PGP"], {"P": "nexusindustries:steel_plate", "G": "minecraft:glass", "B": "minecraft:packed_ice"}, 1),
        ("antimatter_cell", ["SAS", "QDQ", "SAS"], {"S": "nexusindustries:superconductor", "A": "nexusindustries:quantum_chip", "Q": "nexusindustries:deuterium_cell", "D": "minecraft:nether_star"}, 1),
        ("rocket_hull", ["TTT", "PCP", "TTT"], {"T": "nexusindustries:titanium_plate", "P": "nexusindustries:steel_plate", "C": "nexusindustries:carbon_composite"}, 1),
        ("thruster_module", ["STS", "PFP", "S S"], {"S": "nexusindustries:steel_plate", "T": "nexusindustries:titanium_ingot", "P": "nexusindustries:copper_coil", "F": "minecraft:blaze_powder"}, 1),
        ("rocket_kit", [" H ", "HNH", " T "], {"H": "nexusindustries:rocket_hull", "N": "nexusindustries:navigation_computer", "T": "nexusindustries:thruster_module"}, 1),
        ("steel_block", ["SSS", "SSS", "SSS"], {"S": "nexusindustries:steel_ingot"}, 1),
        ("nexus_manual", [" I ", "IBI", " I "], {"I": "minecraft:iron_ingot", "B": "minecraft:book"}, 1),
        ("creator_tablet", ["GGG", "ICI", "III"], {"G": "minecraft:glass", "I": "nexusindustries:steel_plate", "C": "nexusindustries:basic_circuit"}, 1),
        ("engineer_wrench", [" S ", " SS", "I  "], {"S": "nexusindustries:steel_ingot", "I": "minecraft:iron_ingot"}, 1),
        ("diagnostic_scanner", [" G ", "RCR", " S "], {"G": "minecraft:glass", "R": "minecraft:redstone", "C": "nexusindustries:basic_circuit", "S": "nexusindustries:steel_plate"}, 1),
        ("fuel_canister", ["PPP", "PCP", "PPP"], {"P": "nexusindustries:steel_plate", "C": "minecraft:coal_block"}, 1),
    ]
    count = 0
    for out_id, pat, key, amt in shaped:
        write_json(DATA / "recipe" / f"{out_id}.json", {
            "type": "minecraft:crafting_shaped",
            "pattern": pat,
            "key": key,
            "result": {"id": f"nexusindustries:{out_id}", "count": amt},
        })
        count += 1

    smelting = [
        ("iron_ingot_from_dust", "nexusindustries:iron_dust", "minecraft:iron_ingot"),
        ("copper_ingot_from_dust", "nexusindustries:copper_dust", "minecraft:copper_ingot"),
        ("gold_ingot_from_dust", "nexusindustries:gold_dust", "minecraft:gold_ingot"),
        ("titanium_ingot_from_ore", "nexusindustries:titanium_ore", "nexusindustries:titanium_ingot"),
        ("titanium_ingot_from_dust", "nexusindustries:titanium_dust", "nexusindustries:titanium_ingot"),
        ("uranium_cell_from_ore", "nexusindustries:uranium_ore", "nexusindustries:uranium_cell"),
    ]
    for rname, ing, res in smelting:
        write_json(DATA / "recipe" / f"{rname}.json", {
            "type": "minecraft:smelting",
            "ingredient": ing,
            "result": {"id": res},
            "experience": 0.7,
            "cookingtime": 160,
        })
        count += 1
    return count


def main():
    ensure_dirs()
    lang = {
        "itemGroup.nexusindustries.nexus_tab": "NEXUS INDUSTRIES X",
        "key.category.nexusindustries": "NEXUS INDUSTRIES X",
        "key.nexusindustries.open_manual": "Open NEXUS Field Manual",
        "key.nexusindustries.open_creator": "Open NEXUS Creator Engine",
    }

    # Resource blocks
    for bid, bname, base, vein in RESOURCE_BLOCKS:
        tex = make_ore_texture(bid, base, vein, is_metal_block=(bid == "steel_block"))
        tex.save(ASSETS / "textures" / "block" / f"{bid}.png")
        write_json(ASSETS / "models" / "block" / f"{bid}.json", {
            "parent": "minecraft:block/cube_all",
            "textures": {"all": f"nexusindustries:block/{bid}"},
        })
        write_json(ASSETS / "blockstates" / f"{bid}.json", {
            "variants": {"": {"model": f"nexusindustries:block/{bid}"}},
        })
        write_json(ASSETS / "items" / f"{bid}.json", {
            "model": {"type": "minecraft:model", "model": f"nexusindustries:block/{bid}"},
        })
        write_loot_table(bid)
        lang[f"block.nexusindustries.{bid}"] = bname

    # Standalone items
    for iid, (iname, kind, base, glow) in STANDALONE_ITEMS.items():
        img = make_item_texture(iid, kind, base, glow)
        img.save(ASSETS / "textures" / "item" / f"{iid}.png")
        write_json(ASSETS / "models" / "item" / f"{iid}.json", {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"nexusindustries:item/{iid}"},
        })
        write_json(ASSETS / "items" / f"{iid}.json", {
            "model": {"type": "minecraft:model", "model": f"nexusindustries:item/{iid}"},
        })
        lang[f"item.nexusindustries.{iid}"] = iname

    # Machine blocks + recipes
    specs = parse_machine_specs()
    machine_recipes = 0
    for spec in specs:
        mid = spec["id"]
        front, side, top = make_machine_textures(spec)
        front.save(ASSETS / "textures" / "block" / f"{mid}_front.png")
        side.save(ASSETS / "textures" / "block" / f"{mid}.png")
        top.save(ASSETS / "textures" / "block" / f"{mid}_top.png")
        write_json(ASSETS / "models" / "block" / f"{mid}.json", {
            "parent": "minecraft:block/orientable",
            "textures": {
                "top": f"nexusindustries:block/{mid}_top",
                "front": f"nexusindustries:block/{mid}_front",
                "side": f"nexusindustries:block/{mid}",
            },
        })
        write_json(ASSETS / "blockstates" / f"{mid}.json", {
            "variants": {
                "facing=north": {"model": f"nexusindustries:block/{mid}"},
                "facing=east": {"model": f"nexusindustries:block/{mid}", "y": 90},
                "facing=south": {"model": f"nexusindustries:block/{mid}", "y": 180},
                "facing=west": {"model": f"nexusindustries:block/{mid}", "y": 270},
            }
        })
        write_json(ASSETS / "items" / f"{mid}.json", {
            "model": {"type": "minecraft:model", "model": f"nexusindustries:block/{mid}"},
        })
        write_loot_table(mid)
        lang[f"block.nexusindustries.{mid}"] = spec["name"]

        if spec["pattern"] and spec["key"]:
            write_json(DATA / "recipe" / f"{mid}.json", {
                "type": "minecraft:crafting_shaped",
                "pattern": spec["pattern"],
                "key": spec["key"],
                "result": {"id": f"nexusindustries:{mid}", "count": 1},
            })
            machine_recipes += 1

    mat_recipes = write_material_recipes()
    write_dimensions()
    write_json(ASSETS / "lang" / "en_us.json", lang)
    make_icon()
    make_modrinth_banner(len(specs), len(STANDALONE_ITEMS) + len(RESOURCE_BLOCKS) + len(specs))

    print(f"Generated assets successfully!")
    print(f"  Resource blocks : {len(RESOURCE_BLOCKS)}")
    print(f"  Machines        : {len(specs)} (with front/side/top textures each)")
    print(f"  Standalone items: {len(STANDALONE_ITEMS)}")
    print(f"  Machine recipes : {machine_recipes}")
    print(f"  Material recipes: {mat_recipes}")
    print(f"  Lang entries    : {len(lang)}")


if __name__ == "__main__":
    main()
