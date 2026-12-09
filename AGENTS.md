# AGENTS.md

This file describes how the RoomMate project is structured, the architectural rules that must be followed, and the gotchas that have already been discovered and fixed. Any LLM working on this codebase should read this file completely before making changes.

If you are about to write code that contradicts anything here, **stop and reconsider** — the rules below exist because we already tried the alternative and it broke.

---

## 1. Project Overview

**RoomMate** is a room and roommate assignment portal for WSU residence halls. Students submit their preferences, RAs and Admins run a matching algorithm, and students retrieve their assigned roommate.

**Deployment model:** A single Java backend (HTTP server + SQLite) and a static HTML/CSS/JS frontend. The frontend and backend run as **two separate processes** during development (`localhost:8000` for frontend, `localhost:8080` for backend) and communicate via `fetch` with cookies.

---

## 2. Tech Stack (Do Not Substitute)

| Layer | Technology | Reason |
|---|---|---|
| Backend runtime | Plain Java 17 + `com.sun.net.httpserver.HttpServer` | No Spring, no Tomcat, no Netty. Frameworks were explicitly rejected to keep the codebase teachable. |
| Build | Maven with `maven-shade-plugin` | Produces a single fat JAR. |
| Database | SQLite via `org.xerial:sqlite-jdbc` | Two separate `.db` files, not one. |
| JSON | Gson (`com.google.code.gson`) | Used both for HTTP payloads and for reading config files. |
| Password hashing | Argon2id via `de.mkammerer:argon2-jvm` | **Never** plaintext, MD5, SHA-family, or bcrypt. |
| Frontend | Vanilla HTML/CSS/JS | No React, no Vue, no build step. |
| Frontend server | `python3 -m http.server` (dev) | GitHub Pages or `StaticFileHandler` in production. |

Do not introduce new dependencies without a strong reason. If you must, update `pom.xml` and note it in a commit message.

---

## 3. Directory Structure

```
RoomMate/
├── code/
│   ├── backend/
│   │   ├── pom.xml
│   │   ├── run-backend.py
│   │   └── src/main/java/com/roommate/
│   │       ├── Main.java
│   │       ├── Databases/      (Database, LoginDatabase, PreferencesDatabase)
│   │       ├── Handlers/       (ApiEndpoint, ApiRouter, one class per endpoint)
│   │       ├── Models/         (User, Student, RA, Admin, Match, Dorm)
│   │       └── Services/       (MatchingService, PasswordService, PreferencesService, SessionStore, UserDao)
│   └── frontend/
│       ├── index.html
│       ├── admin/              (admin_dashboard.html)
│       ├── homepage/           (homepage.html, view_assignment.html, ...)
│       ├── login/              (login.html, getAccount.js)
│       ├── new_account/        (new_account_creation.html, createAccount.js)
│       ├── preferences/        (add_preferences.html, modify_preferences.html, preferences_utils.js, ...)
│       ├── roommate/           (view_floor.html, ...)
│       ├── session/            (loadSession.js, logout.js, access_denied.html)
│       └── site-header.css
├── conf/
│   ├── preferences.json        (the schema for all preferences)
│   ├── dorms.json              (per-dorm constraints)
│   ├── rules.json              (cross-preference validation rules)
│   └── emailList.json          (RA email allowlist)
└── databases/
    ├── logins.db               (users + matches; gitignored)
    └── preferences.db          (student_preferences; gitignored)
```

**Do not** add new top-level directories without discussion. **Do not** commit `.db` files.

---

## 4. Configuration via Environment Variables

Never hardcode paths, ports, or credentials. The following env vars are the canonical configuration surface:

| Variable | Default | Purpose |
|---|---|---|
| `PORT` | `8080` | Backend HTTP port |
| `LOGIN_DB` | `logins.db` | Path to login database |
| `PREF_DB` | `preferences.db` | Path to preferences database |
| `CONF_DIR` | `configuration` | Directory containing `preferences.json`, `dorms.json`, `rules.json`, `emailList.json` |
| `STATIC_DIR` | `../frontend` | Static files directory (used by `StaticFileHandler`) |
| `ADMIN_EMAIL` | *(none)* | Optional: seeds an admin account on first startup |
| `ADMIN_PASSWORD` | *(none)* | Optional: password for the seeded admin |

**Files that read config must use `System.getenv().getOrDefault(...)`**. If you find a hardcoded path like `src/main/java/com/roommate/emailList.json`, that's a bug — fix it to use `CONF_DIR`.

---

## 5. The Core Architectural Rule: **Everything Is Dynamic**

The single most important rule in this codebase: **preferences are defined in `conf/preferences.json`, not in code.**

