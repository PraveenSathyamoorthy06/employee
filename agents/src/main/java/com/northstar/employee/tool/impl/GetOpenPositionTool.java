package com.northstar.employee.tool.impl;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.northstar.employee.service.OrganizationDataService;
import com.northstar.employee.tool.Tool;
import com.northstar.employee.tool.ToolResult;

@Component
public class GetOpenPositionTool implements Tool {
	
	private static final Logger log = LoggerFactory.getLogger(GetDepartmentInfoTool.class);

	  private final OrganizationDataService organizationDataService;

	  public GetOpenPositionTool(OrganizationDataService organizationDataService) {
	    this.organizationDataService = organizationDataService;
	  }

	@Override
	public String getName() {
		// TODO Auto-generated method stub
		return "get_open_position";
	}

	@Override
	public String getDescription() {
		// TODO Auto-generated method stub
		return "Retrieves open position from organizational data."
		+ "Optionally accepts departmentId to restrict the search to a specific department. "
				+ "Returns matching positions count with department info or all the active positions count"
		+ "Valid departmentId values: hr, finance, delivery, engineering, operations.";
	}

	@Override
	public Map<String, Object> getInputSchema() {
		// TODO Auto-generated method stub
		return Map.of(
				"departmentId", Map.of(
					"type", "string",
					"description", "Department identifier: hr, finance, delivery, engineering, or operations"
				)
			);
	}

	@Override
	public List<String> getRequiredParameters() {
		// TODO Auto-generated method stub
		return List.of("departmentId");
	}

	@Override
	public ToolResult execute(Map<String, Object> input) {

		String departmentId = String.valueOf(input.get("departmentId"));
	    log.info("get_open_position tool invoked for department='{}'", departmentId);
	    try {
	      int positions = organizationDataService.findOpenPositions(departmentId);
	      
	      log.debug(
	    		    "Open position lookup is completed. departmentId='{}' positions={}",
	    		    departmentId, positions
	    		    );
	      return ToolResult.success(String.format(
	    		  "There are {} open positions in {} department", positions, departmentId
	          ));
	    } catch (IllegalArgumentException e) {
	      log.warn("get_open_positionv failed for departmentId='{}': {}", departmentId, e.getMessage());
	      return ToolResult.error(e.getMessage());
	    }
	}
	
}