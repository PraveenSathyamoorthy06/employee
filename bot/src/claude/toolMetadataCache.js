let cache = null
let fetchedAt = 0
const TTL = 1000 * 60 * 5 // 5 minutes

export async function fetchToolMetadata(force = false) {
  const now = Date.now()
  if (!force && cache && now - fetchedAt < TTL) return cache
  try {
    const res = await fetch('/api/anthropic/tool-metadata')
    if (!res.ok) throw new Error('Failed to fetch tool metadata')
    cache = await res.json()
    fetchedAt = now
    return cache
  } catch (e) {
    console.warn('toolMetadata fetch failed, returning empty list', e)
    return []
  }
}
