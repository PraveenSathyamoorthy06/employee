import { RSocketConnector } from 'rsocket-core'
import { WebsocketClientTransport } from 'rsocket-websocket-client'

const RSOCKET_URL = 'ws://localhost:7000/rsocket'
const ROUTE = 'agent.stream'

// How many stream events we ask the server for at a time. Requesting a small window
// instead of "as many as you have" is what makes backpressure real on the client side:
// the server won't push more than this until we ask again.
const REQUEST_WINDOW = 8

const textEncoder = new TextEncoder()
const textDecoder = new TextDecoder()

let rsocket = null
let connecting = null
let resumeToken = null
const statusListeners = new Set()

export const ConnectionStatus = {
  DISCONNECTED: 'disconnected',
  CONNECTING: 'connecting',
  CONNECTED: 'connected',
  RESUMED: 'resumed',
}

function setStatus(status) {
  statusListeners.forEach((listener) => listener(status))
}

export function onConnectionStatusChange(listener) {
  statusListeners.add(listener)
  return () => statusListeners.delete(listener)
}

// Encodes a single RSocket route as routing-extension metadata (mime
// "message/x.rsocket.routing.v0"): a one-byte length prefix followed by the UTF-8
// route bytes. We only ever send one route, so composite metadata isn't needed.
function encodeRouteMetadata(route) {
  const routeBytes = textEncoder.encode(route)
  const buffer = new Uint8Array(1 + routeBytes.length)
  buffer[0] = routeBytes.length
  buffer.set(routeBytes, 1)
  return buffer
}

function buildConnector() {
  return new RSocketConnector({
    setup: {
      keepAlive: 30000,
      lifetime: 180000,
      dataMimeType: 'application/json',
      metadataMimeType: 'message/x.rsocket.routing.v0',
    },
    transport: new WebsocketClientTransport({ url: RSOCKET_URL }),
    resume: {
      tokenGenerator: () => {
        if (!resumeToken) {
          resumeToken = `emp-org-${Date.now()}-${Math.random().toString(36).slice(2)}`
        }
        return resumeToken
      },
      cacheSize: 100 * 1024,
      sessionDuration: 120000,
    },
  })
}

async function connect() {
  if (rsocket) return rsocket
  if (connecting) return connecting

  setStatus(ConnectionStatus.CONNECTING)
  const wasResuming = resumeToken !== null
  connecting = buildConnector()
    .connect()
    .then((socket) => {
      rsocket = socket
      connecting = null
      setStatus(wasResuming ? ConnectionStatus.RESUMED : ConnectionStatus.CONNECTED)

      socket.onClose(() => {
        rsocket = null
        setStatus(ConnectionStatus.DISCONNECTED)
      })

      return socket
    })
    .catch((error) => {
      connecting = null
      setStatus(ConnectionStatus.DISCONNECTED)
      throw error
    })

  return connecting
}

/**
 * Streams agentic-loop progress for a prompt over RSocket. Calls `onEvent` for every
 * AgentStreamEvent (TOOL_CALL/TOOL_RESULT/ASSISTANT_TEXT/END_TURN/ERROR) as it arrives,
 * `onComplete` when the stream ends normally, and `onError` if the connection itself fails
 * (as opposed to an in-band ERROR event, which goes through `onEvent`).
 *
 * Returns a cancel function.
 */
export async function streamAgentReply(
  { prompt, selectedDepartment, model },
  { onEvent, onComplete, onError },
) {
  let socket
  try {
    socket = await connect()
  } catch (error) {
    onError?.(error)
    return () => {}
  }

  const payload = {
    data: textEncoder.encode(JSON.stringify({ prompt, selectedDepartment, model })),
    metadata: encodeRouteMetadata(ROUTE),
  }

  let requestable = null
  requestable = socket.requestStream(payload, REQUEST_WINDOW, {
    onNext: (streamPayload, isComplete) => {
      if (streamPayload.data) {
        try {
          const event = JSON.parse(textDecoder.decode(streamPayload.data))
          onEvent?.(event)
        } catch (parseError) {
          onError?.(parseError)
        }
      }
      if (isComplete) {
        onComplete?.()
      } else {
        // Ask for the next window only once we've consumed this one - real backpressure,
        // not an unbounded "give me everything" request up front.
        requestable?.request(REQUEST_WINDOW)
      }
    },
    onComplete: () => onComplete?.(),
    onError: (error) => onError?.(error),
    onExtension: () => {},
  })

  return () => requestable?.cancel()
}
