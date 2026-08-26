version: 1.0

catalog_type: skills

skills:

  - name: architecture-discover

    category: architecture

    used_by:
      - architecture

    purpose:
      Repository architecture discovery.

    scenarios:
      - architecture analysis
      - module discovery
      - system inventory

    outputs:
      - Evidence
      - Observation
      - Recommendation

  - name: architecture-review

    category: review

    used_by:
      - review

    purpose:
      Architecture gap analysis.

    scenarios:
      - architecture compliance
      - architecture validation
      - governance review

  - name: claude

    category: ai-platform

    used_by:
      - claude

    purpose:
      Claude integration assessment.

  - name: config

    category: operations

    purpose:
      Configuration hierarchy analysis.

  - name: employee-search

    category: business

    purpose:
      Employee lookups.

    required_inputs:
      - employee_name

  - name: manager-insights

    category: business

    purpose:
      Department leadership analysis.

  - name: org-comparison

    category: business

    purpose:
      Department comparison.

  - name: prompt

    category: ai-platform

    purpose:
      Prompt discovery.

  - name: reporting

    category: business

    purpose:
      Reporting and summary generation.

  - name: review

    category: quality

    purpose:
      Code and PR reviews.

  - name: routing

    category: architecture

    purpose:
      Routing logic inspection.

  - name: runtime

    category: architecture

    purpose:
      Runtime path analysis.

  - name: security

    category: security

    purpose:
      Authentication and data flow review.

  - name: skill

    category: platform

    purpose:
      Skill validation.

  - name: tool

    category: platform

    purpose:
      Tool registry analysis.

  - name: workforce-analytics

    category: business

    purpose:
      Workforce analysis.

    business_keywords:
      - headcount
      - staffing
      - engagement
      - hiring