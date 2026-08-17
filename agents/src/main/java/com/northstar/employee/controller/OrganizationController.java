package com.northstar.employee.controller;

import com.northstar.employee.model.*;
import com.northstar.employee.enums.EmployeeStatus;
import com.northstar.employee.service.AgenticLoopService;
import com.northstar.employee.service.OrganizationDataService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/organization")
@CrossOrigin(origins = "http://localhost:5173")
public class OrganizationController {

  private static final Logger log = LoggerFactory.getLogger(OrganizationController.class);

  private final OrganizationDataService organizationDataService;
  private final AgenticLoopService agenticLoopService;

  public OrganizationController(
      OrganizationDataService organizationDataService,
      AgenticLoopService agenticLoopService) {
    this.organizationDataService = organizationDataService;
    this.agenticLoopService = agenticLoopService;
  }

  @GetMapping
  public ResponseEntity<OrganizationData> getOrganizationData() {
    log.info("GET /api/organization - fetching full organization data");
    OrganizationData data = organizationDataService.getOrganizationData();
    log.debug("Organization data fetched: {} departments", data.departments().size());
    return ResponseEntity.ok(data);
  }

  @GetMapping("/departments/{departmentId}")
  public ResponseEntity<DepartmentInfo> getDepartment(@PathVariable String departmentId) {
    log.info("GET /api/organization/departments/{} - fetching department", departmentId);
    try {
      DepartmentInfo info = organizationDataService.getDepartmentByName(departmentId);
      log.debug("Department found: {}", info.department());
      return ResponseEntity.ok(info);
    } catch (IllegalArgumentException e) {
      log.warn("Department not found: {}", departmentId);
      return ResponseEntity.badRequest().build();
    }
  }

  @GetMapping("/departments/{departmentId}/employees")
  public ResponseEntity<List<Employee>> getDepartmentEmployees(@PathVariable String departmentId) {
    log.info("GET /api/organization/departments/{}/employees - fetching employees", departmentId);
    try {
      List<Employee> employees = organizationDataService.getEmployeesByDepartment(departmentId);
      log.debug("Found {} employees in department {}", employees.size(), departmentId);
      return ResponseEntity.ok(employees);
    } catch (IllegalArgumentException e) {
      log.warn("Department not found: {}", departmentId);
      return ResponseEntity.badRequest().build();
    }
  }

  @GetMapping("/employees/search")
  public ResponseEntity<Employee> searchEmployee(@RequestParam String name) {
    log.info("GET /api/organization/employees/search - searching for '{}'", name);
    try {
      Employee employee = organizationDataService.getEmployeeByName(name);
      log.debug("Employee found: {}", employee.name());
      return ResponseEntity.ok(employee);
    } catch (IllegalArgumentException e) {
      log.warn("Employee not found: {}", name);
      return ResponseEntity.notFound().build();
    }
  }

  @GetMapping("/employees/status/{status}")
  public ResponseEntity<List<Employee>> getEmployeesByStatus(@PathVariable String status) {
    log.info("GET /api/organization/employees/status/{} - fetching employees by status", status);
    try {
      EmployeeStatus empStatus = EmployeeStatus.fromValue(status);
      List<Employee> employees = organizationDataService.getEmployeesByStatus(empStatus);
      log.debug("Found {} employees with status {}", employees.size(), empStatus);
      return ResponseEntity.ok(employees);
    } catch (IllegalArgumentException e) {
      log.warn("Invalid employee status requested: {}", status);
      return ResponseEntity.badRequest().build();
    }
  }

  @GetMapping("/employees/count")
  public ResponseEntity<Integer> getTotalEmployeeCount() {
    log.info("GET /api/organization/employees/count - fetching total employee count");
    int count = organizationDataService.getTotalEmployeeCount();
    log.debug("Total employee count: {}", count);
    return ResponseEntity.ok(count);
  }

  @PostMapping("/generate-reply")
  public ResponseEntity<AgentReplyResponse> generateReply(@RequestBody AgentReplyRequest request) {
    log.info(
        "POST /api/organization/generate-reply - department='{}', promptLength={}",
        request.selectedDepartment(),
        request.prompt() == null ? 0 : request.prompt().length());
    log.debug("Prompt received: {}", request.prompt());
    try {
      AgentReplyResponse response = agenticLoopService.generateReply(
          request.prompt(),
          request.selectedDepartment()
      );
      log.info("generate-reply completed: success={}", response.success());
      return ResponseEntity.ok(response);
    } catch (IllegalArgumentException e) {
      log.warn("Invalid generate-reply request: {}", e.getMessage());
      return ResponseEntity.badRequest().build();
    }
  }

  @GetMapping("/health")
  public ResponseEntity<String> healthCheck() {
    log.debug("GET /api/organization/health - health check");
    return ResponseEntity.ok("Organization service is running");
  }
}
