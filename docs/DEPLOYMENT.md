# Setup and deployment, step by step

Order: run locally, push to GitHub, Firebase, Gemini key, Render (backend),
Vercel (frontend), connect the two. Menu names can change slightly over time.

## 1. Run it locally first
Install Java 21, Maven 3.9+, Node 22.12+ and Git.

```bash
cd backend
mvn test
mvn spring-boot:run
```
In a second terminal:
```bash
cd frontend
npm install
npm run dev
```
Open http://localhost:5173, register and try each page. This uses the in-memory store.

## 2. Push to GitHub
Create an empty repository on github.com, then from the `prepforge` folder:
```bash
git init
git add .
git commit -m "PrepForge: interview preparation platform"
git branch -M main
git remote add origin https://github.com/YOUR_NAME/prepforge.git
git push -u origin main
```
Commit `frontend/package-lock.json`; the CI workflow needs it.
Check the **Actions** tab: both jobs should turn green.

## 3. Create the Firebase database
1. Go to https://console.firebase.google.com and click **Create a project** (Analytics is not needed).
2. Open **Databases & Storage > Firestore** and click **Create database**.
3. If asked for an edition, choose **Standard**. Keep the database ID `(default)`.
4. Location: **asia-southeast1 (Singapore)**, close to the Render region used below. It cannot be changed later.
5. Choose **Production mode**, then **Create**.
6. Open the **Rules** tab, paste the contents of `firebase/firestore.rules`, and **Publish**.

You do not create collections or indexes. The app creates `users`, `attempts`,
`interviews`, `resumeReports` and `roadmaps` on first use.

## 4. Get the server key
1. **Project settings (gear icon) > Service accounts**.
2. Click **Generate new private key** and save the file, for example as `serviceAccount.json`, **outside the project folder**.
3. Convert it to a single Base64 line:

macOS / Linux
```bash
base64 < serviceAccount.json | tr -d '\n'
```
Windows PowerShell
```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("serviceAccount.json")) | Set-Clipboard
```

This key gives full access to your database. Never commit it, paste it into the
frontend or share it. If it leaks, delete it in Google Cloud and create a new one.

## 5. Connect your local backend to Firebase
macOS / Linux
```bash
cd backend
export APP_STORE=firestore
export JWT_SECRET="$(openssl rand -base64 48)"
export FIREBASE_SERVICE_ACCOUNT_BASE64="$(base64 < /path/to/serviceAccount.json | tr -d '\n')"
mvn spring-boot:run
```
Windows PowerShell
```powershell
cd backend
$env:APP_STORE="firestore"
$env:JWT_SECRET="put-a-long-random-string-of-at-least-32-characters-here"
$env:FIREBASE_SERVICE_ACCOUNT_BASE64=[Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\path\serviceAccount.json"))
mvn spring-boot:run
```
Register a new account in the app, then refresh the Firestore **Data** tab. A
`users` collection should appear, with a password hash (never the password).

## 6. Gemini API key (optional, for real AI feedback)
1. Open https://aistudio.google.com, sign in and choose **Get API key > Create API key**.
2. Locally: `export GEMINI_API_KEY=your-key` (PowerShell: `$env:GEMINI_API_KEY="your-key"`) and restart.
3. `http://localhost:8080/api/health` should show `"ai":true`. This only confirms a key is set.
4. Submit an interview answer. It should be labelled **AI feedback**. If it says
   **Rule-based**, read the backend log for the reason.

If the model name is rejected, set `GEMINI_MODEL` to a current model listed in AI
Studio. On the free tier, Google may use submitted content to improve its
products, so test with a sample resume and tell your users.

## 7. Deploy the backend on Render
1. Sign up at https://render.com with GitHub.
2. **New > Blueprint**, select your repository. Render reads `render.yaml`.
3. Enter the values it asks for:
   - `ALLOWED_ORIGINS`: `http://localhost:5173` for now (changed in step 9)
   - `FIREBASE_SERVICE_ACCOUNT_BASE64`: the line from step 4
   - `GEMINI_API_KEY`: your key, or leave empty
4. Apply, and wait for the first build.
5. Open `https://YOUR-SERVICE.onrender.com/api/health`. Expect `"status":"ok"`.

Manual alternative: **New > Web Service**, select the repo, Root Directory
`backend`, Language **Docker**, Instance Type **Free**, Region **Singapore**,
Health Check Path `/api/health`, and add the variables from `render.yaml`
(type your own random `JWT_SECRET`, 32+ characters).

## 8. Deploy the frontend on Vercel
1. Sign up at https://vercel.com with GitHub.
2. **Add New > Project**, import the repository.
3. Set **Root Directory** to `frontend`. Framework preset: **Vite**.
4. Add the environment variable `VITE_API_URL` = `https://YOUR-SERVICE.onrender.com` (no trailing slash).
5. **Deploy**, then copy the production URL.

`VITE_API_URL` is read at build time. After changing it, redeploy.

## 9. Connect the two
1. In Render, open the service, **Environment**, and set
   `ALLOWED_ORIGINS` = `https://YOUR-APP.vercel.app`
   (several values may be separated by commas; add `http://localhost:5173` if you want local access).
2. Save and let it redeploy.

Vercel preview URLs differ from the production URL, so they are blocked unless added.

## 10. Final checklist
- [ ] Register, log out, log in
- [ ] Solve a problem in JavaScript and one in Python
- [ ] Upload a PDF resume
- [ ] Voice interview in Chrome (allow the microphone)
- [ ] Video interview (allow the camera)
- [ ] Open one collaboration room in two browsers
- [ ] Generate a roadmap
- [ ] Confirm the documents appear in Firestore

## Troubleshooting
| Symptom | Likely cause and fix |
|---|---|
| First request takes a minute or more | Free Render services sleep after 15 idle minutes. Open the site a few minutes before a demo. |
| "Cannot reach the server" or CORS error | `ALLOWED_ORIGINS` must match the Vercel URL exactly; check `VITE_API_URL`. |
| Backend exits: "Set JWT_SECRET" or "at least 32 characters" | Set a long random `JWT_SECRET`. |
| Backend exits mentioning credentials or Base64 | The service account value is missing or was cut off. Copy it again. |
| Firestore `NOT_FOUND` | The database was not created, or its ID is not `(default)`. |
| Firestore `PERMISSION_DENIED` | Key belongs to another project, or the Firestore API is not enabled. |
| Render runs out of memory | Check logs; lower `MaxRAMPercentage` in `JAVA_OPTS`. |
| Refreshing a page shows 404 on Vercel | Root Directory must be `frontend` so `vercel.json` is used. |
| Collaboration shows "refused" | Log in again, or the room is full (8 people). |
| Build fails on Render or in CI with a Java error | Run `mvn test` locally and read the first error. |

## Free tier notes
Check the current limits on each provider's pricing page. Firestore, Render,
Vercel (Hobby is for non-commercial use) and Gemini all have quotas.
