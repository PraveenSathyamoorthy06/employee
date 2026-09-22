package com.northstar.employee.tool;

import java.util.Set;

/**
 * Minimal, shared abstraction for "what names exist" lookups used by {@link RoutingValidator}
 * (agents, modes, skills). Deliberately limited to name existence only — no {@code
 * definition(name)} accessor — per Architecture Review Finding L1: a lookup method with no
 * current caller is a premature abstraction. Independent of the deprecated {@code ModeRegistry}
 * / {@code SkillRegistry}, whose parsing logic no longer matches the current {@code
 * .claude/skills/<name>/SKILL.md} directory layout.
 */
public interface DefinitionSource {
  Set<String> knownNames();
}
