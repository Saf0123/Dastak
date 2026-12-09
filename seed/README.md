# Dastak Demo Data Seed Script

One-time Node.js script (using `firebase-admin`) to populate Firestore with demo data matched to your registered student account, or remove only demo data cleanly with `--clean`.

## Prerequisites (Windows)

1. Install [Node.js](https://nodejs.org/) (v18 or newer).
2. Download a Firebase service account key from **Firebase Console**:
   - Open your project (`dastak-2cc24`).
   - Go to **Project settings** -> **Service accounts**.
   - Click **Generate new private key** -> **Generate key**.
   - Save the JSON file as `seed\serviceAccountKey.json`.
   - `seed/serviceAccountKey.json` and `seed/node_modules/` are ignored by `.gitignore`. Never commit the key.
3. Register at least one student account in the Android app (or sign in) so your `users/{uid}` document has `universityId`, `universityName`, `city`, and `country`.

## Commands (Windows PowerShell / Command Prompt)

```powershell
cd seed
npm install
```

### Seed demo data

```powershell
node seed.js --email me@example.com
```

### Target a different Firebase project (optional)

```powershell
node seed.js --email me@example.com --yes-project your-project-id
```

### Remove all demo data

```powershell
node seed.js --email me@example.com --clean
```

## Safety Checks

- Prints the `project_id` from `seed\serviceAccountKey.json` and stops unless it matches `dastak-2cc24` (or `--yes-project <id>`).
- Asks you to re-type the `project_id` before proceeding.
- Prints document counts (and full document ID list in `--clean` mode) and requires typing `yes` before writing or deleting anything.
- Uses fixed `demo_` document IDs (plus deterministic `directChatId` pairs for direct chats) so running seed twice overwrites cleanly with `{ merge: true }` and `--clean` never deletes your personal user document or non-demo documents.
