// Minimal client-side Claude/guardrail config
export const CLAUDE_CLIENT_CONFIG = {
  allowedModels: [
    'claude-opus-5',
    'claude-sonnet-5',
    'claude-fable-5'
  ],
  guardrailFetchPath: '/api/anthropic/guardrails',
  toolMetadataPath: '/api/anthropic/tool-metadata'
}
