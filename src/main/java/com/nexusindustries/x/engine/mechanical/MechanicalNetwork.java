package com.nexusindustries.x.engine.mechanical;

import java.util.*;

/**
 * Connected-component rotational power network solver for NEXUS INDUSTRIES X.
 * Supports RPM propagation, gear ratios, direction reversal, torque scaling,
 * flywheel buffering, clutch disengagement, transmission efficiency, and overload protection.
 */
public class MechanicalNetwork {
	public record Link(long fromPos, long toPos, LinkType type) {
		public enum LinkType {
			COAXIAL,      // Same speed & direction
			GEAR_MESH,    // Speed ratio = fromTeeth/toTeeth, reverses direction
			REVERSED      // Gearbox direction inversion
		}
	}

	public record NetworkStats(
		int networkId,
		int nodeCount,
		double totalCapacitySu,
		double totalStressSu,
		double averageRpm,
		double peakTorque,
		double efficiency,
		boolean overstressed,
		double flywheelBuffer
	) {}

	private final Map<Long, MechanicalNode> nodes = new LinkedHashMap<>();
	private final Map<Long, List<Link>> adjacency = new HashMap<>();
	private final Map<Integer, NetworkStats> statsByNetwork = new LinkedHashMap<>();
	private double maxControllerRpm = 256.0;

	public void addNode(MechanicalNode node) {
		nodes.put(node.posKey(), node);
		adjacency.computeIfAbsent(node.posKey(), k -> new ArrayList<>());
	}

	public void removeNode(long posKey) {
		nodes.remove(posKey);
		adjacency.remove(posKey);
		for (List<Link> links : adjacency.values()) {
			links.removeIf(l -> l.toPos() == posKey || l.fromPos() == posKey);
		}
	}

	public void connect(long a, long b, Link.LinkType type) {
		if (!nodes.containsKey(a) || !nodes.containsKey(b) || a == b) {
			return;
		}
		List<Link> la = adjacency.computeIfAbsent(a, k -> new ArrayList<>());
		if (la.stream().noneMatch(l -> l.toPos() == b)) {
			la.add(new Link(a, b, type));
		}
		List<Link> lb = adjacency.computeIfAbsent(b, k -> new ArrayList<>());
		if (lb.stream().noneMatch(l -> l.toPos() == a)) {
			lb.add(new Link(b, a, type));
		}
	}

	public void setMaxControllerRpm(double maxRpm) {
		this.maxControllerRpm = Math.max(1.0, Math.min(512.0, maxRpm));
	}

	public MechanicalNode getNode(long posKey) {
		return nodes.get(posKey);
	}

	public Collection<MechanicalNode> allNodes() {
		return Collections.unmodifiableCollection(nodes.values());
	}

	public Map<Integer, NetworkStats> getStatsByNetwork() {
		return Collections.unmodifiableMap(statsByNetwork);
	}

	public void clear() {
		nodes.clear();
		adjacency.clear();
		statsByNetwork.clear();
	}

