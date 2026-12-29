package com.nexusindustries.x.engine.science;

import com.nexusindustries.x.core.TechTier;
import java.util.*;

/**
 * Per-player progression, research, Field Manual bookmarks/recents, tutorials, and onboarding state.
 */
public class PlayerProgress {
	private int researchPoints = 0;
	private int currentTierLevel = 1;
	private boolean onboardingCompleted = false;
	private boolean welcomeShown = false;

	private final Set<String> unlockedResearch = new LinkedHashSet<>();
	private final Set<String> completedTutorials = new LinkedHashSet<>();
	private final Set<String> favorites = new LinkedHashSet<>();
	private final Deque<String> recentPages = new ArrayDeque<>();
	private final Map<String, Integer> tutorialSteps = new LinkedHashMap<>();

	public static final int MAX_RECENT_PAGES = 12;

	public PlayerProgress() {
		unlockedResearch.add("basic_engineering");
	}

	public int researchPoints() { return researchPoints; }
	public void addResearchPoints(int points) { this.researchPoints = Math.max(0, this.researchPoints + points); }
	public void setResearchPoints(int points) { this.researchPoints = Math.max(0, points); }

	public TechTier currentTier() { return TechTier.fromLevel(currentTierLevel); }
	public int currentTierLevel() { return currentTierLevel; }
	public void setCurrentTierLevel(int level) { this.currentTierLevel = Math.max(1, Math.min(10, level)); }

	public boolean isOnboardingCompleted() { return onboardingCompleted; }
	public void setOnboardingCompleted(boolean completed) { this.onboardingCompleted = completed; }

	public boolean isWelcomeShown() { return welcomeShown; }
	public void setWelcomeShown(boolean shown) { this.welcomeShown = shown; }

	public Set<String> unlockedResearch() { return Collections.unmodifiableSet(unlockedResearch); }
	public boolean hasResearch(String id) { return unlockedResearch.contains(id); }

	public boolean unlockResearch(String id, int cost, TechTier requiredTier) {
		if (unlockedResearch.contains(id)) {
			return false;
		}
		if (researchPoints < cost) {
			return false;
		}
		researchPoints -= cost;
		unlockedResearch.add(id);
		if (requiredTier != null && requiredTier.level() > currentTierLevel) {
			currentTierLevel = requiredTier.level();
		}
		return true;
	}

	public void grantResearch(String id, TechTier tier) {
		unlockedResearch.add(id);
		if (tier != null && tier.level() > currentTierLevel) {
			currentTierLevel = tier.level();
		}
	}

	public Set<String> completedTutorials() { return Collections.unmodifiableSet(completedTutorials); }
	public boolean isTutorialComplete(String id) { return completedTutorials.contains(id); }

	public void setTutorialStep(String tutorialId, int stepIndex) {
		tutorialSteps.put(tutorialId, Math.max(0, stepIndex));
	}

	public int getTutorialStep(String tutorialId) {
		return tutorialSteps.getOrDefault(tutorialId, 0);
	}

	public void completeTutorial(String tutorialId) {
		completedTutorials.add(tutorialId);
		if ("getting_started".equals(tutorialId)) {
			onboardingCompleted = true;
		}
	}

	public Set<String> favorites() { return Collections.unmodifiableSet(favorites); }
	public boolean isFavorite(String pageId) { return favorites.contains(pageId); }
	public boolean toggleFavorite(String pageId) {
		if (favorites.contains(pageId)) {
			favorites.remove(pageId);
			return false;
		}
		favorites.add(pageId);
		return true;
	}

	public List<String> recentPages() { return List.copyOf(recentPages); }
	public void recordPageView(String pageId) {
		if (pageId == null || pageId.isBlank()) {
			return;
		}
		recentPages.remove(pageId);
		recentPages.addFirst(pageId);
		while (recentPages.size() > MAX_RECENT_PAGES) {
			recentPages.removeLast();
		}
	}
}