If a student adds a "temperature_preference" to `preferences.json`, the system must:
- Automatically show it on the form
- Automatically validate it
- Automatically store it in the database (via `PreferencesService`)
- Automatically include it in the matching algorithm
- Automatically display it on the submission page

**Without any Java or JavaScript changes.** This has been tested and works.

### Consequences of this rule:

- **Do not** add `String firstName; String lastName;` fields to `Student`. Preferences live in `Map<String, String> preferences`.
- **Do not** hardcode preference keys (`dorm`, `sleep_time`, etc.) in business logic unless they are truly universal (see §7).
- **Do not** write SQL `INSERT` statements with fixed columns. `PreferencesService.writePreferences()` builds them dynamically.
- **Do not** write `if (formData.dorm === "Regents")` in the frontend. `preferences_utils.js` reads `dorms.json` and `rules.json` to validate.
- **Do not** add a new `CREATE TABLE` column to `preferences.db`. The `student_preferences` table is regenerated from the JSON schema on startup.

If you need to add a new validation rule (e.g., "students in McEachern must be 19+"), add it to `rules.json`, not to a Java `if` block.

---

## 6. The Router / Handler Pattern

### `ApiEndpoint` (interface)
Every endpoint implements `ApiEndpoint`, which has three methods:
- `String getPath()` — e.g., `/api/login`
- `String getMethod()` — `"GET"`, `"POST"`, `"PUT"`
- `void handle(HttpExchange exchange) throws Exception`

### `ApiRouter` (class)
`ApiRouter` implements `HttpHandler`. It:
1. Sets CORS headers on every request.
2. Handles `OPTIONS` preflight.
3. Looks up the request path in its internal `Map<String, ApiEndpoint>`.
4. Enforces the HTTP method requirement.
5. Dispatches to the handler.
6. Catches `SQLException` → `500 Database error`, other exceptions → `500 Server error`.

**Do not rename `ApiRouter` to `ApiHandler`.** The name "handler" is reserved for the concrete endpoint classes. It was renamed specifically to avoid this confusion.

### Adding a new endpoint checklist

1. Create `MyFeatureHandler.java` in `Handlers/` implementing `ApiEndpoint`.
2. Add `new MyFeatureHandler(...)` to the `handlerList` in `ApiRouter`'s constructor.
3. That's it. Do not edit the switch statement — there is no switch statement anymore.

### Shared helpers on `ApiRouter`

All static, callable from any handler:
- `sendJson(exchange, status, JsonElement)` — writes JSON response
- `success(String message)` / `error(String message)` — response envelope factories
- `readBody(exchange)` — parses request body as `JsonObject`
- `readCookie(exchange, key)` — extracts cookie value
- `optString(JsonObject, key)` — null-safe string extraction
- `getAuthenticatedUserId(exchange, sessions, users)` — returns `Long` or sends 401
- `getAuthenticatedEmail(exchange, sessions)` — returns `String` or sends 401
- `getAuthenticatedAdmin(exchange, sessions, users)` — returns `String` or sends 401/403

**Authentication/authorization must always go through these helpers.** Never parse cookies or query account types manually inside a handler.

---

## 7. Models

| Model | Fields | Purpose |
|---|---|---|
| `User` (abstract) | `id`, `email`, `accountType` | Base class for all users |
| `Student` | `Map<String, String> preferences` | A student; preferences are dynamic |
| `RA` | `assignedDorm` | A resident assistant |
| `Admin` | *(none extra)* | Administrator |
| `Match` | `studentId`, `roommateId`, `roommateEmail`, `score`, `status` | Match result row |
| `Dorm` | `name`, `constraints` | A residence hall |

**`Student.getPreference(key)` never returns `null`** — it returns `""` for missing values. This is intentional; it prevents `NullPointerException` in the matching engine. Do not change this behavior.

---

## 8. Services

| Service | Responsibilities |
|---|---|
| `PasswordService` | Argon2id hashing and verification. Only file that touches raw password material. |
| `UserDao` | All SQL against `logins.db`. Handles users and matches. |
| `PreferencesService` | All SQL against `preferences.db`. Dynamic column handling. |
| `SessionStore` | In-memory `sessionId → email` map. Not persisted. |
| `MatchingService` | The matching algorithm. Reads schema, iterates pairs, returns `List<Match>`. |

### Rules for services

- Services are the **only** place SQL lives. Handlers never open `Connection`.
- Services never call `ApiRouter.sendJson` or `HttpExchange`. They are HTTP-agnostic.
- `SessionStore` does **not** know about `UserDao`. Do not reintroduce that coupling.
- Password hashing happens inside `UserDao.createUser` via `PasswordService`. Handlers pass raw passwords down.

