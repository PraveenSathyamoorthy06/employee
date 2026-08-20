import { useEffect, useMemo, useRef, useState } from 'react'
import { fetchOrganizationData } from './data/organizationData'
import { ConnectionStatus, onConnectionStatusChange, streamAgentReply } from './rsocket/agentStreamClient'
import './App.css'

const starterMessages = [
  {
    id: 1,
    sender: 'agent',
    kind: 'final',
    text: 'I can help with workforce coordination, leave reviews, hiring plans, and delivery staffing across your departments. Ask about HR, Finance, or Delivery.',
  },
]

const quickPrompts = [
  'Show HR staffing',
  'Finance budget health',
  'Delivery capacity',
  'Who leads the org?',
]

const MODEL_OPTIONS = [
  { id: 'claude-opus-5', label: 'Claude Opus 5' },
  { id: 'claude-sonnet-5', label: 'Claude Sonnet 5' },
  { id: 'claude-fable-5', label: 'Claude Fable 5' },
  { id: 'claude-haiku-4-5-20251001', label: 'Claude Haiku 4.5' },
]

const CONNECTION_LABELS = {
  [ConnectionStatus.CONNECTING]: 'Connecting...',
  [ConnectionStatus.CONNECTED]: 'Live stream connected',
  [ConnectionStatus.RESUMED]: 'Stream resumed',
  [ConnectionStatus.DISCONNECTED]: 'Stream disconnected',
}

const CONNECTION_COLORS = {
  [ConnectionStatus.CONNECTING]: '#facc15',
  [ConnectionStatus.CONNECTED]: '#3b82f6',
  [ConnectionStatus.RESUMED]: '#a78bfa',
  [ConnectionStatus.DISCONNECTED]: '#64748b',
}

// Turns one backend AgentStreamEvent into a chat bubble. Intermediate steps (tool
// calls/results, assistant "thinking" text) get a short collapsed summary plus the full
// text revealed on click; only the final end_turn/error event is a normal, uncollapsed bubble.
function eventToMessage(event) {
  const id = `${Date.now()}-${Math.random().toString(36).slice(2)}`

  if (event.type === 'TOOL_CALL') {
    return {
      id,
      sender: 'agent',
      kind: 'intermediate',
      summary: `🔧 Calling ${event.toolName}...`,
      text: `Calling tool "${event.toolName}" (id: ${event.toolUseId})`,
    }
  }
  if (event.type === 'TOOL_RESULT') {
    const label = event.isError ? '⚠️ Tool error' : '✅ Tool result'
    return {
      id,
      sender: 'agent',
      kind: 'intermediate',
      summary: `${label}: ${event.toolName}`,
      text: event.content,
    }
  }
  if (event.type === 'ASSISTANT_TEXT') {
    const short = event.content.length > 80 ? `${event.content.slice(0, 80)}…` : event.content
    return { id, sender: 'agent', kind: 'intermediate', summary: `💭 ${short}`, text: event.content }
  }
  // END_TURN or ERROR - the final message, rendered normally (not collapsed).
  return { id, sender: 'agent', kind: 'final', text: event.content }
}

