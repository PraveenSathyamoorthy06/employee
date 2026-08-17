package com.northstar.employee.service;

import com.northstar.employee.model.*;
import com.northstar.employee.enums.Department;
import com.northstar.employee.enums.EmployeeStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class OrganizationDataService {
  private static final Logger log = LoggerFactory.getLogger(OrganizationDataService.class);

  private final ConcurrentHashMap<Department, DepartmentInfo> departmentCache;
  private final Object syncLock = new Object();
  private volatile OrganizationData cachedOrganizationData;

  public OrganizationDataService() {
    this.departmentCache = new ConcurrentHashMap<>();
    initializeData();
    log.info("OrganizationDataService initialized with {} departments", departmentCache.size());
  }

  private void initializeData() {
    // Initialize all departments with their employees
    List<DepartmentInfo> departments = Arrays.asList(
        createDepartmentInfo(Department.HR, "Priya Nair", new String[][] {
            {"Aisha Tan", "Senior Recruiter", "Singapore", "available"},
            {"Rohan Patel", "People Partner", "Bengaluru", "in-review"},
            {"Selena Brooks", "HR Operations Lead", "London", "available"},
            {"Marcus Lee", "Compensation Analyst", "Toronto", "on-leave"},
        }, 18, "$420K", 6, 92),

        createDepartmentInfo(Department.FINANCE, "Daniel Ortiz", new String[][] {
            {"Maya Chen", "Controller", "New York", "available"},
            {"David Okafor", "FP&A Manager", "Lagos", "available"},
            {"Emily Shah", "Treasury Analyst", "Dubai", "in-review"},
            {"Sameer Ali", "Accounts Manager", "Doha", "available"},
        }, 21, "$860K", 3, 88),

        createDepartmentInfo(Department.DELIVERY, "Sonia Bhatia", new String[][] {
            {"Nikhil Rao", "Delivery Manager", "Bengaluru", "available"},
            {"Lena Gomez", "Solution Architect", "Madrid", "available"},
            {"Jason Ford", "Scrum Lead", "Austin", "in-review"},
            {"Tara Singh", "Product Engineer", "Hyderabad", "available"},
        }, 72, "$2.1M", 11, 90),

        createDepartmentInfo(Department.ENGINEERING, "Omar Haddad", new String[][] {
            {"Anika Verma", "Platform Engineer", "Pune", "available"},
            {"Felix Martin", "Backend Engineer", "Berlin", "available"},
            {"Chloe Thomas", "AI Integrations Lead", "Seattle", "in-review"},
            {"Ibrahim Noor", "DevOps Specialist", "Doha", "available"},
        }, 46, "$1.8M", 8, 94),

        createDepartmentInfo(Department.OPERATIONS, "Hannah Moore", new String[][] {
            {"Karan Mehta", "Operations Analyst", "Mumbai", "available"},
            {"Paula Torres", "Service Quality Lead", "Mexico City", "available"},
            {"Julian Ross", "Logistics Manager", "Chicago", "in-review"},
            {"Ritika Desai", "Customer Success Partner", "Bengaluru", "available"},
        }, 21, "$540K", 4, 89)
    );

    departments.forEach(dept -> departmentCache.put(dept.department(), dept));

    synchronized (syncLock) {
      this.cachedOrganizationData = new OrganizationData(
          "Northstar Operations",
          "Global",
          "Platform & Services",
          new OrganizationSync("java-backend-agent", Instant.now(), "live"),
          new OrganizationSummary(178, 5, 24, "92% stakeholder satisfaction"),
          departments
      );
    }
  }

  private DepartmentInfo createDepartmentInfo(
      Department dept,
      String lead,
      String[][] employeeData,
      int headcount,
      String budget,
      int openPositions,
      int engagement) {
    List<Employee> employees = Arrays.stream(employeeData)
        .map(data -> new Employee(
            data[0],
            data[1],
            data[2],
            EmployeeStatus.fromValue(data[3]),
            dept
        ))
        .collect(Collectors.toUnmodifiableList());

    return new DepartmentInfo(dept, lead, headcount, budget, openPositions, engagement, employees);
  }

  public OrganizationData getOrganizationData() {
    synchronized (syncLock) {
      return cachedOrganizationData;
    }
  }

  public DepartmentInfo getDepartmentByName(String departmentId) {
    log.debug("Looking up department by id '{}'", departmentId);
    Department dept = Department.fromId(departmentId);
    DepartmentInfo info = departmentCache.get(dept);
    if (info == null) {
      log.debug("Department not found for id '{}'", departmentId);
      throw new IllegalArgumentException("Department not found: " + departmentId);
    }
    return info;
  }

  public List<Employee> getEmployeesByDepartment(String departmentId) {
    return getDepartmentByName(departmentId).employees();
  }

  public Employee getEmployeeByName(String name) {
    log.debug("Looking up employee by name '{}'", name);
    return departmentCache.values().stream()
        .flatMap(dept -> dept.employees().stream())
        .filter(emp -> emp.name().toLowerCase().contains(name.toLowerCase()))
        .findFirst()
        .orElseThrow(() -> {
          log.debug("Employee not found for name '{}'", name);
          return new IllegalArgumentException("Employee not found: " + name);
        });
  }

  public List<Employee> getEmployeesByStatus(EmployeeStatus status) {
    log.debug("Looking up employees by status '{}'", status);
    return departmentCache.values().stream()
        .flatMap(dept -> dept.employees().stream())
        .filter(emp -> emp.status() == status)
        .collect(Collectors.toUnmodifiableList());
  }

  public int getTotalEmployeeCount() {
    int count = departmentCache.values().stream()
        .mapToInt(dept -> dept.employees().size())
        .sum();
    log.debug("Total employee count computed: {}", count);
    return count;
  }
  
  public int findOpenPositions(String departmentId) {
	  Department deptId = Department.fromId(departmentId);
	  return departmentCache.get(deptId).openPositions();
  }

  public List<Map<String, Object>> findEmployeeStatus(
	        String name,
	        String departmentId) {

	    String searchTerm = name.toLowerCase();
	    
	    Department deptId = Department.fromId(departmentId);

	    return departmentCache.values().stream()
	            .filter(dept -> dept.department().equals(deptId))
	            .flatMap(dept -> dept.employees().stream()
	                    .filter(emp -> emp.name()
	                            .toLowerCase()
	                            .contains(searchTerm))
	                    .map(emp -> {
	                        Map<String, Object> result = new HashMap<>();
	                        result.put("name", emp.name());
	                        result.put("role", emp.role());
	                        result.put("location", emp.location());
	                        result.put("status", emp.status());
	                        result.put("departmentId", dept.department());
	                        result.put("departmentName", dept.department().getId());
	                        return result;
	                    }))
	            .toList();
	}
}
