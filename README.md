# DriveTrack Pro — Driving School Attendance Management System

A working MVP implementation of the product spec you provided, covering:

- **Daily OTP-based authentication** for Students, Staff, and Admin
- **GPS-validated geofenced check-in/check-out** for Drivers & Instructors
- **Automated work-points calculation** (on-time / late / early-checkout / missed-checkout / GPS bonus — exact tiers from the spec)
- **Payroll engine** tied to monthly work-point totals, with Draft → Approved → Paid workflow
- **Admin dashboard**: user management, geofence setup, live attendance, work-points report, payroll, OTP delivery logs
- **Role-based access control** (Student / Staff / Admin) via Spring Security + JWT

Built with **Java (Spring Boot 3.3)** on the backend and **React (Vite)** on the frontend, per your stack preference.

---

## ⚠️ What's simulated vs. real (read this first)

This is a **local development build** you can run and click through end-to-end. A few pieces from the spec need real third-party accounts (Twilio, Google Maps, a payment gateway) that only make sense once you're ready to deploy, so they're stubbed out but built to be swapped in easily:

| Feature | In this build | To go to production |
|---|---|---|
| OTP delivery (SMS/WhatsApp/Email) | OTP is generated normally, logged to the **backend console**, and returned in the `POST /api/auth/request-otp` response (`devOtp` field) so you can log in without a paid SMS account | Wire `OtpService.deliver()` to Twilio/MessageBird, set `app.otp.expose-in-response: false` in `application.yml` |
| GPS check-in | Uses the browser's real Geolocation API + Haversine-distance geofence math — this part is fully real, just test it with a phone/laptop that has location enabled (or spoof coordinates in dev tools) | No change needed — already production logic |
| Database | H2 file-based DB (zero setup, data persists in `backend/data/`) | Switch to the included `application-postgres.yml` profile (`docker-compose.yml` provided) |
| Payroll disbursement | Marks payroll as "Paid" as a status flag | Integrate Stripe/bank payout API in `PayrollService` |
| Mobile apps (iOS/Android) | Not built — spec called for React Native apps | The React admin/staff/student web UI here covers the same workflows in-browser; a React Native app would reuse the same REST API |

Everything else (OTP security rules, work-point formula, role permissions, geofencing, payroll calculation) is fully implemented, not mocked.

---

## Project structure

```
drivetrack-pro/
├── backend/            Java Spring Boot REST API (port 8080)
│   └── src/main/java/com/drivetrackpro/
│       ├── entity/       JPA entities (User, Attendance, Geofence, OtpToken, Payroll)
│       ├── repository/   Spring Data repositories
│       ├── service/       Business logic (OTP, GPS/geofence, work-points, payroll)
│       ├── controller/    REST endpoints
│       ├── security/      JWT auth filter, Spring Security config
│       └── bootstrap/     Seeds demo accounts on first run
└── frontend/           React + Vite SPA (port 5173)
    └── src/
        ├── pages/         Login, OTP verify, Student/Staff/Admin dashboards
        ├── context/        Auth state
        └── api/            Axios client
```

---

## Prerequisites

- **Java 17+** (project targets Java 21) and **Maven 3.9+**
- **Node.js 18+** and **npm**
- No database install needed — H2 runs embedded by default.

---

## Running it locally

### 1. Backend (Spring Boot API)

```bash
cd backend
mvn spring-boot:run
```

The API starts on **http://localhost:8080**. On first run it auto-seeds demo accounts (see console output) — no manual DB setup required. An H2 web console is available at `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:file:./data/drivetrackpro`, user `sa`, no password) if you want to inspect the data.

### 2. Frontend (React app)

In a second terminal:

```bash
cd frontend
npm install
npm run dev
```

Open **http://localhost:5173**. The Vite dev server proxies `/api/*` calls to the backend on port 8080, so both must be running.

### 3. Log in with a demo account

On the login screen, enter one of these seeded phone numbers, click "Send OTP", then use the OTP shown on screen (dev mode):

| Phone | Role |
|---|---|
| `9000000001` | Admin |
| `9000000002` | Staff — Driver (GPS check-in required) |
| `9000000003` | Staff — Instructor (GPS check-in required) |
| `9000000004` | Staff — Office (OTP + manual check-in, no GPS) |
| `9000000005` / `9000000006` | Student |

A demo geofence ("Vinayaka Driving School - Main Campus") is seeded at `17.385044, 78.486671` with a 300m radius. If you're testing GPS check-in as a Driver/Instructor from a browser far from that location, either:
- update the geofence's coordinates to your current location from the Admin → Geofences tab, or
- override your browser's geolocation to that lat/lng via Chrome DevTools → Sensors panel.

