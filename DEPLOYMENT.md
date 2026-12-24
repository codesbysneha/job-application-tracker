# JobTrack deployment checklist (Stage 6)

## 0. Before anything
- Never commit secrets. All values below are typed into the hosting dashboards only.
- Generate a NEW production JWT secret (do not reuse your local one):
  PowerShell:
  ```powershell
  $bytes = New-Object byte[] 48
  $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
  $rng.GetBytes($bytes)
  [Convert]::ToBase64String($bytes)
  $rng.Dispose()
  ```
  (or `openssl rand -base64 48`)

## 1. Database (Neon, free)
1. Create a project and a database. Copy the connection details.
2. JDBC URL format: `jdbc:postgresql://HOST/DBNAME?sslmode=require`
3. Username and password are separate values (do not put them in the URL).
4. The database must be EMPTY. Flyway runs V1 and creates every table on first start.
   Do NOT enable any baseline setting in production.

## 2. Backend (Docker host)
Environment variables:
| Name | Value |
|---|---|
| SPRING_PROFILES_ACTIVE | prod (already the Dockerfile default) |
| DB_URL | the JDBC URL from step 1 |
| DB_USERNAME | from Neon |
| DB_PASSWORD | from Neon |
| JWT_SECRET | the new secret from step 0 |
| CORS_ALLOWED_ORIGINS | your exact Vercel URL, e.g. https://jobtrack.vercel.app (no trailing slash) |
| APP_TIMEZONE | optional, default Asia/Kolkata |

Deploy from the repo root (the Dockerfile is there). After it starts, open
`https://YOUR-BACKEND-HOST/api/applications`. You should get a JSON 401, not a page error.

## 3. Frontend (Vercel)
1. Import the repo, set Root Directory to `frontend`.
2. Environment variable: `VITE_API_BASE_URL` = `https://YOUR-BACKEND-HOST/api`
3. In `frontend/vercel.json` replace `https://YOUR-BACKEND-HOST` in the Content-Security-Policy with your backend origin.
4. Deploy, then put the final Vercel URL into the backend `CORS_ALLOWED_ORIGINS` and redeploy the backend.

## 4. Production smoke test
- [ ] Register account A, log in, add an application, add an interview, set a follow-up date
- [ ] Register account B: it sees none of A's data
- [ ] Refresh the page: still logged in
- [ ] Log out, then open the dashboard: sent to login
- [ ] 6 wrong passwords for one email: 429 with a wait message
- [ ] Browser console: no CORS or CSP errors
- [ ] /swagger-ui.html is closed
- [ ] Neon table list shows flyway_schema_history with V1
- [ ] Delete test accounts' data if you do not want it public
