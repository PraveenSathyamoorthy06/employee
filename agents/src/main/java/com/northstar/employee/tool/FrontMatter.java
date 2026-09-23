package com.northstar.employee.tool;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shared YAML-frontmatter parsing used by {@link AgentRegistry}, {@link SkillRegistry}, and
 * {@link ModeRegistry} — all three read the same {@code ---\n...\n---} block shape from
 * {@code .claude/} markdown files. Not a Spring bean: a stateless parsing utility, not a registry.
 */
final class FrontMatter {

  private FrontMatter() {}

  static String extract(String content) {
    if (content == null || !content.startsWith("---")) {
      return null;
    }
    int end = content.indexOf("\n---", 4);
    if (end < 0) {
      return null;
    }
    return content.substring(4, end);
  }

  static String readScalar(String frontMatter, String key) {
    Pattern pattern = Pattern.compile("(?m)^" + Pattern.quote(key) + ":\\s*(.*)$");
    Matcher matcher = pattern.matcher(frontMatter);
    if (!matcher.find()) {
      return "";
    }
    return matcher.group(1).trim();
  }

  /** Parses a bracketed inline list, e.g. {@code delegates_to: [runtime, config]}. */
  static List<String> readList(String frontMatter, String key) {
    String raw = readScalar(frontMatter, key);
    if (raw.isBlank()) {
      return List.of();
    }
    String cleaned = raw.replace("[", "").replace("]", "");
    List<String> values = new ArrayList<>();
    for (String part : cleaned.split(",")) {
      String value = part.trim();
      if (!value.isEmpty()) {
        values.add(value);
      }
    }
    return values;
  }

  static boolean readBoolean(String frontMatter, String key, boolean defaultValue) {
    String raw = readScalar(frontMatter, key);
    if (raw.isBlank()) {
      return defaultValue;
    }
    return Boolean.parseBoolean(raw.trim());
  }
}