---

## Trying the core flows

1. **Log in as Admin (9000000001)** → Admin dashboard → Geofences tab → confirm/update the campus location to match where you'll be testing from.
2. **Log in as a Driver (9000000002)** → Staff dashboard → Check In (grants browser location permission when prompted) → you should see a "geofence validated" checkmark. Check Out later to see work points calculated.
3. **Log in as a Student (9000000005)** → verifying the OTP itself marks class attendance automatically (per the spec).
4. **Back as Admin** → Live Attendance tab shows everyone's status for today; Work Points tab shows the monthly point totals; Payroll tab → "Generate Payroll" computes salaries from points × each staff member's point-rate, then Approve → Mark Paid.
5. **OTP Logs tab** shows every OTP that's been generated, its delivery channel/status, and whether it was used — mirroring the spec's "Delivery Analytics" admin feature.

---

## Work points formula (as implemented)

```
On-time check-in & check-out              → 10 points/day
Late check-in (≤15 min)                    → 8 points/day
Late check-in (15–30 min)                  → 5 points/day
Late check-in (30+ min)                    → 2 points/day
Early check-out (≤15 min)                  → 8 points/day
Early check-out (15–30 min)                → 5 points/day
Absent (no OTP entered)                    → 0 points/day
Missed check-out (no GPS/manual entry)     → 5 points/day
Full GPS-tracked driving session           → +2 bonus points/day
```
When both late check-in and early check-out occur the same day, the lower (worse) of the two is used as the base, since the spec lists them as alternative scenarios. See `WorkPointsCalculator.java` for the exact logic and inline comments.

Monthly gross salary = `totalMonthlyPoints × pointRate` (point rate is configurable per staff member in Admin → Users).

---

## Configuration

### Deployed frontend CORS

The backend allows `http://localhost:5173`, `http://localhost:3000`, and
`https://driving-school-mgmtfrontend.vercel.app` by default. To override this list,
set `APP_CORS_ALLOWED_ORIGINS` on the backend (Render) to a comma-separated list
of exact frontend origins, without paths or trailing slashes:

```text
APP_CORS_ALLOWED_ORIGINS=http://localhost:5173,http://localhost:3000,https://driving-school-mgmtfrontend.vercel.app
```

Redeploy the backend after changing its configuration. An existing Render
environment variable overrides the defaults in the repository. Other frontend
domains, including Vercel preview URLs, must be explicitly added if needed;
do not allow every origin. A rejected CORS preflight can return HTTP 403 even
on the public login endpoints.

Key settings live in `backend/src/main/resources/application.yml`:

```yaml
app:
  jwt:
    secret: ...              # change this for any real deployment
    expiration-ms: 43200000  # JWT session length (12h)
  otp:
    length: 6
    expiry-minutes: 10
    max-attempts: 3          # failed attempts before lockout
    lockout-minutes: 60
    expose-in-response: true # DEV ONLY — turn off once a real SMS provider is wired in
```

---

## API overview

| Endpoint | Who | Purpose |
|---|---|---|
| `POST /api/auth/request-otp` | Public | Sends OTP to a registered phone |
| `POST /api/auth/verify-otp` | Public | Verifies OTP, returns JWT |
| `GET /api/me` | Any authenticated user | Current profile |
| `POST /api/attendance/check-in` / `/check-out` | Student/Staff/Admin | Mark attendance (GPS body required for Drivers/Instructors) |
| `GET /api/attendance/me` | Any authenticated user | Own attendance history |
| `GET /api/me/work-points` / `/api/me/payroll` | Staff | Own points/earnings |
| `GET/POST/PUT /api/admin/users` | Admin | User management |
| `GET/POST/PUT/DELETE /api/admin/geofences` | Admin | Geofence management |
| `GET /api/admin/attendance/today` | Admin | Live attendance |
| `GET /api/admin/work-points` | Admin | Monthly work-points report |
| `GET /api/admin/otp-logs` | Admin | OTP delivery logs |
| `POST /api/payroll/generate` | Admin | Generate monthly payroll |
| `PATCH /api/payroll/{id}/approve` / `/mark-paid` | Admin | Payroll workflow |

---

## Notes on the build environment

This project was hand-written in an offline sandbox without internet access, so dependencies could not be downloaded and the build could not be compiled/verified here. The code follows standard, well-tested Spring Boot 3 / React 18 patterns throughout, but **please run `mvn spring-boot:run` and `npm install && npm run dev` on your own machine** (where Maven/npm can fetch packages) as the first thing you do, and report back anything that doesn't compile so it can be fixed quickly.
