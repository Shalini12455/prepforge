# PrepForge: AI-powered interview preparation platform

React + Spring Boot + Cloud Firestore, with JWT authentication.

## Features
- Register and log in (BCrypt password hashing, signed JWT)
- Dashboard with streak, activity heatmap, topic mastery and review queue
- DSA practice: 27 problems, JavaScript and Python run in sandboxed Web Workers, hints and AI code review
- Resume ATS score: PDF parsing, job-description keyword match, transparent scoring, AI suggestions
- Voice and video mock interviews: speech-to-text, answer-based follow-up questions, filler words, pace and clarity
- Collaborative coding: CRDT sync (Yjs) over a Spring WebSocket relay, live cursors, chat
- Personalized weekly roadmap from DSA attempts and interview scores, with spaced repetition

## Architecture
```
Browser (React, Vercel)
  |-- HTTPS + JWT ----> Spring Boot API (Render) ----> Cloud Firestore
  |-- WebSocket ------> collaboration relay |--------> Gemini API (optional)
  |-- Web Workers: run user code      |-- Web Speech API: speech-to-text
```

## Run locally
Needs Java 21, Maven 3.9+ and Node 22.12+. No Firebase or AI key is needed.

```bash
# terminal 1
cd backend
mvn spring-boot:run            # http://localhost:8080

# terminal 2
cd frontend
npm install
npm run dev                    # http://localhost:5173
```

Local data is held in memory and is cleared when the backend stops.
Deployment steps are in [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md).

## Tests
```bash
cd backend && mvn test
cd frontend && npm test
```

## API
| Method | Path | Purpose |
|---|---|---|
| POST | /api/auth/register, /api/auth/login | Get a token |
| GET | /api/auth/me | Current user |
| GET | /api/problems, /api/problems/{id} | Problem list and detail |
| POST | /api/problems/{id}/attempts, /review | Save attempt, review code |
| POST | /api/resume/analyze | Score a PDF resume |
| GET | /api/resume/history | Past scores |
| POST, GET | /api/interviews | Start, list |
| GET | /api/interviews/{id} | One interview |
| POST | /api/interviews/{id}/answers, /finish | Answer, end |
| GET, POST | /api/roadmap | Read, generate |
| PATCH | /api/roadmap/tasks | Tick a task |
| GET | /api/dashboard | Stats |
| WS | /ws/collab/{room} | Collaboration |

## Known limits
- Code runs in the browser, so pass counts are self-reported. A contest mode needs a server-side judge.
- Speech recognition depends on the browser (use Chrome or Edge) and often drops "um" and "uh".
- Video is a local preview and recording. It is not analysed.
- Without a Gemini key, interview scores measure keyword coverage and structure, not correctness.
- The ATS score is a heuristic estimate.
- Collaboration rooms and rate limits live in server memory (single instance, cleared on restart).
- The token is kept in localStorage. An HttpOnly cookie with refresh tokens is a stronger next step.

## Live demo
https://prepforge-ouge.vercel.app
