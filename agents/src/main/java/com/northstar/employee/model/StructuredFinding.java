package com.northstar.employee.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.List;

public class StructuredFinding {
  private static final ObjectMapper M = new ObjectMapper();

  public static String toJson(String requirement, String status, int confidence, List<String> evidence, String finding, String recommendation) {
    try {
      ObjectNode root = M.createObjectNode();
      root.put("requirement", requirement);
      root.put("status", status);
      root.put("confidence", confidence);
      ArrayNode ev = root.putArray("evidence");
      if (evidence != null) evidence.forEach(ev::add);
      root.put("finding", finding);
      root.put("recommendation", recommendation);
      return M.writerWithDefaultPrettyPrinter().writeValueAsString(root);
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }
}
