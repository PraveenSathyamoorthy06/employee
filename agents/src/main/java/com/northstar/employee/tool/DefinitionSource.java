package com.northstar.employee.tool;

import java.util.Set;

/**
 * Minimal, shared abstraction for "what names exist" lookups used by {@link RoutingValidator}
 * (agents, modes, skills). Deliberately limited to name existence only — no {@code
 * definition(name)} accessor — per Architecture Review Finding L1: a lookup method with no
 * current caller is a premature abstraction. Independent of {@link AgentRegistry}, {@link
 * ModeRegistry}, and {@link SkillRegistry} (Phase 2 WP1), which load full definitions for callers
 * that need more than a name-existence check; {@code RoutingValidator} only ever needs the latter.
 */
public interface DefinitionSource {
  Set<String> knownNames();
}
