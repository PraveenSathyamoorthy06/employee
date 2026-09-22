package com.northstar.employee.tool;

/**
 * Two tiers matching the exact pre-Phase-1 threshold check ({@code confidence >= 0.75}). Deferred
 * per Architecture Review Finding F2: the fail-open-on-low-confidence policy itself is unchanged
 * here, only extracted from its two duplicated inline call sites in {@code AgenticLoopService}.
 * Consumers must use an exhaustive {@code switch} (Finding K1) so adding a third tier later fails
 * to compile until every consumer handles it.
 */
public enum ConfidenceTier {
  HIGH,
  LOW
}
