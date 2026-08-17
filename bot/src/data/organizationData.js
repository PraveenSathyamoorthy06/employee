export const organizationBackendData = {
  org: {
    name: 'Northstar Operations',
    region: 'Global',
    business: 'Platform & Services',
  },
  sync: {
    source: 'java-backend-agent',
    lastUpdated: '2026-08-03T11:45:00Z',
    status: 'live',
  },
  summary: {
    totalEmployees: 178,
    departments: 5,
    activeProjects: 24,
    focusMetric: '92% stakeholder satisfaction',
  },
  departments: [
    {
      id: 'hr',
      name: 'HR',
      lead: 'Priya Nair',
      headcount: 18,
      budget: '$420K',
      focus: 'Talent acquisition and workforce wellbeing',
      openPositions: 6,
      engagement: 92,
      employees: [
        { name: 'Aisha Tan', role: 'Senior Recruiter', location: 'Singapore', status: 'available' },
        { name: 'Rohan Patel', role: 'People Partner', location: 'Bengaluru', status: 'in-review' },
        { name: 'Selena Brooks', role: 'HR Operations Lead', location: 'London', status: 'available' },
        { name: 'Marcus Lee', role: 'Compensation Analyst', location: 'Toronto', status: 'on-leave' },
      ],
    },
    {
      id: 'finance',
      name: 'Finance',
      lead: 'Daniel Ortiz',
      headcount: 21,
      budget: '$860K',
      focus: 'Forecasting, cost controls, and billing oversight',
      openPositions: 3,
      engagement: 88,
      employees: [
        { name: 'Maya Chen', role: 'Controller', location: 'New York', status: 'available' },
        { name: 'David Okafor', role: 'FP&A Manager', location: 'Lagos', status: 'available' },
        { name: 'Emily Shah', role: 'Treasury Analyst', location: 'Dubai', status: 'in-review' },
        { name: 'Sameer Ali', role: 'Accounts Manager', location: 'Doha', status: 'available' },
      ],
    },
    {
      id: 'delivery',
      name: 'Delivery',
      lead: 'Sonia Bhatia',
      headcount: 72,
      budget: '$2.1M',
      focus: 'Program execution and client delivery health',
      openPositions: 11,
      engagement: 90,
      employees: [
        { name: 'Nikhil Rao', role: 'Delivery Manager', location: 'Bengaluru', status: 'available' },
        { name: 'Lena Gomez', role: 'Solution Architect', location: 'Madrid', status: 'available' },
        { name: 'Jason Ford', role: 'Scrum Lead', location: 'Austin', status: 'in-review' },
        { name: 'Tara Singh', role: 'Product Engineer', location: 'Hyderabad', status: 'available' },
      ],
    },
    {
      id: 'engineering',
      name: 'Engineering',
      lead: 'Omar Haddad',
      headcount: 46,
      budget: '$1.8M',
      focus: 'Platform reliability, AI tooling, and system integration',
      openPositions: 8,
      engagement: 94,
      employees: [
        { name: 'Anika Verma', role: 'Platform Engineer', location: 'Pune', status: 'available' },
        { name: 'Felix Martin', role: 'Backend Engineer', location: 'Berlin', status: 'available' },
        { name: 'Chloe Thomas', role: 'AI Integrations Lead', location: 'Seattle', status: 'in-review' },
        { name: 'Ibrahim Noor', role: 'DevOps Specialist', location: 'Doha', status: 'available' },
      ],
    },
    {
      id: 'operations',
      name: 'Operations',
      lead: 'Hannah Moore',
      headcount: 21,
      budget: '$540K',
      focus: 'Service quality, SLA, and logistics orchestration',
      openPositions: 4,
      engagement: 89,
      employees: [
        { name: 'Karan Mehta', role: 'Operations Analyst', location: 'Mumbai', status: 'available' },
        { name: 'Paula Torres', role: 'Service Quality Lead', location: 'Mexico City', status: 'available' },
        { name: 'Julian Ross', role: 'Logistics Manager', location: 'Chicago', status: 'in-review' },
        { name: 'Ritika Desai', role: 'Customer Success Partner', location: 'Bengaluru', status: 'available' },
      ],
    },
  ],
};

export const fetchOrganizationData = async (useBackend = false) => {
  if (useBackend) {
    try {
      const response = await fetch('http://localhost:8080/api/organization');
      if (!response.ok) {
        throw new Error(`Backend error: ${response.status}`);
      }
      const data = await response.json();
      // Transform backend response to match frontend structure
      return {
        org: {
          name: data.organizationName,
          region: data.region,
          business: data.business,
        },
        sync: {
          source: data.sync.source,
          lastUpdated: data.sync.lastUpdated,
          status: data.sync.status,
        },
        summary: data.summary,
        departments: data.departments.map((dept) => ({
          id: dept.department.toLowerCase(),
          name: dept.department,
          lead: dept.lead,
          headcount: dept.headcount,
          budget: dept.budget,
          focus: dept.department === 'HR'
            ? 'Talent acquisition and workforce wellbeing'
            : dept.department === 'Finance'
            ? 'Forecasting, cost controls, and billing oversight'
            : dept.department === 'Delivery'
            ? 'Program execution and client delivery health'
            : dept.department === 'Engineering'
            ? 'Platform reliability, AI tooling, and system integration'
            : 'Service quality, SLA, and logistics orchestration',
          openPositions: dept.openPositions,
          engagement: dept.engagement,
          employees: dept.employees.map((emp) => ({
            name: emp.name,
            role: emp.role,
            location: emp.location,
            status: emp.status,
          })),
        })),
      };
    } catch (error) {
      console.error('Failed to fetch from backend, falling back to local data:', error);
      // Fallback to local data if backend fails
      await new Promise((resolve) => setTimeout(resolve, 450));
      return organizationBackendData;
    }
  } else {
    // Use local mock data
    await new Promise((resolve) => setTimeout(resolve, 450));
    return organizationBackendData;
  }
};
