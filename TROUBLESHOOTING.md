# Troubleshooting

## Common Machine Issues
| Symptom | Likely Cause | Fix |
|---|---|---|
| Machine shows `OVERSTRESSED` | SU demand exceeds Motor/Flywheel SU capacity | Add another Mechanical Motor or Flywheel, or disengage an idle Clutch |
| Machine shows `TRIPPED` | Over-voltage on un-transformed circuit | Place a Transformer between mismatched voltage tiers, then Wrench-click the Circuit Breaker |
| `Needs ≥16 RPM` | No active rotational source adjacent | Connect a Mechanical Motor or Electric Motor via shafts/gears |
| `Low NX power` | Generator out of fuel or disconnected cable | Insert Coal/Charcoal into generator, verify cable continuity |
| Reactor `SCRAM` | Core crossed thermal safety limit | Attach a Reactor Cooling System + coolant tank; wait for cooldown |
| Launch Platform won't launch | Missing Rocket Kit or <2,000 mB fuel | Insert a Rocket Kit and right-click with a Fuel Canister |

## Startup Issues
- **Unsupported class file major version**: Ensure Java **25** is selected in your launcher.
- **Missing Fabric API**: Install a compatible `fabric-api` build for Minecraft `26.2` (tested with `0.161.2+26.2`).
- **Cannot find Field Manual button**: Check Controls → `NEXUS INDUSTRIES X` → `Open NEXUS Field Manual` (default: `N`).
