# ChitChat AI – Intelligent AI Assistant

A full-stack AI chat platform built with React, Spring Boot, MongoDB Atlas, JWT authentication, and Google Gemini.

## Features

- User registration, login, logout, profiles, JWT security, and role-based access
- Persistent conversations and messages in MongoDB
- Gemini-powered chat, regeneration, and six AI tools
- PDF and TXT document upload with document-context chat (DOC/DOCX are not supported)
- Conversation search, rename/delete, responsive history, copy actions
- Dark/light themes and responsive desktop/mobile UI
- Admin dashboard and protected user management APIs
- AI request rate limiting and 10 MB upload validation

## Technology

- Frontend: React 19, Vite, JavaScript, Tailwind CSS, React Router, Axios, Lucide
- Backend: Java 21, Spring Boot 3.4, Spring Security, MongoDB, JWT, PDFBox
- Database: MongoDB Atlas
- AI: Google Gemini API

## Repository structure

```text
frontend/
backend/
  src/main/java/com/chitchat/ai/
.devcontainer/
.env.example
```

## Codespaces setup

1. Open the repository in GitHub Codespaces.
2. Add Codespaces secrets for `SPRING_DATA_MONGODB_URI`, `JWT_SECRET`, and `GEMINI_API_KEY`.
3. Codespaces → Repository Settings → Secrets and variables → Codespaces can map secrets to this repository.
4. Rebuild or restart the Codespace after adding secrets so new processes inherit them.
5. Use the forwarded HTTPS URLs displayed by Codespaces. Do not use `localhost` for browser requests from separately forwarded services.

The backend requires both `SPRING_DATA_MONGODB_URI` and a strong `JWT_SECRET` to start. It deliberately has no local MongoDB or known-secret fallback.
`FRONTEND_URL` and `VITE_API_BASE_URL` are configuration, not secrets. Set `FRONTEND_URL` to the forwarded frontend origin if it differs from the configured default; set `VITE_API_BASE_URL` to the forwarded backend origin plus `/api` only when automatic Codespaces URL detection is insufficient.

## Environment variables

Use `.env.example` as a local configuration reference. Spring Boot and Vite do not automatically load a root `.env` file; provide variables through the process environment or the appropriate tool-specific env file. Never commit real credentials.

- `SPRING_DATA_MONGODB_URI`: MongoDB Atlas connection string
- `JWT_SECRET`: random secret of at least 32 characters
- `GEMINI_API_KEY`: Google Gemini API key used only by the backend
- `GEMINI_MODEL`: optional Gemini model override (default `gemini-3.8-flash`)
- `FRONTEND_URL`: allowed frontend origin
- `VITE_API_BASE_URL`: optional backend origin plus `/api`; Codespaces port 5173 can infer its 8080 counterpart

Example forwarded configuration:

```text
FRONTEND_URL=https://<codespace>-5173.app.github.dev
VITE_API_BASE_URL=https://<codespace>-8080.app.github.dev/api
```

## MongoDB Atlas

1. Create a MongoDB Atlas project and cluster.
2. Create a database user.
3. Allow the Codespaces network, preferably by adding your workspace IP or a controlled IP allowlist.
4. Copy the SRV connection string and set `SPRING_DATA_MONGODB_URI`.
5. The application uses the `chitchat_ai` database and creates `users`, `chats`, `messages`, and `usage_logs`.
6. MongoDB index creation is enabled for the declared unique email and query indexes. Existing duplicate emails can prevent the unique index from being created.

## Gemini setup

1. Create a Gemini API key in Google AI Studio.
2. Set `GEMINI_API_KEY` in Codespaces secrets or the backend environment.
3. The backend uses the stable `gemini-3.8-flash` model by default and sends the key in the `x-goog-api-key` header. Override with `GEMINI_MODEL` if needed.

Gemini and MongoDB remain unverified until real credentials are configured.

Uploaded PDF/TXT text is extracted on the backend and temporarily held in a bounded in-memory cache (up to 200 documents). It is owner-checked and is not persisted; cached documents are lost when the backend restarts. Conversation/message history is persisted in MongoDB.

## Run locally in Codespaces

Backend:

```bash
cd backend
mvn spring-boot:run
```

Frontend:

```bash
cd frontend
npm install
npm run dev
```

Open the forwarded port 5173 URL.

## API overview

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/auth/register` | Public |
| POST | `/api/auth/login` | Public |
| GET | `/api/auth/me` | Authenticated |
| GET | `/api/usage/me` | Authenticated |
| POST/GET | `/api/chats` | Authenticated |
| GET/PUT/DELETE | `/api/chats/{chatId}` | Owner |
| GET/POST | `/api/chats/{chatId}/messages` | Owner |
| POST | `/api/chats/{chatId}/regenerate` | Owner |
| POST | `/api/ai/{code,summarize,interview,email,translate,study}` | Authenticated |
| POST | `/api/files/upload` | Authenticated |
| GET | `/api/admin/{dashboard,users,usage}` | ADMIN |
| GET | `/api/health` | Public; reports 503 if MongoDB ping fails |

## Validation

```bash
(cd backend && mvn clean test)
(cd frontend && npm run lint && npm run build)
curl http://localhost:8080/api/health
```

The backend targets Java 21. The current environment uses Java 25, where this project's bundled Mockito/Byte Buddy needs the experimental compatibility flag for tests: `(cd backend && mvn -DargLine=-Dnet.bytebuddy.experimental=true clean test)`.
