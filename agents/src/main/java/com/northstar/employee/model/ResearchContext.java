package com.northstar.employee.model;

/**
 * Quarantined (Phase 0, Work Item 4): no call sites anywhere in this codebase. Kept as
 * reference rather than deleted; see docs/adr/0001-mode-skill-registry-activation.md.
 */
@Deprecated
public record ResearchContext(
        String userQuestion,
        String researchGoal,
        String backgroundContext,
        String constraints) {
	public ResearchContext{
		if(userQuestion == null || userQuestion.isBlank()) {
			throw new IllegalArgumentException("User question cannot be null or empty");
		}
		if(researchGoal == null || researchGoal.isBlank()) {
			throw new IllegalArgumentException("Reasearch goal cannot be null or empty");
		}
	}
}