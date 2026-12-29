package com.nexusindustries.x.engine.electrical;

import java.util.*;

/**
 * Simulates electrical power distribution across connected nodes with voltage tiers,
 * transformer conversion, resistive cable losses, battery buffering, and breaker protection.
 */
public class ElectricalNetwork {
	public record GridStats(
		int networkId,
		int nodeCount,
		long generatedNx,
		long demandedNx,
		long deliveredNx,
		long resistiveLossNx,
		long storedNx,
		long storageCapacityNx,
		VoltageTier peakVoltage,
		int trippedNodes
	) {}

	private final Map<Long, ElectricalNode> nodes = new LinkedHashMap<>();
	private final Map<Long, Set<Long>> adjacency = new HashMap<>();
	private final Map<Integer, GridStats> statsByNetwork = new LinkedHashMap<>();

	public void addNode(ElectricalNode node) {
		nodes.put(node.posKey(), node);
		adjacency.computeIfAbsent(node.posKey(), k -> new LinkedHashSet<>());
	}

	public void removeNode(long posKey) {
		nodes.remove(posKey);
		adjacency.remove(posKey);
		for (Set<Long> set : adjacency.values()) {
			set.remove(posKey);
		}
	}

	public void connect(long a, long b) {
		if (!nodes.containsKey(a) || !nodes.containsKey(b) || a == b) {
			return;
		}
		adjacency.computeIfAbsent(a, k -> new LinkedHashSet<>()).add(b);
		adjacency.computeIfAbsent(b, k -> new LinkedHashSet<>()).add(a);
	}

	public ElectricalNode getNode(long posKey) { return nodes.get(posKey); }
	public Collection<ElectricalNode> allNodes() { return Collections.unmodifiableCollection(nodes.values()); }
	public Map<Integer, GridStats> getStatsByNetwork() { return Collections.unmodifiableMap(statsByNetwork); }

