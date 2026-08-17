# Employee Backend Service

A Java Spring Boot backend service for managing employee and organization data with modern Java features and thread-safe operations.

## Architecture

### Core Components

1. **Models** (Java Records)
   - `Employee`: Immutable employee data with validation
   - `DepartmentInfo`: Department information with employee list
   - `OrganizationData`: Top-level organization structure
   - `OrganizationSync`: Metadata about data synchronization
   - `OrganizationSummary`: Organization metrics

2. **Enums**
   - `Department`: Five departments (HR, Finance, Delivery, Engineering, Operations)
   - `EmployeeStatus`: Employee status values (available, in-review, on-leave, inactive)

3. **Service Layer**
   - `OrganizationDataService`: Thread-safe data service using ConcurrentHashMap
   - Comprehensive query methods for employees, departments, and status filtering
   - Immutable list operations for concurrent access safety

4. **Controller Layer**
   - `OrganizationController`: REST API endpoints
   - CORS-enabled for frontend integration
   - Global exception handling with structured error responses

5. **Configuration**
   - `CorsConfig`: CORS settings for frontend development (localhost:5173, 3000, 8000)
   - `GlobalExceptionHandler`: Centralized error handling

## Thread Safety

- **Java Records**: Immutable by design, inherently thread-safe
- **ConcurrentHashMap**: Thread-safe department cache
- **Synchronized blocks**: Used for organization data updates
- **Unmodifiable collections**: All list returns are immutable
- **Volatile fields**: Critical fields marked volatile for visibility

## Fail-Fast Principles

- Record canonical constructors validate all parameters
- IllegalArgumentException thrown immediately for invalid data
- Enum lookup methods throw exceptions on unknown values
- No silent failures or null returns

## API Endpoints

```
GET /api/organization
  Returns complete organization data with all departments and employees

GET /api/organization/departments/{departmentId}
  Returns specific department info with employees
  Example: /api/organization/departments/hr

GET /api/organization/departments/{departmentId}/employees
  Returns employees list for a department
  Example: /api/organization/departments/engineering/employees

GET /api/organization/employees/search?name={name}
  Searches for employee by name
  Example: /api/organization/employees/search?name=Anika%20Verma

GET /api/organization/employees/status/{status}
  Returns employees by status
  Example: /api/organization/employees/status/available

GET /api/organization/employees/count
  Returns total employee count

GET /api/organization/health
  Health check endpoint
```

## Running the Backend

### Prerequisites
- Java 21+
- Maven 3.8+

### Build
```bash
mvn clean install
```

### Run
```bash
mvn spring-boot:run
```

The service will start on `http://localhost:8080`

### H2 Console (Optional)
Database console available at: `http://localhost:8080/h2-console`

## Frontend Integration

### Toggle Between Local Data and Backend

Update your React component to support both modes:

```javascript
const [useBackend, setUseBackend] = useState(false);

const fetchOrganizationData = async () => {
  if (useBackend) {
    const response = await fetch('http://localhost:8080/api/organization');
    return response.json();
  } else {
    // Use local mock data
    return organizationBackendData;
  }
};
```

### CORS Configuration

The backend is configured to accept requests from:
- http://localhost:5173 (Vite default)
- http://localhost:3000 (Create React App default)
- http://localhost:8000 (Alternative dev server)

## Development Notes

### Modern Java Features Used
- **Records**: For immutable data classes with automatic equals/hashCode
- **Text blocks**: For readable multi-line strings
- **Pattern matching**: Enhanced instanceof usage
- **Sealed classes**: (Future consideration for domain models)

### Thread Safety Strategy
- Immutability first (records)
- Concurrent collections for shared state
- Minimal synchronization (only for unavoidable shared mutable state)
- No null returns (fail-fast on missing data)

## Future Enhancements

1. Database persistence layer (JPA/Hibernate)
2. Authentication and authorization
3. Employee management operations (CRUD)
4. Real-time data updates via WebSocket
5. Agentic flow integration (as per plan)
6. Comprehensive audit logging
7. Request/response caching strategy