function App() {
  const [orgData, setOrgData] = useState(null)
  const [selectedDepartment, setSelectedDepartment] = useState('all')
  const [messages, setMessages] = useState(starterMessages)
  const [input, setInput] = useState('')
  const [useBackend, setUseBackend] = useState(true)
  const [isLoading, setIsLoading] = useState(true)
  const [model, setModel] = useState(MODEL_OPTIONS[0].id)
  const [expandedIds, setExpandedIds] = useState(() => new Set())
  const [connectionStatus, setConnectionStatus] = useState(ConnectionStatus.DISCONNECTED)

  const eventQueueRef = useRef([])
  const flushTimerRef = useRef(null)
  const messagesRef = useRef(null)
  const messagesEndRef = useRef(null)

  useEffect(() => onConnectionStatusChange(setConnectionStatus), [])

  // Batches incoming stream events instead of calling setMessages once per event, so a
  // burst of tool calls/results doesn't thrash React with dozens of renders in a row.
  const flushQueue = () => {
    if (flushTimerRef.current) {
      clearTimeout(flushTimerRef.current)
      flushTimerRef.current = null
    }
    if (eventQueueRef.current.length === 0) return
    const batch = eventQueueRef.current
    eventQueueRef.current = []
    setMessages((current) => [...current, ...batch])
  }

  const queueMessage = (message) => {
    eventQueueRef.current.push(message)
    if (eventQueueRef.current.length >= 5) {
      flushQueue()
    } else if (!flushTimerRef.current) {
      flushTimerRef.current = setTimeout(flushQueue, 120)
    }
  }

  useEffect(() => () => {
    if (flushTimerRef.current) clearTimeout(flushTimerRef.current)
  }, [])

  useEffect(() => {
    if (messagesEndRef.current) {
      try {
        messagesEndRef.current.scrollIntoView({ behavior: 'smooth' })
      } catch (e) {
        messagesEndRef.current.scrollIntoView()
      }
    }
  }, [messages])

  const toggleExpanded = (id) => {
    setExpandedIds((current) => {
      const next = new Set(current)
      if (next.has(id)) {
        next.delete(id)
      } else {
        next.add(id)
      }
      return next
    })
  }

  useEffect(() => {
    let ignore = false

    setIsLoading(true)
    fetchOrganizationData(useBackend).then((payload) => {
      if (!ignore) {
        setOrgData(payload)
        setSelectedDepartment(payload.departments[0]?.id ?? 'all')
        setIsLoading(false)
      }
    }).catch((error) => {
      console.error('Failed to load organization data:', error)
      setIsLoading(false)
    })

    return () => {
      ignore = true
    }
  }, [useBackend])

  const visibleDepartments = useMemo(() => {
    if (!orgData) return []

    return selectedDepartment === 'all'
      ? orgData.departments
      : orgData.departments.filter((department) => department.id === selectedDepartment)
  }, [orgData, selectedDepartment])

  const summaryCards = useMemo(() => {
    if (!orgData) return []

    return [
      { label: 'Total employees', value: orgData.summary.totalEmployees },
      { label: 'Departments', value: orgData.summary.departments },
      { label: 'Active projects', value: orgData.summary.activeProjects },
      { label: 'Focus metric', value: orgData.summary.focusMetric },
    ]
  }, [orgData])

  const sendPrompt = async (promptText = input) => {
    const trimmed = promptText.trim()
    if (!trimmed || !orgData) return

    setMessages((current) => [
      ...current,
      { id: Date.now(), sender: 'user', kind: 'final', text: trimmed },
    ])
    setInput('')

    if (!useBackend) {
      const reply = generateAgentReply(trimmed, orgData, selectedDepartment)
      setMessages((current) => [
        ...current,
        { id: Date.now() + 1, sender: 'agent', kind: 'final', text: reply },
      ])
      return
    }

    const fail = () => {
      flushQueue()
      setMessages((current) => [
        ...current,
        { id: Date.now() + 1, sender: 'agent', kind: 'final', text: 'Failed to generate reply. Please try again.' },
      ])
    }

    try {
      await streamAgentReply(
        { prompt: trimmed, selectedDepartment, model },
        {
          onEvent: (event) => queueMessage(eventToMessage(event)),
          onComplete: () => flushQueue(),
          onError: (error) => {
            console.error('Error streaming reply:', error)
            fail()
          },
        },
      )
    } catch (error) {
      console.error('Error generating reply:', error)
      fail()
    }
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand-block">
          <div className="brand-mark">AI</div>
          <div>
            <p className="eyebrow">Enterprise agent</p>
            <h1>Emp Org</h1>
          </div>
        </div>

        <div className="filter-block">
          <button
            type="button"
            className={selectedDepartment === 'all' ? 'department-chip active' : 'department-chip'}
            onClick={() => setSelectedDepartment('all')}
          >
            All departments
          </button>

          {orgData?.departments.map((department) => (
            <button
              key={department.id}
              type="button"
              className={selectedDepartment === department.id ? 'department-chip active' : 'department-chip'}
              onClick={() => setSelectedDepartment(department.id)}
            >
              {department.name}
            </button>
          ))}
        </div>

        <div className="sidebar-statuses">
          <div className="backend-status compact">
            <span className="status-dot" style={{ background: useBackend ? '#3b82f6' : '#4ade80' }} />
            <div>
              <strong>{useBackend ? 'Java Backend' : 'Local Data'}</strong>
              <p>
                {isLoading
                  ? 'Loading...'
                  : useBackend
                  ? 'Connected to localhost:8080'
                  : 'Using mock data'}
              </p>
            </div>
          </div>

          {useBackend && (
            <div className="backend-status compact">
              <span className="status-dot" style={{ background: CONNECTION_COLORS[connectionStatus] }} />
              <div>
                <strong>Reply stream</strong>
                <p>{CONNECTION_LABELS[connectionStatus]}</p>
              </div>
            </div>
          )}
        </div>
      </aside>

      <main className="main-panel">
        <header className="topbar">
          <div>
            <p className="eyebrow">Workflow intelligence</p>
            <h2>{orgData?.org.name ?? 'Northstar Operations'}</h2>
          </div>
          <div style={{ display: 'flex', gap: '12px', alignItems: 'center' }}>
            <button
              type="button"
              onClick={() => setUseBackend(!useBackend)}
              style={{
                padding: '8px 14px',
                borderRadius: '8px',
                border: 'none',
                background: useBackend ? 'rgba(96, 165, 250, 0.2)' : 'rgba(148, 163, 184, 0.1)',
                color: useBackend ? '#dbeafe' : '#94a3b8',
                cursor: 'pointer',
                fontSize: '13px',
                fontWeight: '500',
                transition: 'all 0.2s ease',
              }}
              onMouseEnter={(e) => {
                e.target.style.background = useBackend ? 'rgba(96, 165, 250, 0.3)' : 'rgba(148, 163, 184, 0.15)'
              }}
              onMouseLeave={(e) => {
                e.target.style.background = useBackend ? 'rgba(96, 165, 250, 0.2)' : 'rgba(148, 163, 184, 0.1)'
              }}
            >
              {isLoading ? '⟳ Loading...' : useBackend ? '🔗 Backend' : '📄 Local Data'}
            </button>
            <div className="sync-pill">
              {useBackend ? '🔗 Backend sync' : '📄 Local data'}
            </div>
          </div>
        </header>

        <section className="stats-grid">
          {summaryCards.map((card) => (
            <div key={card.label} className="stat-card">
              <span>{card.label}</span>
              <strong>{card.value}</strong>
            </div>
          ))}
        </section>

        <section className="content-grid">
          <div className="chat-panel">
            <div className="panel-header">
              <div>
                <p className="eyebrow">Agent workspace</p>
                <h3>Department assistant</h3>
              </div>
            </div>

            {isLoading && (
              <div className="loading-indicator">Loading organization data…</div>
            )}
            <div className="messages" ref={messagesRef}>
              {messages.map((message) => {
                const isIntermediate = message.kind === 'intermediate'
                const isExpanded = expandedIds.has(message.id)
                const bodyText = isIntermediate && !isExpanded ? message.summary : message.text
                const className = [
                  'message',
                  message.sender === 'user' ? 'user' : 'agent',
                  isIntermediate ? 'intermediate' : '',
                  isIntermediate && isExpanded ? 'expanded' : '',
                ].filter(Boolean).join(' ')

                return (
                  <div
                    key={message.id}
                    className={className}
                    onClick={isIntermediate ? () => toggleExpanded(message.id) : undefined}
                    role={isIntermediate ? 'button' : undefined}
                    tabIndex={isIntermediate ? 0 : undefined}
                  >
                    <span>{message.sender === 'user' ? 'You' : 'Emp Org'}</span>
                    <p>{bodyText}</p>
                  </div>
                )
              })}
              <div ref={messagesEndRef} />
            </div>

            <div className="quick-actions">
              {quickPrompts.map((prompt) => (
                <button key={prompt} type="button" onClick={() => sendPrompt(prompt)}>
                  {prompt}
                </button>
              ))}
            </div>

            <div className="composer-shell">
              

              <div className="composer">
                <input
                  type="text"
                  value={input}
                  onChange={(event) => setInput(event.target.value)}
                  onKeyDown={(event) => {
                    if (event.key === 'Enter') sendPrompt()
                  }}
                  placeholder="Ask about teams, staffing, people, or delivery status..."
                />
                <div className="composer-model-picker">
                  <select id="model-select" value={model} onChange={(event) => setModel(event.target.value)}>
                    {MODEL_OPTIONS.map((option) => (
                      <option key={option.id} value={option.id}>{option.label}</option>
                    ))}
                  </select>
                </div>
                <button type="button" onClick={() => sendPrompt()}>
                  Send
                </button>
              </div>
            </div>
          </div>

          <div className="insights-panel">
            <div className="panel-header">
              <div>
                <p className="eyebrow">Backend payload</p>
                <h3>Department overview</h3>
              </div>
            </div>

            <div className="department-list">
              {visibleDepartments.map((department) => (
                <article key={department.id} className="department-card">
                  <div className="department-header">
                    <div>
                      <p className="eyebrow">{department.name}</p>
                      <h4>{department.lead}</h4>
                    </div>
                    <span className="pill">{department.headcount} people</span>
                  </div>

                  <p className="department-focus">{department.focus}</p>

                  <ul className="mini-stats">
                    <li>
                      <span>Open roles</span>
                      <strong>{department.openPositions}</strong>
                    </li>
                    <li>
                      <span>Engagement</span>
                      <strong>{department.engagement}%</strong>
                    </li>
                    <li>
                      <span>Budget</span>
                      <strong>{department.budget}</strong>
                    </li>
                  </ul>

                  <div className="team-list">
                    {department.employees.map((person) => (
                      <div key={`${department.id}-${person.name}`} className="team-member">
                        <div>
                          <strong>{person.name}</strong>
                          <span>{person.role}</span>
                        </div>
                        <small>{person.status}</small>
                      </div>
                    ))}
                  </div>
                </article>
              ))}
            </div>
          </div>
        </section>
      </main>
    </div>
  )
}

