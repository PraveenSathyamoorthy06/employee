package com.northstar.employee.model;

import java.util.List;

import com.northstar.employee.tool.Tool;

/**
 * @deprecated superseded by {@code RouterResponse} as the canonical output of both {@code
 *     IntentRouterService.classify()} and, as of Phase 2 WP2, {@code ToolRouter.classify()} as
 *     well — the LLM path and the deterministic keyword-fallback path now return the identical
 *     {@code RouterResponse} shape, closing the shape-mismatch gap flagged in the Phase 2 Critical
 *     Review (item 4). This type is fully retired: it has zero call sites anywhere in {@code
 *     src/main/java} as of WP2. Quarantined rather than deleted, per the precedent set in
 *     docs/adr/0001-mode-skill-registry-activation.md for {@code ModeRegistry}/{@code
 *     SkillRegistry} — kept only as a reference for anyone tracing the pre-Phase-2 routing shape.
 *     See the Phase 2 Implementation Baseline (WP2) for the migration.
 */
@Deprecated
public record RoutingDecision(List<Tool> tools, String skill, String mode, double confidence, String reason) {
	public RoutingDecision {
		tools = tools == null ? List.of() : List.copyOf(tools);
		skill = skill == null || skill.isBlank() ? "unknown" : skill.trim();
		mode = mode == null || mode.isBlank() ? "execution" : mode.trim();
		confidence = confidence < 0 ? 0.0 : confidence;
		reason = reason == null ? "" : reason;
	}
}