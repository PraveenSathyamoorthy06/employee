# Emp Org — Frontend (React + Vite)

This folder contains the React + Vite frontend for the Emp Org demo application. It provides a small chat-like interface that talks to a Java backend (optional) to fetch organization data and stream agent replies.

## Quick overview

- UI: React (JSX) with Vite dev server
- Purpose: demo an enterprise assistant that fetches organization data and streams generated replies
- Backend (optional): Java Spring Boot app running on `http://localhost:8080` (project root `agents/`)

## Prerequisites

- Node.js 18+ and npm
- Java 17+ if you want to run the Java backend locally

## Quick start

From the `bot` folder:

```bash
cd bot
npm install
npm run dev
```

Open the app in your browser at the Vite URL (usually `http://localhost:5173`).

To use the Java backend (recommended for full experience), start the backend from the workspace root `agents/` (see that project's README) so `http://localhost:8080` is available.

## Available npm scripts

- `npm run dev` — start Vite dev server with HMR
- `npm run build` — build production assets
- `npm run preview` — locally preview the built production bundle

## Key files and folders

- `src/App.jsx` — main app UI and state handling for organization data, messages, and composer
- `src/rsocket/rscocketOrgData.js` — variant of the app that hooks into the backend reply stream
- `src/data/organizationData.js` — local mock data plus `fetchOrganizationData()` used to call `http://localhost:8080/api/organization`
- `src/rsocket/agentStreamClient.js` — streaming client helpers for agent replies (used by streaming UI)
- `src/main.jsx` — React entry point
- `public/` — static assets served by Vite

If you want to inspect message streaming and tool-call events, look at `src/rsocket/rscocketOrgData.js` and `src/rsocket/agentStreamClient.js`.

## UX notes implemented

- The UI shows a backend status pill and a loading indicator while organization data is fetched.
- Messages appended to the chat auto-scroll to the bottom so new content is visible.

## Working with the code

- To toggle between backend and local mock data, use the UI control `Backend ⇄ Local Data` in the topbar.
- The frontend expects the backend organization endpoint at:

```
GET http://localhost:8080/api/organization
POST http://localhost:8080/api/organization/generate-reply
```

If these endpoints are not available the app falls back to mock data defined in `src/data/organizationData.js`.

## Troubleshooting

- If the app shows "Loading…" indefinitely, check the browser console for network errors and ensure `http://localhost:8080` is reachable if `Backend` mode is enabled.
- If streaming replies fail, the app will display a friendly error message in the chat and fall back to the local generator when `Local Data` is selected.

## Next steps / ideas

- Add a visible spinner component and better accessibility labels for the loading state
- Persist chat history to localStorage for session continuity
- Introduce TypeScript and stronger lint rules

---

For more backend details see the Java project at `agents/` in the repository root.
