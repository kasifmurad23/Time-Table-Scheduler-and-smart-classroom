# TS-SC frontend

React + TypeScript + Vite. The existing role views and student section-code/passkey workflow use the Spring Boot REST
API; the frontend does not connect directly to a database.

## Run

```bash
npm ci
cp .env.example .env
npm run dev
```

Set `VITE_API_URL` to the backend origin (default `http://localhost:8000`). `frontend/.env.example` contains only this
public URL. Run the backend separately and configure its CORS allowlist for the frontend origin.