---

## 9. Database Conventions

### Two separate databases

- `logins.db` (owned by `LoginDatabase` / `UserDao`)
  - `users(id, account_type, email, password, created_at)`
  - `matches(student_id, roommate_id, roommate_email, score, status, created_at)`
- `preferences.db` (owned by `PreferencesDatabase` / `PreferencesService`)
  - `student_preferences(user_id, first_name, last_name, ..., updated_at)` — **columns are generated dynamically from `preferences.json`**

**Foreign keys do not work across separate `.db` files in SQLite.** If you delete a user, you must manually delete their preferences and matches in the same operation.

### Booleans

SQLite has no native boolean type. `PreferencesService` stores booleans as `0`/`1` and reads them back as `"true"`/`"false"` strings. **Never** store `"true"` in an INTEGER column — the `CHECK` constraint will fail.

### Null handling

When reading from the database, convert `null` to `""` before putting it into a `Student`'s preferences map. `MatchingService` expects strings, not nulls.

### Upsert

SQLite's syntax for upsert is `INSERT OR REPLACE INTO` — **not** `INSERT OVERWRITE` (which is Hive/Hadoop syntax and will throw a syntax error).

---

## 10. The Matching Algorithm

`MatchingService.matchStudents(List<Student>)` → `List<Match>`

### Algorithm

1. **Pre-process:** Students who chose `room_type == "Single"` are immediately matched with status `SINGLE`.
2. **Pair scoring:** For each remaining pair, run hard constraints. If any fail, skip. Otherwise compute a soft-constraint score.
3. **Sort:** Sort all pairs by score descending.
4. **Greedy match:** Walk the sorted list; skip pairs where either student is already matched.
5. **Leftovers:** Anyone unmatched gets status `WAITLIST`.

### Constraint semantics (read from `preferences.json`)

```json
"matching": { "type": "hard" }              // must be equal, else score 0 / not matched
"matching": { "type": "soft", "weight": N } // equal contributes N points
```

Fields without a `"matching"` block (e.g., `first_name`, `major`) are **ignored** by the matcher. This is how the university can exclude display-only fields from matching.

### Empty-value rule

