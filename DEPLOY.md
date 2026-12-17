# Deploying the chatbot

Result: the chat at `https://citas.tugestoria.es`, with HTTPS, a database and backups, on a small server (VPS).

## 1. Server

Any Linux VPS with **2 GB of RAM or more** (Ubuntu 24.04). Examples: Hetzner (CX23), IONOS, OVH, Contabo.
Add your SSH key when creating it.

## 2. Domain

In the agency's domain panel, create a DNS record:

| Type | Name | Value |
|---|---|---|
| A | `citas` | Server IP |

Wait until it resolves (`ping citas.tugestoria.es` should return the server's IP).

## 3. Prepare the server (once)

```bash
ssh root@SERVER_IP

# Docker
curl -fsSL https://get.docker.com | sh

# Firewall: SSH and web only
ufw allow OpenSSH && ufw allow 80 && ufw allow 443 && ufw --force enable
```

## 4. Get the project onto the server

From the Git repository:

```bash
cd /opt
git clone https://github.com/YOUR_USER/gestoria-chatbot.git
cd gestoria-chatbot
```

(For a private repository, use a GitHub *deploy key* or a personal access token.)

Then:

```bash
cp .env.example .env
nano .env                    # domain, database password and email settings
nano config/application.yml  # advisors, emails, video-call rooms, days off
```

## 5. Start

```bash
docker compose up -d --build
docker compose logs -f app      # wait for "Started GestoriaChatbotApplication"
```

Open `https://citas.tugestoria.es`. The first time, Caddy takes a few seconds to get the HTTPS certificate.

Make a test booking and check that both emails arrive (agency and client).

## 6. Add it to the agency's website

The simplest way is a "Pide tu cita" (book an appointment) button linking to `https://citas.tugestoria.es`.

To show the chat inside a page of the website:

```html
<iframe src="https://citas.tugestoria.es" title="Pide tu cita"
        style="width:100%;max-width:820px;height:760px;border:0"></iframe>
```

## Day to day

| I want to… | Command (in `/opt/gestoria-chatbot`) |
|---|---|
| Change days off, holidays, hours or advisors | `nano config/application.yml` then `docker compose restart app` |
| See errors (e.g. emails not going out) | `docker compose logs --tail=200 app` |
| Update the code | `git pull` then `docker compose up -d --build` |
| List appointments | `docker compose exec db psql -U gestoria -c "select inicio, gestora, nombre, telefono from cita order by inicio;"` |

## Backups (important)

Daily database dump at 3:00, keeping the last 30 days:

```bash
mkdir -p /opt/gestoria-chatbot/backups
crontab -e
```

Add this line:

```
0 3 * * * cd /opt/gestoria-chatbot && docker compose exec -T db pg_dump -U gestoria gestoria | gzip > backups/gestoria-$(date +\%F).sql.gz && find backups -name '*.sql.gz' -mtime +30 -delete
```

It is also a good idea to enable the VPS provider's own backups, or to download the `backups` folder from time to time.

Restore a dump:

```bash
gunzip -c backups/gestoria-2027-01-15.sql.gz | docker compose exec -T db psql -U gestoria gestoria
```

## Sending email from the server

- Use **authenticated SMTP on port 587** (Google Workspace, the agency's hosting provider, Brevo…). Many VPS providers block ports 25 and 465.
- So that emails don't end up in spam, the sender's domain (`tugestoria.es`) must have SPF and DKIM set up for that email provider.
