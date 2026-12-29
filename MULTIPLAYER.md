# Multiplayer & Performance Architecture

NEXUS INDUSTRIES X is built server-authoritative from the ground up:

- **Server-Authoritative Ticking**: All rotational speed propagation, energy generation/storage, fluid transfers, machine processing, robotics cycles, reactor safety/SCRAM, planetary shields, gravity fields, and dimension launches execute strictly on `ServerLevel`.
- **Zero Full-World Scans**: Active machine positions are tracked inside per-dimension concurrent sets (`ModWorldState`), registered on tick and removed on `setRemoved()`, with full cleanup on `SERVER_STOPPED`.
- **Persistence**: Every machine persists its energy, voltage tier, fluid tank, RPM/limit, enabled/tripped/reversed flags, logic gate mode, cycle counter, owner UUID, status, and full 9-slot inventory via Minecraft 26.2 `ValueOutput`/`ValueInput`.
- **Anti-Duplication Safety**: Fluid tanks validate type & capacity atomically before moving millibuckets; robotic arms and conveyors reserve/decrement stacks strictly on the server thread; inventory drops use `Containers.dropContents` on removal.
- **No Arbitrary Code Execution**: Programmable Controllers evaluate declarative threshold rules only; Creator Engine blueprints validate schema version, size limits (64 KB), and whitelisted machine IDs.
- **Dimension Travel**: Launch Platforms, Orbital Return Docks, and Warp Gates use Minecraft 26.2 `ServerPlayer.teleport(TeleportTransition)` safely across players in multiplayer.
