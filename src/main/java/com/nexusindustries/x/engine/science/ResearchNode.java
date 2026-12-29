package com.nexusindustries.x.engine.science;

import com.nexusindustries.x.core.TechTier;
import java.util.List;

/**
 * Single research node inside the interconnected 10-tier NEXUS Research Tree.
 */
public record ResearchNode(
	String id,
	String title,
	TechTier tier,
	int researchPointCost,
	List<String> prerequisites,
	String summary
) {}
