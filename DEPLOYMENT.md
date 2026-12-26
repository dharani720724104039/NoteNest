# NoteNest — Production Deployment Guide (GitHub + Render + TiDB + Supabase)

This guide covers deploying **NoteNest** cleanly to **Render** (`https://notenest-faet.onrender.com`) using **TiDB Cloud / MySQL** for the database and **Supabase Storage** (`notenest-files` private bucket) for persistent file storage.

---

## 1. Environment Variables (Render Dashboard → Environment)

Never commit secrets to GitHub. Configure these in **Render → Your Service → Environment**:

| Variable | Example / Value | Notes |
|---|---|---|
| `PORT` | `8080` | Render sets `PORT` automatically; `Dockerfile` binds `-Dserver.port=${PORT:-8080}` |
| `DB_URL` | `jdbc:mysql://<tidb-host>:4000/notenest_db?sslMode=VERIFY_IDENTITY&serverTimezone=UTC` | Your TiDB Cloud or MySQL JDBC URL |
| `DB_USERNAME` | `<your-db-username>` | Database username |
| `DB_PASSWORD` | `<your-db-password>` | Database password (secret) |
| `DDL_AUTO` | `update` | Keeps Hibernate schema synced |
| `COOKIE_SECURE` | `true` | **Important:** Render serves HTTPS, so set `true` in production |
| `SUPABASE_URL` | `https://<project-ref>.supabase.co` | Your Supabase project URL (`notenest-storage`) |
| `SUPABASE_BUCKET` | `notenest-files` | Private bucket name |
| `SUPABASE_SERVICE_ROLE_KEY` | `<your-service-role-key>` | Supabase Service Role key (secret — never expose in frontend!) |
| `APP_ADMIN_EMAIL` | `admin@notenest.local` | Optional initial Admin email |
| `APP_ADMIN_PASSWORD` | `<strong-password>` | Optional initial Admin password (min 8 chars) |

> [!IMPORTANT]
> If `SUPABASE_URL`, `SUPABASE_BUCKET`, and `SUPABASE_SERVICE_ROLE_KEY` are **all** blank, NoteNest falls back to local disk (`./uploads`), which is **ephemeral** on Render and wipes on restart/redeploy. Always keep all three Supabase variables set on Render!

---

## 2. Database Migration Note (Existing Production DBs)

When `AdminService` or `NoteService` deletes a note, it now:
1. Unlinks and reopens any `note_requests` rows where `fulfilled_note_id = :noteId`.
2. Deletes `downloads` rows where `note_id = :noteId`.
3. Deletes `ratings` rows where `note_id = :noteId`.
4. Deletes the `notes` row.
5. Deletes the object `notes/{storedFilename}` from Supabase **only after** the database transaction commits.

**No manual SQL migration is required** for this fix because all 6 tables already exist and the Java service handles all 3 foreign-key dependencies cleanly before deleting the parent note.

---

## 3. Running Locally (PowerShell)

```powershell
# Optional: set your DB and Supabase variables
$env:DB_URL="jdbc:mysql://localhost:3306/notenest_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&createDatabaseIfNotExist=true"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"

# Run automated tests
.\mvnw.cmd clean test

# Build production JAR
.\mvnw.cmd clean package

# Run locally
.\mvnw.cmd spring-boot:run
```

---

## 4. Production Deployment Checklist

- [ ] `.\mvnw.cmd clean test` passes with 0 failures.
- [ ] `.\mvnw.cmd clean package` builds `target/notenest-1.0.0.jar` cleanly.
- [ ] `.env`, `*.zip`, `uploads/`, and `target/` are ignored in `.gitignore`.
- [ ] All 3 Supabase env vars (`SUPABASE_URL`, `SUPABASE_BUCKET`, `SUPABASE_SERVICE_ROLE_KEY`) are set in Render.
- [ ] `COOKIE_SECURE=true` is set in Render.
- [ ] Render logs on startup show: `Supabase Storage integration initialized for bucket 'notenest-files'.`
