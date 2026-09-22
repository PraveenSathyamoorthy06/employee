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

  - name: code-review

    category: quality

    used_by:
      - review

    purpose:
      Focused code and PR reviews on changed files.

  - name: governance

    category: compliance

    used_by:
      - governance

    purpose:
      Governance artifact audit, guardrail loading, and enforcement coverage.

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

  - name: synthesiser

    category: platform

    used_by:
      - synthesiser

    purpose:
      Merge and de-duplicate coordinator-level findings into a single report.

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