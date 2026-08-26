version: 1.0

catalog_type: modes

modes:

  - name: default

    purpose:
      General operational mode.

    activation:
      - no mode explicitly selected

    behavior:
      - moderate strictness
      - evidence based

    limitations:
      - no automatic patching

  - name: execution

    purpose:
      Implementation and code modification.

    activation:
      - implement
      - build
      - create
      - modify
      - fix

    behavior:
      - file modification allowed
      - minimal implementation strategy

    outputs:
      - changed files
      - validation results

  - name: plan

    purpose:
      Change planning and impact assessment.

    activation:
      - plan
      - design
      - estimate
      - approach

    behavior:
      - read-only
      - planning focused

    outputs:
      - implementation plan
      - risks
      - impacted files

  - name: review

    purpose:
      Formal repository review.

    activation:
      - review
      - audit
      - validate
      - assess

    behavior:
      - read-only
      - evidence-backed findings

    outputs:
      - findings
      - recommendations
      - risk assessment