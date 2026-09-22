package com.northstar.employee.tool;

import com.northstar.employee.model.ModeDefinition;
import com.northstar.employee.model.ToolRoute;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Quarantined (Phase 0, Work Item 4): not a Spring bean, no call sites anywhere in this
 * codebase. Parses {@code .claude/modes/*.md} frontmatter but was never wired into the
 * request path. Kept as reference for a future activation decision rather than deleted;
 * see docs/adr/0001-mode-skill-registry-activation.md.
 */
@Deprecated
public class ModeRegistry {
  public List<ModeDefinition> load() {
    Path root = resolveRoot(".claude", "modes");
    if (!Files.isDirectory(root)) {
      return List.of();
    }

    List<ModeDefinition> modes = new ArrayList<>();
    try (var paths = Files.list(root)) {
      paths.filter(path -> path.getFileName().toString().endsWith(".md"))
          .sorted()
          .forEach(path -> parseMode(path).ifPresent(modes::add));
    } catch (IOException ignored) {
      return List.of();
    }
    return List.copyOf(modes);
  }

  public List<ModeDefinition> loadForRoute(ToolRoute route) {
    List<ModeDefinition> modes = load();
    if (modes.isEmpty()) {
      return List.of();
    }

    if (route == null || route.tools() == null || route.tools().isEmpty()) {
      return List.of(modes.get(0));
    }

    Optional<ModeDefinition> execution = modes.stream()
        .filter(mode -> "execution-mode".equalsIgnoreCase(mode.name()))
        .findFirst();

    return execution.or(() -> Optional.of(modes.get(0))).stream().toList();
  }

  private static Path resolveRoot(String... segments) {
    Path base = Path.of(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
    for (String segment : segments) {
      base = base.resolve(segment);
    }
    return base;
  }

  private static Optional<ModeDefinition> parseMode(Path path) {
    try {
      String content = Files.readString(path, StandardCharsets.UTF_8);
      String frontMatter = extractFrontMatter(content);
      if (frontMatter == null || frontMatter.isBlank()) {
        return Optional.empty();
      }

      String name = readProperty(frontMatter, "name");
      String type = readProperty(frontMatter, "type");
      String description = readProperty(frontMatter, "description");
      Map<String, Object> defaults = new LinkedHashMap<>();
      String defaultsBlock = extractDefaults(frontMatter);
      if (defaultsBlock != null && !defaultsBlock.isBlank()) {
        String[] lines = defaultsBlock.split("\\R");
        for (String line : lines) {
          int index = line.indexOf(':');
          if (index > 0) {
            String key = line.substring(0, index).trim();
            String value = line.substring(index + 1).trim();
            defaults.put(key, value);
          }
        }
      }

      if (name.isBlank() && type.isBlank()) {
        return Optional.empty();
      }

      return Optional.of(new ModeDefinition(name, type, description, defaults));
    } catch (IOException ignored) {
      return Optional.empty();
    }
  }

  private static String extractFrontMatter(String content) {
    if (!content.startsWith("---")) {
      return null;
    }
    int end = content.indexOf("\n---", 4);
    if (end < 0) {
      return null;
    }
    return content.substring(4, end);
  }

  private static String extractDefaults(String frontMatter) {
    String marker = "defaults:";
    int startIndex = frontMatter.indexOf(marker);
    if (startIndex < 0) {
      return null;
    }
    int afterLine = frontMatter.indexOf("\n", startIndex + marker.length());
    if (afterLine < 0) {
      return "";
    }
    String remainder = frontMatter.substring(startIndex + marker.length() + 1);
    return remainder;
  }

  private static String readProperty(String frontMatter, String key) {
    Pattern pattern = Pattern.compile("(?m)^" + Pattern.quote(key) + ":\\s*(.*)$");
    Matcher matcher = pattern.matcher(frontMatter);
    if (!matcher.find()) {
      return "";
    }
    return matcher.group(1).trim();
  }
}
