package com.northstar.employee.service;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class MemorySummarizer {
  private static final int SUMMARY_THRESHOLD = 2000;

  public String summarize(String content) {
    if (content == null || content.isBlank()) {
      return "";
    }

    String normalized = content.strip();
    if (normalized.length() <= SUMMARY_THRESHOLD) {
      return normalized;
    }

    List<String> sentences = List.of(normalized.split("(?<=[.!?])\\s+"));
    if (sentences.size() <= 1) {
      return normalized.substring(0, Math.min(normalized.length(), SUMMARY_THRESHOLD)) + "...";
    }

    int target = Math.min(sentences.size(), 4);
    return String.join(" ", sentences.subList(0, target)).trim();
  }
}
