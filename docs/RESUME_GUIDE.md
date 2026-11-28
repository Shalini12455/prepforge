# Presenting this project

## Resume bullets (edit to match what you personally understand and changed)
- Built a full-stack interview preparation platform with React, Spring Boot and Cloud Firestore, secured with stateless JWT authentication.
- Implemented real-time collaborative coding using Yjs CRDTs over a custom WebSocket relay with log compaction.
- Built voice mock interviews with speech-to-text, answer-based follow-up questions and filler-word and pace analysis, with a rule-based fallback when the AI service is unavailable.
- Designed a roadmap engine that ranks weak topics and schedules spaced-repetition reviews.
- Ran user code safely in Web Workers (JavaScript and Python via WebAssembly) with execution time limits.

Add numbers only after you measure them (users, response time, test coverage).

## Interview questions to prepare
1. Why a CRDT instead of sending the whole file? How does a late joiner catch up?
2. How is a JWT verified? What are the risks of localStorage?
3. Why does the browser never access Firestore directly?
4. What happens when the AI call fails or the quota ends?
5. How would you scale the WebSocket relay to several servers? (Shared pub/sub such as Redis, plus persisted room state.)
6. Why can a user fake a pass result, and how would a server-side judge fix it?

## What to add next, in order of value
1. Server-side code judge (Judge0 or isolated containers) with Java and C++ support
2. Refresh tokens in HttpOnly cookies, email verification and password reset
3. Company-wise question sets and a timed assessment mode
4. Peer-to-peer mock interviews with WebRTC video inside collaboration rooms
5. Leaderboard, badges and weekly email reminders
6. Admin panel to add problems and questions
7. Shared state in Redis, metrics and error tracking