	/**
	 * Executes one server simulation tick across all connected power networks.
	 */
	public void tick() {
		statsByNetwork.clear();
		Set<Long> visited = new HashSet<>();
		int nextNetId = 1;

		for (ElectricalNode start : nodes.values()) {
			if (visited.contains(start.posKey())) {
				continue;
			}
			if (start.role() == ElectricalNode.Role.BREAKER && (!start.isEnabled() || start.isTripped())) {
				visited.add(start.posKey());
				continue;
			}

			int netId = nextNetId++;
			List<ElectricalNode> component = collectComponent(start.posKey(), visited);

			long generated = 0L;
			long demanded = 0L;
			long totalStored = 0L;
			long totalCapacity = 0L;
			double totalResistance = 0.0;
			int trippedCount = 0;
			VoltageTier supplyVoltage = VoltageTier.LV;
			boolean hasTransformer = false;

			List<ElectricalNode> batteries = new ArrayList<>();
			List<ElectricalNode> consumers = new ArrayList<>();
			List<ElectricalNode> breakers = new ArrayList<>();

			for (ElectricalNode node : component) {
				if (!node.isEnabled()) {
					continue;
				}
				if (node.isTripped()) {
					trippedCount++;
					continue;
				}
				if (node.role() == ElectricalNode.Role.TRANSFORMER) {
					hasTransformer = true;
				}
				if (node.role() == ElectricalNode.Role.BREAKER) {
					breakers.add(node);
				}
				if (node.role() == ElectricalNode.Role.GENERATOR) {
					long gen = node.generationPerTick();
					generated += gen;
					if (node.outputVoltage().index() > supplyVoltage.index()) {
						supplyVoltage = node.outputVoltage();
					}
				}
				if (node.role() == ElectricalNode.Role.CABLE || node.role() == ElectricalNode.Role.CONNECTOR) {
					totalResistance += node.resistance();
				}
				if (node.role() == ElectricalNode.Role.BATTERY || node.role() == ElectricalNode.Role.CAPACITOR) {
					batteries.add(node);
					totalStored += node.storage().stored();
					totalCapacity += node.storage().capacity();
				}
				if (node.role() == ElectricalNode.Role.CONSUMER) {
					consumers.add(node);
					demanded += node.demandPerTick();
				}
			}

			// Overload / over-voltage protection via breakers
			boolean overVoltageDetected = false;
			if (!hasTransformer) {
				for (ElectricalNode consumer : consumers) {
					if (!consumer.ratedVoltage().compatibleWith(supplyVoltage)) {
						overVoltageDetected = true;
						break;
					}
				}
			}

			if (overVoltageDetected && !breakers.isEmpty()) {
				for (ElectricalNode breaker : breakers) {
					breaker.setTripped(true);
					trippedCount++;
				}
				for (ElectricalNode node : component) {
					node.applyTickTelemetry(netId, 0L, 0L);
				}
				statsByNetwork.put(netId, new GridStats(netId, component.size(), generated, demanded,
					0L, 0L, totalStored, totalCapacity, supplyVoltage, trippedCount));
				continue;
			}

			// Compute resistive transmission loss (higher voltage reduces relative current loss)
			double voltageFactor = 1.0 / Math.max(1.0, supplyVoltage.nominalVoltage() / 32.0);
			double lossFraction = Math.min(0.45, totalResistance * 0.015 * voltageFactor);
			long netAvailable = generated;
			long lineLoss = Math.round(netAvailable * lossFraction);
			netAvailable = Math.max(0L, netAvailable - lineLoss);

			// Pull deficit from batteries if needed
			long delivered = 0L;
			for (ElectricalNode consumer : consumers) {
				long need = consumer.demandPerTick();
				if (need <= 0L) {
					consumer.applyTickTelemetry(netId, 0L, 0L);
					continue;
				}
				long fromGen = Math.min(netAvailable, need);
				netAvailable -= fromGen;
				long remaining = need - fromGen;

				if (remaining > 0L) {
					for (ElectricalNode bat : batteries) {
						long drawn = bat.storage().extract(remaining, false);
						remaining -= drawn;
						if (remaining <= 0L) {
							break;
						}
					}
				}

				long supplied = need - remaining;
				long accepted = consumer.storage().capacity() > 0
					? consumer.storage().insert(supplied, false)
					: supplied;
				delivered += accepted;
				consumer.applyTickTelemetry(netId, accepted, 0L);
			}

			// Store surplus generation into batteries & capacitors
			if (netAvailable > 0L && !batteries.isEmpty()) {
				for (ElectricalNode bat : batteries) {
					long stored = bat.storage().insert(netAvailable, false);
					netAvailable -= stored;
					bat.applyTickTelemetry(netId, stored, 0L);
					if (netAvailable <= 0L) {
						break;
					}
				}
			}

			// Recalculate stored totals after tick
			totalStored = 0L;
			for (ElectricalNode bat : batteries) {
				totalStored += bat.storage().stored();
			}

			for (ElectricalNode node : component) {
				if (node.role() == ElectricalNode.Role.GENERATOR) {
					node.applyTickTelemetry(netId, generated, lineLoss);
				} else if (node.role() != ElectricalNode.Role.CONSUMER && node.role() != ElectricalNode.Role.BATTERY
					&& node.role() != ElectricalNode.Role.CAPACITOR) {
					node.applyTickTelemetry(netId, delivered, lineLoss);
				}
			}

			statsByNetwork.put(netId, new GridStats(netId, component.size(), generated, demanded,
				delivered, lineLoss, totalStored, totalCapacity, supplyVoltage, trippedCount));
		}
	}

	private List<ElectricalNode> collectComponent(long startKey, Set<Long> visited) {
		List<ElectricalNode> component = new ArrayList<>();
		Queue<Long> queue = new ArrayDeque<>();
		queue.add(startKey);
		visited.add(startKey);

		while (!queue.isEmpty()) {
			long curKey = queue.poll();
			ElectricalNode cur = nodes.get(curKey);
			if (cur == null) {
				continue;
			}
			component.add(cur);
			if (cur.role() == ElectricalNode.Role.BREAKER && (!cur.isEnabled() || cur.isTripped())) {
				continue;
			}
			for (long nextKey : adjacency.getOrDefault(curKey, Set.of())) {
				if (visited.contains(nextKey)) {
					continue;
				}
				ElectricalNode next = nodes.get(nextKey);
				if (next == null) {
					continue;
				}
				visited.add(nextKey);
				queue.add(nextKey);
			}
		}
		return component;
	}
}
