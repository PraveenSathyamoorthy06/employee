package com.northstar.employee.model;

import java.util.List;

import com.northstar.employee.tool.Tool;

public record RoutingDecision(List<Tool> tools, String skill, String mode, double confidence, String reason) {
	public RoutingDecision {
		tools = tools == null ? List.of() : List.copyOf(tools);
		skill = skill == null || skill.isBlank() ? "unknown" : skill.trim();
		mode = mode == null || mode.isBlank() ? "execution" : mode.trim();
		confidence = confidence < 0 ? 0.0 : confidence;
		reason = reason == null ? "" : reason;
	}
}