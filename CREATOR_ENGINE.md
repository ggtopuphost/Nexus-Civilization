# NEXUS Creator Engine Guide

The **NEXUS Creator Engine** is an interactive visual machine-design and physics-simulation environment built directly into the mod.

## Opening the Creator Engine
- Click **`Creator`** inside the NEXUS Field Manual
- Right-click the **NEXUS Creator Tablet** item
- Press **`K`** (rebindable)

## Capabilities
- **12×8 Snap Workspace Grid** populated with any of the 88 real `MachineSpec` components
- **5 Port Types**: Mechanical (amber), Electrical (cyan), Item (emerald), Fluid (teal), Data (violet)
- **Built-in Starter Presets**: *Starter Ore Crusher* and *Tier 3 Power Microgrid*
- **Live Validation**: Flags schema errors, unknown machine IDs, dangling links, fluid port mismatches, and unconnected components
- **Deterministic Multi-Tick Simulation**: Runs the actual `MechanicalNetwork` and `ElectricalNetwork` engines — reporting RPM, SU load/capacity, overstress, NX generation/demand, resistive line loss, tripped circuit breakers, and throughput score
- **Safe Blueprint Persistence**: Saves and loads strict validated JSON files in `<gameDir>/nexus_blueprints/active_blueprint.json` with schema version checking, max size limits (64 KB), and machine ID whitelisting. Never executes arbitrary code or scripts.
