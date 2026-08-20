---
name: review
type: command
version: 1.0.0
description: Command to trigger repository code reviews.
triggers: [/review, review]
args:
	prNumber: {type: integer, required: false}
	filePath: {type: string, required: false}
	strictness: {type: enum, values: [low, moderate, high], default: moderate}
mode: review-mode
skill: review
---

# Review Command

Output:
- Per-file summaries
- Cross-file discrepancies
- Handoff patches (minimal)