- **Hard constraints:** If *either* student has an empty value for a hard-constrained field, the pair is rejected. (Student hasn't completed their profile.)
- **Soft constraints:** If *either* student has an empty value, that field contributes 0 points. (They didn't both answer, so there's no "match.")

Do not change this rule without discussing it — it prevents blank answers from artificially inflating scores.

---

## 11. Frontend Conventions

### `API_BASE` pattern

Every JS file that talks to the backend uses this exact block:

```javascript
const isLocal = ["localhost", "127.0.0.1"].includes(window.location.hostname);
const API_BASE = isLocal && window.location.port !== "8080"
    ? `http://${window.location.hostname}:8080` : "";
```

Why: handles both `localhost` and `127.0.0.1` (browser treats these as different origins for cookies), and works transparently when frontend is served from the backend in production.

**Do not hardcode `http://localhost:8080` anywhere.**

### IIFE wrapper

Every standalone JS file must be wrapped in `(() => { ... })();`. This prevents `const API_BASE` from colliding when two scripts load on the same page. This bug has already been hit — do not repeat it.

### `defer` for shared utilities

`preferences_utils.js` must load with `defer` **before** `SavePreferences.js` / `fetchPreferences.js`, and both must have `defer`. `<script>` tags must use `src=` (not `scr=`, a typo that silently fails).

### `credentials: "include"`

Every `fetch` call to the backend must include `credentials: "include"`. Without it, the `sessionId` cookie is not sent and every authenticated endpoint returns 401.

### `loadSession.js`

Include this on **every** authenticated page. It:
1. Fetches `/api/session` → redirects to login on 401.
2. Fetches `/api/getAccountType` → hides restricted buttons for students.

If you add a new restricted page, add a null-safe hide rule to `loadSession.js`.

### The `AbortError` guard

`loadSession.js` catches `AbortError` and returns silently. This is intentional — when a user clicks a link before the session fetch completes, the browser aborts the fetch, and without this guard it would redirect them to login mid-navigation.

---

## 12. Security Rules (Non-Negotiable)

1. **Never** store plaintext passwords. Argon2id only, via `PasswordService`.
2. **Never** hardcode admin credentials. Seed via `ADMIN_EMAIL` / `ADMIN_PASSWORD` env vars.
3. **Never** trust frontend validation. Re-validate required fields in the handler or service.
4. **Always** use `PreparedStatement` with `?` placeholders. The one exception is dynamic column names in `PreferencesService` (columns come from the trusted `preferences.json`, never from request input).
5. **Always** use `ApiRouter.getAuthenticated*` for auth. Do not reimplement cookie parsing.
6. Session cookie attributes: `HttpOnly; SameSite=Lax` (same-site deployments) or `HttpOnly; SameSite=None; Secure` (cross-site deployments on localhost).
7. CORS: echo the request's `Origin` header (not `*`) when `Access-Control-Allow-Credentials: true`. In production, allowlist origins rather than echoing arbitrary ones.

---

## 13. Known Gotchas (All Previously Fixed — Do Not Regress)

| Symptom | Cause | Fix |
|---|---|---|
| `Could not find or load main class com.roommate.Main` | Maven source root was `src/` instead of `src/main/java/` | Use `src/main/java/com/roommate/...` |
| Login fails silently, no cookie stored | Frontend on `127.0.0.1`, backend on `localhost` | Use the `API_BASE` pattern (§11) |
| Login fails only on `127.0.0.1` | `SameSite=None; Secure` rejected for non-localhost loopback | Use `SameSite=Lax` when frontend and backend share a hostname |
| `Uncaught SyntaxError: redeclaration of const API_BASE` | Two scripts both declared `const API_BASE` | Wrap every JS file in an IIFE |
| `TypeError: Cannot read properties of null` in preferences | `getElementById` returned null (bad id or missing element) | Fix the id, or null-check before use |
| `SQLITE_CONSTRAINT_CHECK: alcohol_preference IN (0, 1)` | Boolean sent as string `"true"` to an INTEGER column | Convert to `1`/`0` in `PreferencesService` |
| `table student_preferences has no column named firstName` | Frontend sending camelCase, DB expects snake_case | Frontend must use keys from `preferences.json` verbatim |
| `NullPointerException: valA is null` in matching | DB returned null for a preference the user skipped | `Student.getPreference()` returns `""` for missing values |
| `INSERT OVERWRITE` syntax error | That's Hive syntax, not SQLite | Use `INSERT OR REPLACE INTO` |
| `NoSuchFileException: src/main/java/.../emailList.json` | Hardcoded path broke when running from a JAR | Use `CONF_DIR` env var |
| Admin dashboard button missing for RA | `loadSession.js` didn't unhide it | Add button to `homepage.html` and hide only for students |
| `view_assignment` says "no match found" forever | Frontend calls `/api/assignment`, backend exposes `/api/getMatch` | Keep frontend and backend endpoint names in sync |

---

## 14. Testing

- **`MatchingTest.java`** — runs the algorithm on in-memory data. Runnable via `mvn compile exec:java -Dexec.mainClass="com.roommate.MatchingTest" -Dexec.args="../conf"`. It must remain functional as a smoke test.
- **JUnit 5** — tests live under `src/test/java/` (setup in progress on a teammate's branch).
- **`curl` is the primary integration test tool.** All endpoints should be testable via `curl` with a cookie file:
  ```bash
  curl -i -c cookies.txt -X POST http://localhost:8080/api/login -H "Content-Type: application/json" -d '{"email":"...","password":"..."}'
  curl -i -b cookies.txt -X POST http://localhost:8080/api/runMatching
  ```

---

## 15. Development Workflow

1. **Build:** `mvn clean package` from `code/backend/`. Always `clean` — stale `target/` masks compile errors.
2. **Run backend:** `run-backend.py` sets env vars and starts the JAR.
3. **Run frontend:** `run-frontend.py` serves `code/frontend/` on port 8000.
4. **After any schema change** (in `LoginDatabase` or `PreferencesDatabase`): delete `databases/*.db` and restart. `CREATE TABLE IF NOT EXISTS` will not alter existing tables.
5. **Before committing:** ensure `.db` files and `target/` are gitignored, and that `dependency-reduced-pom.xml` is not accidentally committed.
6. **Hard refresh browser** (`Ctrl + Shift + R`) after JS/CSS changes — stale cache is the #1 cause of "it doesn't work but the code is right."

---

## 16. When in Doubt

- **Ask before adding a dependency.** Plain Java + Gson + sqlite-jdbc + argon2-jvm is the entire backend.
- **Ask before renaming anything.** `ApiRouter`, `ApiEndpoint`, `Handler` — these names carry meaning.
- **Prefer JSON config over code.** If you're about to hardcode something that a university administrator might want to change, put it in `conf/`.
- **Prefer IIFE-wrapped JS with an `API_BASE` block.** Do not add a global variable.
- **Prefer `PreparedStatement` and dynamic SQL from schema.** Do not add a hardcoded column.
- **Log the traceback with `e.printStackTrace()`** when a `SQLException` is caught. Silent failures are the hardest to debug. No newline at end of file