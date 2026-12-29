#!/usr/bin/env python3
"""Auto-generates MACHINES.md and RECIPES.md directly from the live MachineSpec catalog and recipe JSONs."""
import json
import re
from pathlib import Path

ROOT = Path("/home/antigravity/nexus-industries-x")
RECIPES_DIR = ROOT / "src/main/resources/data/nexusindustries/recipe"

def parse_machines():
    src = (ROOT / "src/main/java/com/nexusindustries/x/core/MachineSpec.java").read_text(encoding="utf-8")
    out = []
    for chunk in src.split('\n\t\t\tm("')[1:]:
        m = re.match(
            r'([^"]+)",\s*"([^"]+)",\s*MachineCategory\.([A-Z_]+),\s*TechTier\.(TIER_\d+),\s*"([^"]+)",\s*"([^"]+)",\s*\n?\s*"([^"]+)",\s*"([^"]+)",\s*\n?\s*(\d+),\s*(\d+),\s*(-?\d+),\s*(\d+),\s*VoltageTier\.([A-Z]+),\s*(-?\d+),\s*(-?\d+),\s*(\d+)',
            chunk,
        )
        if m:
            out.append(m.groups())
    return out

def main():
    machines = parse_machines()
    lines = [
        "# Machines Reference — NEXUS INDUSTRIES X (`1.0.0+mc26.2`)",
        "",
        f"Total functional machines & industrial blocks: **{len(machines)}**",
        "",
        "| ID | Name | Tier | Category | In/Out Slots | NX/t (gen<0) | Voltage | RPM (gen<0) | SU (cap<0) | Fluid mB |",
        "|---|---|---|---|---|---|---|---|---|---|",
    ]
    for g in machines:
        mid, name, cat, tier, req, mtype, desc, purp, ins, outs, nx, cap, volt, rpm, su, fluid = g
        lines.append(f"| `{mid}` | {name} | {tier} | {cat} | {ins}/{outs} | {nx} | {volt} | {rpm} | {su} | {fluid} |")
    (ROOT / "MACHINES.md").write_text("\n".join(lines) + "\n", encoding="utf-8")

    rlines = [
        "# Recipes Reference — NEXUS INDUSTRIES X (`1.0.0+mc26.2`)",
        "",
        "All recipes generated and verified from `src/main/resources/data/nexusindustries/recipe/`.",
        "",
        "| Recipe File | Type | Output | Ingredients |",
        "|---|---|---|---|",
    ]
    for rf in sorted(RECIPES_DIR.glob("*.json")):
        r = json.loads(rf.read_text(encoding="utf-8"))
        res = r["result"]["id"] + (f" x{r['result'].get('count', 1)}" if r["result"].get("count", 1) > 1 else "")
        if r["type"] == "minecraft:crafting_shaped":
            ings = ", ".join(sorted(set(r["key"].values())))
            rlines.append(f"| `{rf.name}` | Shaped Crafting | `{res}` | {ings} |")
        else:
            rlines.append(f"| `{rf.name}` | Smelting | `{res}` | `{r['ingredient']}` |")
    (ROOT / "RECIPES.md").write_text("\n".join(rlines) + "\n", encoding="utf-8")
    print(f"Generated MACHINES.md ({len(machines)} machines) and RECIPES.md ({len(list(RECIPES_DIR.glob('*.json')))} recipes).")

if __name__ == "__main__":
    main()
