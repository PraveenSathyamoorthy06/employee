package com.northstar.employee.model;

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