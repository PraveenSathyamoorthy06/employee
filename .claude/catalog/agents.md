version: 1.0

catalog_type: agents

agents:

  - name: architecture
    owner: platform-architecture
    priority: high

    purpose:
      Enterprise architecture discovery and analysis.

    triggers:
      - architecture
      - discover
      - inventory

    responsibilities:
      - Architecture inventory
      - Runtime flow analysis
      - Governance mapping
      - Config loading analysis
      - Enterprise readiness assessment

    dependencies:
      - architecture-discovery

    allowed_tools:
      - read
      - search
      - file_list

    routing_boundary:

      accepts:
        - architecture review
        - repository discovery
        - architecture inventory
        - migration planning

      rejects:
        - implementation
        - code modification
        - deployment

    outputs:
      - Architecture map
      - Runtime flow
      - Governance assessment

    confidence_keywords:
      - architecture
      - system design
      - module structure

  - name: claude
    owner: platform-ml
    priority: medium

    purpose:
      Anthropic and Claude integration analysis.

    triggers:
      - claude
      - anthropic
      - model

    responsibilities:
      - Claude runtime analysis
      - Guardrail verification
      - Model invocation discovery

    dependencies:
      - claude

    routing_boundary:

      accepts:
        - anthropic integration
        - claude configuration
        - model invocation analysis

      rejects:
        - runtime implementation
        - architecture planning

  - name: config
    owner: platform-ops
    priority: medium

    purpose:
      Configuration source discovery and precedence analysis.

    dependencies:
      - config

    routing_boundary:

      accepts:
        - config analysis
        - precedence review
        - environment troubleshooting

      rejects:
        - application implementation

  - name: governance
    owner: platform-compliance
    priority: high

    purpose:
      Governance, guardrail and enforcement assessment.

    routing_boundary:

      accepts:
        - governance review
        - compliance review
        - control assessment

      rejects:
        - code implementation

  - name: prompt

    owner: platform-ml

    purpose:
      Prompt discovery and assembly analysis.

    routing_boundary:

      accepts:
        - prompt audit
        - prompt assembly review
        - template analysis

  - name: review

    owner: platform-engineering

    purpose:
      Common evidence-based review orchestration agent.

    routing_boundary:

      accepts:
        - code review
        - architecture review
        - PR review
        - validation

  - name: routing

    owner: platform-architecture

    purpose:
      Routing and dispatch analysis.

    routing_boundary:

      accepts:
        - router analysis
        - routing logic
        - dispatch investigation

  - name: runtime

    owner: platform-architecture

    purpose:
      Runtime flow discovery.

    routing_boundary:

      accepts:
        - execution flow
        - controller tracing
        - runtime behavior

  - name: security-agent

    owner: platform-security

    priority: high

    purpose:
      Security sensitive flow analysis.

    routing_boundary:

      accepts:
        - auth review
        - authorization review
        - data flow security

  - name: skill-agent

    purpose:
      Skill inventory and validation.

    routing_boundary:

      accepts:
        - skill analysis
        - skill mapping

  - name: synthesiser-agent

    purpose:
      Evidence synthesis and summarization.

    routing_boundary:

      accepts:
        - summarization
        - migration notes
        - executive summaries

  - name: tool-agent

    purpose:
      Tool registry and permission analysis.

    routing_boundary:

      accepts:
        - tool discovery
        - tool governance