function generateAgentReply(prompt, orgData, selectedDepartment) {
  const normalized = prompt.toLowerCase()
  const departmentMap = Object.fromEntries(orgData.departments.map((department) => [department.id, department]))

  let targetDepartment = departmentMap[selectedDepartment]
  if (selectedDepartment === 'all') {
    const keywords = ['hr', 'finance', 'delivery', 'engineering', 'operations']
    const match = keywords.find((keyword) => normalized.includes(keyword))
    targetDepartment = match ? departmentMap[match] : orgData.departments[0]
  }

  if (!targetDepartment) {
    return 'The org data is currently unavailable. Please refresh the backend sync and try your query again.'
  }

  if (normalized.includes('who leads') || normalized.includes('lead') || normalized.includes('manager')) {
    return `${targetDepartment.name} is led by ${targetDepartment.lead}. The team currently supports ${targetDepartment.headcount} employees and is focused on ${targetDepartment.focus.toLowerCase()}.`
  }

  if (normalized.includes('budget') || normalized.includes('cost') || normalized.includes('finance')) {
    return `The latest finance payload shows ${targetDepartment.name} operating with a ${targetDepartment.budget} budget, with ${targetDepartment.openPositions} open roles and engagement at ${targetDepartment.engagement}%.`
  }

  if (normalized.includes('staff') || normalized.includes('headcount') || normalized.includes('employee') || normalized.includes('team')) {
    const roster = targetDepartment.employees.slice(0, 3).map((person) => `${person.name} (${person.role})`).join(', ')
    return `The backend snapshot for ${targetDepartment.name} includes ${targetDepartment.headcount} employees. Current team highlights are ${roster}.`
  }

  if (normalized.includes('delivery') || normalized.includes('capacity') || normalized.includes('project')) {
    return `Delivery capacity is healthy. ${targetDepartment.name} has ${targetDepartment.openPositions} open roles and focus areas around ${targetDepartment.focus.toLowerCase()}.`
  }

  if (normalized.includes('hr')) {
    return `HR is tracking ${targetDepartment.openPositions} open requisitions and ${(targetDepartment.engagement ?? 90)}% engagement. Current staffing is balanced to support hiring, onboarding, and employee relations.`
  }

  return `Using the live backend data, ${targetDepartment.name} has ${targetDepartment.headcount} team members, is led by ${targetDepartment.lead}, and is focused on ${targetDepartment.focus.toLowerCase()}. The current operational snapshot suggests ${targetDepartment.engagement}% engagement with ${targetDepartment.openPositions} open roles.`
}

export default App
