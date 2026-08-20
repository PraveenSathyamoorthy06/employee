---
name: agents-registry
type: doc
version: 1.0.0
description: Registry of agents, commands, and skills in the repo-local .claude tree.
---

# Agents, Commands, and Skills Registry

This repository includes the following custom review and usage entry points:

- `review` — defined in `.review.agent.md` — a direct code-review agent for PRs, diffs, and design critiques.
- `review` skill — defined in `.claude/skills/review.md` — reusable repository review guidance that can be invoked as part of a broader agent flow.
- `session-status` command — defined in `.claude/commands/session-status.txt` — reports token and memory usage for the current session when the environment exposes it.

Usage
- Trigger the `review` agent by prefixing prompts with `/review:` or by including `review` and a PR/diff context in your prompt.
- Trigger the session-status command by asking for the current session’s token and memory usage or by invoking the local command file under `.claude/commands`.

Example prompts
- `/review: PR #42 - review changes to AgenticLoopService and list missing tests`
- `/review: Please review bot/src/rsocket/agentStreamClient.js for backpressure handling issues`
- `session status` / `show me token and memory usage so far in this session`

Files
- See `.review.agent.md` for the full review agent behavior, defaults, and examples.
- See `.claude/skills/review.md` for the reusable review skill.
- See `.claude/commands/session-status.txt` for the command definition.