	/**
	 * Recomputes all connected rotational networks deterministically.
	 */
	public void solve() {
		statsByNetwork.clear();
		for (MechanicalNode node : nodes.values()) {
			node.resetSolvedState();
		}

		Set<Long> visited = new HashSet<>();
		int nextNetId = 1;

		for (MechanicalNode start : nodes.values()) {
			if (visited.contains(start.posKey())) {
				continue;
			}
			// Clutches that are disabled isolate networks
			if (start.role() == MechanicalNode.Role.CLUTCH && !start.isEnabled()) {
				visited.add(start.posKey());
				continue;
			}

			int netId = nextNetId++;
			List<MechanicalNode> component = new ArrayList<>();
			Map<Long, Double> relSpeed = new HashMap<>();
			Map<Long, Integer> relDir = new HashMap<>();
			Map<Long, Double> effPath = new HashMap<>();
			Queue<MechanicalNode> queue = new ArrayDeque<>();

			// Pick strongest source as seed if present in component
			List<Long> discovery = discoverComponent(start.posKey(), visited);
			MechanicalNode seed = null;
			for (long pk : discovery) {
				MechanicalNode candidate = nodes.get(pk);
				component.add(candidate);
				if (candidate.role() == MechanicalNode.Role.SOURCE && candidate.isEnabled()) {
					if (seed == null || Math.abs(candidate.baseRpm()) > Math.abs(seed.baseRpm())) {
						seed = candidate;
					}
				}
			}

			if (seed == null) {
				// No active source — static network
				statsByNetwork.put(netId, new NetworkStats(netId, component.size(), 0, 0, 0, 0, 1.0, false, 0));
				continue;
			}

			// Propagate RPM ratio, direction, and efficiency from seed
			double seedRpm = Math.min(maxControllerRpm, Math.abs(seed.baseRpm()));
			int seedDir = (seed.baseRpm() < 0 ? -1 : 1) * (seed.isReversed() ? -1 : 1);

			relSpeed.put(seed.posKey(), seedRpm);
			relDir.put(seed.posKey(), seedDir);
			effPath.put(seed.posKey(), seed.efficiency());
			queue.add(seed);

			while (!queue.isEmpty()) {
				MechanicalNode cur = queue.poll();
				double curRpm = relSpeed.get(cur.posKey());
				int curDir = relDir.get(cur.posKey());
				double curEff = effPath.get(cur.posKey());

				for (Link link : adjacency.getOrDefault(cur.posKey(), List.of())) {
					MechanicalNode nxt = nodes.get(link.toPos());
					if (nxt == null || relSpeed.containsKey(nxt.posKey())) {
						continue;
					}
					if (nxt.role() == MechanicalNode.Role.CLUTCH && !nxt.isEnabled()) {
						continue;
					}

					double ratio = 1.0;
					int nextDir = curDir;
					if (link.type() == Link.LinkType.GEAR_MESH && cur.teeth() > 0 && nxt.teeth() > 0) {
						ratio = (double) cur.teeth() / (double) nxt.teeth();
						nextDir = -curDir;
					} else if (link.type() == Link.LinkType.REVERSED || nxt.role() == MechanicalNode.Role.GEARBOX || nxt.isReversed()) {
						if (link.type() == Link.LinkType.REVERSED || nxt.isReversed()) {
							nextDir = -curDir;
						}
					}

					double nextRpm = Math.min(maxControllerRpm, curRpm * ratio);
					double nextEff = curEff * nxt.efficiency();
					relSpeed.put(nxt.posKey(), nextRpm);
					relDir.put(nxt.posKey(), nextDir);
					effPath.put(nxt.posKey(), nextEff);
					queue.add(nxt);
				}
			}

			// Sum stress capacity and demand across driven component
			double totalCapacity = 0.0;
			double totalDemand = 0.0;
			double flywheelBuffer = 0.0;
			boolean hasControllerLimit = false;
			double localMaxRpm = maxControllerRpm;

			for (MechanicalNode node : component) {
				if (!relSpeed.containsKey(node.posKey())) {
					continue;
				}
				double nodeRpm = relSpeed.get(node.posKey());
				double nodeEff = effPath.getOrDefault(node.posKey(), 1.0);

				if (node.role() == MechanicalNode.Role.SOURCE && node.isEnabled()) {
					totalCapacity += node.stressCapacity() * nodeEff;
				} else if (node.role() == MechanicalNode.Role.FLYWHEEL && node.isEnabled()) {
					flywheelBuffer += node.stressCapacity();
					totalCapacity += node.stressCapacity() * 0.25; // Flywheel assists peak bursts
				}
				if (node.role() == MechanicalNode.Role.CONTROLLER && node.isEnabled() && node.baseRpm() > 0) {
					hasControllerLimit = true;
					localMaxRpm = Math.min(localMaxRpm, node.baseRpm());
				}
				if (node.isEnabled()) {
					totalDemand += node.stressImpact() * Math.max(1.0, nodeRpm / 16.0);
				}
			}

			boolean overstressed = totalDemand > totalCapacity + 1e-6;
			double rpmSum = 0.0;
			double peakTorque = 0.0;
			double effSum = 0.0;
			int activeCount = 0;

			for (MechanicalNode node : component) {
				if (!relSpeed.containsKey(node.posKey())) {
					continue;
				}
				double solvedRpm = relSpeed.get(node.posKey());
				if (hasControllerLimit) {
					solvedRpm = Math.min(solvedRpm, localMaxRpm);
				}
				double nodeEff = effPath.getOrDefault(node.posKey(), 1.0);
				int dir = relDir.getOrDefault(node.posKey(), 1);
				double nodeDemand = node.isEnabled() ? node.stressImpact() * Math.max(1.0, solvedRpm / 16.0) : 0.0;
				// Torque inversely scales with RPM (T = P / omega), proportional to capacity & efficiency
				double omega = Math.max(0.25, solvedRpm * (2.0 * Math.PI / 60.0));
				double solvedTorque = overstressed ? 0.0 : (totalCapacity * nodeEff) / omega;

				node.applySolvedState(netId, overstressed ? 0.0 : solvedRpm * dir, solvedTorque, nodeDemand, dir, overstressed);
				rpmSum += Math.abs(overstressed ? 0.0 : solvedRpm);
				peakTorque = Math.max(peakTorque, solvedTorque);
				effSum += nodeEff;
				activeCount++;
			}

			statsByNetwork.put(netId, new NetworkStats(
				netId,
				activeCount,
				round2(totalCapacity),
				round2(totalDemand),
				activeCount > 0 ? round2(rpmSum / activeCount) : 0.0,
				round2(peakTorque),
				activeCount > 0 ? round2(effSum / activeCount) : 1.0,
				overstressed,
				round2(flywheelBuffer)
			));
		}
	}

	private List<Long> discoverComponent(long startKey, Set<Long> globalVisited) {
		List<Long> result = new ArrayList<>();
		Queue<Long> q = new ArrayDeque<>();
		q.add(startKey);
		globalVisited.add(startKey);
		while (!q.isEmpty()) {
			long cur = q.poll();
			result.add(cur);
			MechanicalNode curNode = nodes.get(cur);
			if (curNode != null && curNode.role() == MechanicalNode.Role.CLUTCH && !curNode.isEnabled()) {
				continue;
			}
			for (Link link : adjacency.getOrDefault(cur, List.of())) {
				long nxt = link.toPos();
				if (globalVisited.contains(nxt)) {
					continue;
				}
				MechanicalNode nxtNode = nodes.get(nxt);
				if (nxtNode == null || (nxtNode.role() == MechanicalNode.Role.CLUTCH && !nxtNode.isEnabled())) {
					continue;
				}
				globalVisited.add(nxt);
				q.add(nxt);
			}
		}
		return result;
	}

	private static double round2(double v) {
		return Math.round(v * 100.0) / 100.0;
	}
}
