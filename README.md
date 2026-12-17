# Client adquisition chatbot for advisory firm

Lead-capture and screening chatbot for an online accounting & tax agency (*gestoría*).
The client chats, sees a fixed price for their case, and books a video call in the chat's own calendar.
The agency receives an **email** with the appointment. No Google Calendar or paid APIs: just Spring Boot, a database and an SMTP server.

> The chat itself is in Spanish because the agency's clients are in Spain. Code identifiers and config keys are also in Spanish.

## Features

- **Never gives free advice**: questions typed in the chat are redirected to the appointment and passed on to the advisor.
- **Screening**: a few button questions per service; clients the agency does not work with are politely turned away.
- **Clear prices**: fixed price cards (VAT, what is and is not included). Prices come from config, never from an AI model.
- **Own calendar**: opening hours − public holidays − each advisor's days off − already-booked slots.
- **Assignment by type of service**: each advisor (*gestora*) handles some services (`aut`, `soc`, `renta`, `lab`, `otro`).
- **Urgent cases**: if the client has a deadline within 7 days, an urgency fee is added and only slots up to today + 7 are offered.
- **"Otra cosa" (other)**: the client describes the case in free text and books a free first consultation.
- **On booking**:
  - **Agency** (copy to the advisor): full client summary + `.ics` file to add it to any calendar in one click + cancellation link.
  - **Client**: confirmation with date, advisor, video-call link and `.ics`.
- **Questions after booking** are emailed to the agency.
- **Cancellation** from the link in the agency's email: the slot becomes free again and the client is notified.

```
Chat (src/main/resources/static/index.html)
  GET  /api/huecos?servicio=aut&urgente=false   → free slots
  POST /api/citas                               → book
  POST /api/citas/{id}/dudas                    → question after booking
        │
Spring Boot ──► PostgreSQL (appointments)
        └─────► SMTP: emails to the agency and the client
```

## Run it locally

### Option 1 — `dev` profile (nothing to install)

Only needs Java 17+ and Maven:

```bash
mvn spring-boot:run "-Dspring-boot.run.profiles=dev"
```

(The quotes are needed in Windows PowerShell; they also work in Linux/macOS shells.)

- Open **http://localhost:8080** — the chat, connected to the backend.
- **Emails are not sent**: they are printed in the console, between `===== EMAIL (dev profile, not sent) =====` lines.
- **Database**: H2, stored in the `data/` folder of the project. Delete that folder to start from scratch.
- To see the stored appointments: **http://localhost:8080/h2-console**
  JDBC URL `jdbc:h2:file:./data/gestoria-dev;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE`, user `sa`, empty password.

### Option 2 — with PostgreSQL (same as production)

1. **Start PostgreSQL** and create the user and database:

   ```sql
   CREATE USER gestoria WITH PASSWORD 'gestoria';
   CREATE DATABASE gestoria OWNER gestoria;
   ```

   With Docker:

   ```bash
   docker run -d --name gestoria-db -e POSTGRES_DB=gestoria -e POSTGRES_USER=gestoria \
     -e POSTGRES_PASSWORD=gestoria -p 5432:5432 postgres:16
   ```

   On Windows, without admin rights, using the PostgreSQL binaries (adjust the version folder):

   ```powershell
   $pg="C:\Program Files\PostgreSQL\19\bin"
   & "$pg\initdb.exe" -D "$env:USERPROFILE\pgdata" -U postgres -A trust -E UTF8
   & "$pg\pg_ctl.exe" -D "$env:USERPROFILE\pgdata" -l "$env:USERPROFILE\pgdata\log.txt" start
   & "$pg\psql.exe" -U postgres -c "CREATE USER gestoria WITH PASSWORD 'gestoria';"
   & "$pg\psql.exe" -U postgres -c "CREATE DATABASE gestoria OWNER gestoria;"
   ```

   After a reboot, only the `pg_ctl ... start` line needs repeating.

2. **(Optional) See the emails** with [Mailpit](https://mailpit.axllent.org): run it (Docker `axllent/mailpit`, or the Windows `.exe` from its GitHub releases) and open http://localhost:8025.

3. **Run the app**:

   ```bash
   # Linux / macOS
   MAIL_HOST=localhost MAIL_PORT=1025 mvn spring-boot:run
   ```

   ```powershell
   # Windows PowerShell
   $env:MAIL_HOST="localhost"; $env:MAIL_PORT="1025"
   mvn spring-boot:run
   ```

   Without Mailpit the app still works: appointments are saved and `No se pudo enviar el correo…` appears in the log.

## Configuration

Everything lives in `src/main/resources/application.yml` (and, on the server, in `config/application.yml`, which overrides it):

```yaml
gestoria:
  gestoras:
    - id: ana
      nombre: Ana
      email: ana@tugestoria.es
      servicios: [aut, renta, otro]
      videollamada: https://meet.jit.si/gestoria-ana   # fixed room (Meet, Zoom, Jitsi...)
      descansos: ["2026-12-14/2026-12-18"]
```

| Setting | Meaning |
|---|---|
| `nombre` | Agency name shown in the emails and in the appointment subject ("Cita con <nombre> - …"). The chat has its own copy in `C.nombre` (`static/index.html`) |
| `gestoras[].servicios` | Which types of service each advisor handles |
| `gestoras[].descansos` | Days off: one day `"2027-02-03"` or a range `"2027-02-01/2027-02-05"` |
| `gestoras[].videollamada` | Fixed video-call link. Jitsi (`meet.jit.si/anything`) is free and needs no account. If empty, the client is told the link will be sent later |
| `agenda.horario` | Opening hours per weekday |
| `agenda.duraciones` | Appointment length per service (minutes) |
| `agenda.festivos` | Public holidays |
| `agenda.dias-urgente` | Booking window for urgent cases |

Prices and screening questions live in the chat itself (`C.tarifas` and `F` in `static/index.html`).

### Environment variables

| Variable | Example |
|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | PostgreSQL connection |
| `MAIL_HOST` / `MAIL_PORT` | `smtp.gmail.com` / `587` |
| `MAIL_USER` / `MAIL_PASSWORD` | `citas@tugestoria.es` / app password |
| `MAIL_FROM` | Sender address |
| `EMAIL_GESTORIA` | Inbox that receives new appointments |
| `URL_PUBLICA` | Public URL of the backend, used in the cancellation link |
| `CORS_ORIGINS` | Websites allowed to load the chat |

With Gmail or Google Workspace you need 2-step verification and an **app password**; the normal password does not work over SMTP.

## Deploying

See **[DEPLOY.md](DEPLOY.md)**: Docker Compose with PostgreSQL and automatic HTTPS (Caddy) on a small VPS.

## Things to keep in mind

- **The advisor only has the appointment in her calendar once she opens the `.ics`** attached to the email.
- **The chat does not see the advisor's personal calendar.** If she is unavailable for another reason, she should add a day off or cancel the appointment from the email.
- **If an email fails**, the appointment is still booked and the error is logged. Appointments can always be checked in the `cita` table.
- **Two clients booking the same slot**: the database only accepts one; the other client is shown the updated slots.
