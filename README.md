<img src="docs/assets/banner.svg" width="100%" alt="Brightforth C2B Hakikisha Service">

# <img src="docs/assets/icons/target.svg" width="28" height="28" alt="">&nbsp;Brightforth C2B Hakikisha Service

[![CI](https://github.com/peacemakerbill/brightforth-c2b-hakikisha-service/actions/workflows/ci.yml/badge.svg)](https://github.com/peacemakerbill/brightforth-c2b-hakikisha-service/actions/workflows/ci.yml) ![Java 21](https://img.shields.io/badge/Java-21-FF5A36?labelColor=101014) ![Spring Boot 4.2](https://img.shields.io/badge/Spring%20Boot-4.2-1F7A4D?labelColor=101014) ![MongoDB database](https://img.shields.io/badge/MongoDB-database-1F7A4D?labelColor=101014) ![Port 9110](https://img.shields.io/badge/Port-9110-4B4B57?labelColor=101014)

When a customer pays a paybill by hand, Safaricom can first ask the business whose account the number belongs to, and show that name on the customer's phone before they enter their PIN. This service answers that question for Brightforth. The account number is the owner's phone number, and the answer is the name on their wallet.

Java 21, Spring Boot 4.2, MongoDB. Runs on port `9110`.

This service is the C2B half of Hakikisha: the name shown to a customer before they pay the paybill. The other half, the name check before the wallet pays money out to a phone (B2C Hakikisha), is part of the [wallet service](https://github.com/peacemakerbill/brightforth-wallet-service), because it needs the wallet's ledger and Safaricom credentials. Brightforth makes no business-to-business payments, so there is no B2B Hakikisha.

## <img src="docs/assets/icons/bolt.svg" width="22" height="22" alt="">&nbsp;Contents

- [What it does](#what-it-does)
- [How it works](#how-it-works)
- [Getting started](#getting-started)
- [Configuration](#configuration)
- [API](#api)
- [The console and Postman](#the-console-and-postman)
- [Registering with Safaricom](#registering-with-safaricom)
- [Project layout](#project-layout)
- [Testing](#testing)
- [Deployment](#deployment)
- [Troubleshooting](#troubleshooting)

## <img src="docs/assets/icons/target.svg" width="22" height="22" alt="">&nbsp;What it does

<img src="docs/assets/flow.svg" width="100%" alt="How a paybill name lookup is answered">

- Gives Safaricom a token for the credentials you chose, and checks that token on every lookup
- Answers `name-lookup` from its own copy of the wallet accounts, so Safaricom never waits on another service. The answer must come back in a few seconds
- Refuses a request for any shortcode other than your paybill
- Treats an unknown number, a frozen wallet, a wallet with no name and a number shared by two wallets the same way. All of them get `Invalid account number`, so the lookup never tells a stranger which numbers have wallets
- Keeps its copy fresh by reading the wallet's account list every five minutes, and asks the wallet directly when a number is not found, for a short, bounded wait
- A kill switch for administrators, a log of lookups with the account number masked and no names (kept for 30 days), and a console page to try a lookup

<img src="docs/assets/divider.svg" width="100%" alt="">

## <img src="docs/assets/icons/map.svg" width="22" height="22" alt="">&nbsp;How it works

When a customer pays to a paybill number, Safaricom can ask the owner of the paybill whose account the number is, and show that name to the customer before they pay. This service answers that question.

### Answering a name lookup

<img src="docs/assets/seq-lookup.svg" width="100%" alt="Sequence: Safaricom asks for a name">

Only the shortcode that is configured is answered. A number that is unknown, frozen, has no name, or is shared by more than one account all get the same answer, `Invalid account number`, so the service never reveals why.

### Keeping the copy fresh

<img src="docs/assets/seq-sync.svg" width="100%" alt="Sequence: reading the account list from the wallet every five minutes">

Lookups are answered from a local copy so that they are fast and the wallet is not asked every time. When a number is missing from the copy, one direct lookup is made before the service gives up.

### Privacy and controls

| What | How it works |
|---|---|
| Lookup log | The number is masked and no name is kept. Entries are deleted after 30 days |
| Kill switch | `POST /api/v1/admin/lookup` with `{"enabled": false}` stops answering at once |
| Status | `GET /api/v1/admin/status` shows the shortcode, the size of the copy, the last sync and the outcomes of the last day |
| Data export | `GET /api/v1/privacy/export` with the person's own token returns the copy of their wallet account that this service holds |
| Erased accounts | Every ten minutes the service asks the auth service which accounts were erased and removes their copy. The sync leaves those people out, because the wallet service still lists their account and would bring the name back |

## <img src="docs/assets/icons/rocket.svg" width="22" height="22" alt="">&nbsp;Getting started

To run the whole platform at once, start with the [root repository](https://github.com/peacemakerbill/brightforth). The steps below run this service by itself. The wallet service must be running, because that is where the accounts come from.

### 1. Install the requirements

- JDK 21 (`java -version` should say 21)
- MongoDB 7 or 8. This service needs no transactions, so a single node is enough
- Git

Maven is not needed. The wrapper (`./mvnw`) downloads it.

### 2. Create the settings

```bash
git clone https://github.com/peacemakerbill/brightforth-c2b-hakikisha-service.git
cd brightforth-c2b-hakikisha-service
cp .env.example .env
```

Copy `JWT_PUBLIC_KEY` and `INTERNAL_API_KEY` from the auth service's `.env`. They must be identical. If you have not created them yet, the commands are in the [auth service setup](https://github.com/peacemakerbill/brightforth-auth-service#3-create-the-keys).

Then set the three values that are specific to this service:

```text
HAKIKISHA_SHORTCODE=<the same number as MPESA_PAYBILL in the wallet service>
HAKIKISHA_USERNAME=<a name of your choosing>
HAKIKISHA_PASSWORD=<at least 16 characters, for example the output of: openssl rand -hex 24>
```

There are no defaults for these, on purpose. The service refuses to start without them. Safaricom is given the username and password when you ask for Hakikisha.

### 3. Run it

```bash
./mvnw spring-boot:run
```

On Windows use `mvnw.cmd spring-boot:run`. Check that it is up:

```bash
curl http://localhost:9110/health
```

Then open **http://localhost:9110/console**, sign in with an administrator account, and try a lookup for a phone number that has a wallet. The console asks for a token for you, so you never handle the credentials.

## <img src="docs/assets/icons/sliders.svg" width="22" height="22" alt="">&nbsp;Configuration

Settings are read from environment variables, or from `.env` in the project root. `.env` is git-ignored.

| Variable | Required | Default | Description |
|---|---|---|---|
| `HAKIKISHA_SHORTCODE` | yes |  | Your paybill. A lookup for any other shortcode is refused |
| `HAKIKISHA_USERNAME` | yes |  | The username Safaricom is given |
| `HAKIKISHA_PASSWORD` | yes |  | The password Safaricom is given. At least 16 characters, and not the same as the username |
| `JWT_PUBLIC_KEY` | yes |  | RSA public key that verifies staff tokens. Base64 DER. Same value in all services |
| `INTERNAL_API_KEY` | yes |  | Key for service-to-service calls. At least 32 characters. Same value in all services |
| `MONGODB_URI` | no | `mongodb://localhost:27017/brightforth_hakikisha?replicaSet=rs0&directConnection=true` | MongoDB connection string |
| `WALLET_SERVICE_URL` | production | `http://localhost:9105` | Where the wallet service is |
| `AUTH_SERVICE_URL` | production | `http://localhost:9101` | Where the auth service is, for the list of logged-out sessions |
| `SERVER_PORT` | no | `9110` | HTTP port |
| `ALLOWED_ORIGINS` | production | `http://localhost:*,http://127.0.0.1:*` | Origins allowed by CORS, comma separated |
| `CONSOLE_ENABLED` | no | `true` | Serves the test console at `/console`. **Set to `false` in production** |
| `HAKIKISHA_TOKEN_TTL_SECONDS` | no | `3599` | How long a token given to Safaricom lasts |
| `HAKIKISHA_STAFF_ROLES` | no | `ADMIN,FINANCE` | Roles allowed to use the admin endpoints |
| `HAKIKISHA_SYNC_INTERVAL_SECONDS` | no | `300` | How often the account list is read from the wallet |
| `HAKIKISHA_SYNC_PAGE_SIZE` | no | `200` | Accounts read per request |
| `HAKIKISHA_SYNC_DELETE_STALE` | no | `true` | Drops accounts the wallet no longer lists, after a complete read |
| `HAKIKISHA_SYNC_ENABLED` | no | `true` | Turns the scheduled copy of wallet accounts on or off |
| `HAKIKISHA_SYNC_READ_TIMEOUT_SECONDS` | no | `20` | How long to wait for the wallet service on each read |
| `HAKIKISHA_FALLBACK_ENABLED` | no | `true` | When a name is not found, makes one quick copy of the accounts before the lookup answers |
| `HAKIKISHA_FALLBACK_WAIT_SECONDS` | no | `3` | How long a lookup waits for the wallet when a number is not in the copy |
| `HAKIKISHA_FALLBACK_COOLDOWN_SECONDS` | no | `30` | How long the service stops asking the wallet after it fails to answer |

## <img src="docs/assets/icons/route.svg" width="22" height="22" alt="">&nbsp;API

Safaricom calls two endpoints. Everything under `/api/v1/admin` is for staff and expects `Authorization: Bearer <access token>` from the auth service. `/api/v1/privacy/export` is for the signed-in person, whatever their role. `/health` is open.

| Method | Path | Purpose |
|---|---|---|
| `POST` | `/oauth2/v1/generate?grant_type=client_credentials` | Safaricom exchanges the username and password (Basic auth) for a token |
| `POST` | `/api/v1/c2b/hakikisha/name-lookup` | Safaricom asks whose account a number is. Needs the token as a Bearer header |
| `GET` | `/api/v1/admin/status` | Whether lookups are on, the shortcode, size of the copy, last sync, lookups by outcome in the last day |
| `POST` | `/api/v1/admin/lookup` | Switch lookups on or off, body `{"enabled": false}` (administrators) |
| `POST` | `/api/v1/admin/sync` | Read the wallet's account list now |
| `GET` | `/api/v1/admin/lookups` | Recent lookups, with the account number masked |
| `GET` | `/api/v1/admin/accounts?q=` | Search the copy of the accounts by phone number, name or user id. At least 3 characters |
| `GET` | `/api/v1/privacy/export` | The signed-in person's own data in this service: the copy of their wallet account |

A lookup answers like this:

```json
{
  "requestId": "6f3c1c3a-8f0e-4d0a-b0a2-5f8f3d7c2d11",
  "timestamp": "20261218123045",
  "accountName": "John Mwangi",
  "accountNumber": "254712345678",
  "shortcode": "600992"
}
```

Errors are `422` for missing fields, `400` for an invalid shortcode or account number, and `500` for anything else. All 8 routes are in [docs/api.md](docs/api.md), with who may call each one and the fields of its request body. Each can also be tried from the **All endpoints** tab of the [console](#the-console-and-postman), and a Postman collection with a request for every route is in [`postman/`](postman/).

## <img src="docs/assets/icons/shield.svg" width="22" height="22" alt="">&nbsp;Registering with Safaricom

1. Deploy the service on a public HTTPS address, for example `https://hakikisha.example.com`. The console and `/internal` paths should not be reachable from the internet.
2. Ask Safaricom for the C2B Hakikisha (name lookup) product on your paybill. You will be asked for the token address, `https://hakikisha.example.com/oauth2/v1/generate`, the lookup address, `https://hakikisha.example.com/api/v1/c2b/hakikisha/name-lookup`, and the username and password from your `.env`.
3. Make sure the wallet service has your paybill in `MPESA_PAYBILL` and that this service has the same number in `HAKIKISHA_SHORTCODE`.
4. Open a wallet in the app, so it has a name and a phone number, and try a lookup from the console.

Safaricom controls the sandbox and production details of this product, and they change. Check the Daraja Developer Portal for the current steps.

## <img src="docs/assets/icons/monitor.svg" width="22" height="22" alt="">&nbsp;The console and Postman

There are two ways to try this service without the app.

### The console

The console is a small web page that talks to the service the way the app does. `./dev.sh start` serves it on its own at **http://localhost:9210**, and the service serves the same files at **http://localhost:9110/console** unless `CONSOLE_ENABLED=false`. It is for development only. Do not publish it.

**Signing in and signing up.** Every step is its own page with its own address, the same steps as the app: sign in (`#/signin`), create account in two steps (`#/signup`, then `#/signup/details`), check your email (`#/sent`), forgot password (`#/forgot`), set a new password with the 6 digit code (`#/reset`), resend the activation link (`#/resend`) and the second step for accounts that use an authenticator app, an OTP or a prompt (`#/verify`). The sign in page also offers a passkey. Google, GitHub and Facebook appear under sign in and under create account with their own logos, which follow the light or dark look. A provider works when its client ID and secret are in the auth service `.env` and the administrator has switched it on. Until then pressing it explains what is missing. Signing in with a provider for the first time creates the account, so it is also the way to sign up. If the auth service on port 9101 is not running, the page says so.

**Appearance.** The palette button in the top bar opens the same choices as the app: light, dark or the device setting, four styles (Gallery, Ledger, Stream and Network, each with a light and a dark version), eight fonts and four text sizes. The change applies at once and is remembered by the browser for that console's address, so each console on its own port keeps its own choice. Fonts are loaded from Google Fonts when chosen; without a connection a system font is used.

**Tabs.** Status, Try a lookup, Accounts and Recent lookups.

**All endpoints.** The last tab, under the Developer heading, lists every route of this service (8 in all), grouped by area and searchable. Each route shows who may call it, then a form with its path values, query parameters, a sample JSON body or a file picker, and a Send button. The answer appears under the form and in the traffic panel on the right. Deleting and money-moving routes ask first. Routes that need the internal API key have a field for it. Nothing is saved in the page; the list is generated from the controllers when the console is built.

### Postman

[`postman/Brightforth-Hakikisha.postman_collection.json`](postman/Brightforth-Hakikisha.postman_collection.json) holds a request for every route of the service, in folders that follow the paths. Import it, then:

1. Open the collection variables. Set `email` and `password` to an account that exists. `baseUrl` is `http://localhost:9110` and `authUrl` is `http://localhost:9101`.
2. Run **Login (run this first)**. Its test script stores `token` and `userId` for the other requests.
3. Call anything. A request's description says who may call it. Admin requests need an account with that role.

Path values such as `{{postId}}` are collection variables too: fill them in from earlier answers. Keep `internalApiKey` in your own copy of the collection and never commit it.

## <img src="docs/assets/icons/folder.svg" width="22" height="22" alt="">&nbsp;Project layout

```text
src/main/java/com/brightforth/hakikisha/
├── controllers/     HTTP endpoints
├── services/        lookup, the copy of the accounts, the sync, the kill switch, the audit log
├── models/          MongoDB documents, with enums in models/enums/
├── dto/             request and response types
├── clients/         calls to other services
├── config/          Spring configuration and settings
├── security/        tokens given to Safaricom, staff tokens, access rules
├── exceptions/      error types and handlers
└── utils/           stateless helpers
```

## <img src="docs/assets/icons/flask.svg" width="22" height="22" alt="">&nbsp;Testing

```bash
./mvnw verify
```

This is the same command CI runs on every push and pull request. It runs the unit tests for phone numbers and token handling, and checks that the service compiles and packages.

## <img src="docs/assets/icons/cloud.svg" width="22" height="22" alt="">&nbsp;Deployment

### Docker

```bash
docker build -t brightforth-c2b-hakikisha-service .
cp deploy/env/production.env.example production.env   # fill this in, do not commit it
docker run -d --name brightforth-c2b-hakikisha-service --restart unless-stopped \
  --env-file production.env -p 127.0.0.1:9110:9110 brightforth-c2b-hakikisha-service
```

### Hosting platforms

Ready-made files for Render, Fly.io, Railway and Coolify are in [`deploy/`](deploy/), with a short guide.

### Before going live

- [ ] New secrets, not the ones from your laptop
- [ ] `ALLOWED_ORIGINS` is your real frontend address
- [ ] `CONSOLE_ENABLED=false`
- [ ] `/internal/**` blocked at the proxy
- [ ] `HAKIKISHA_PASSWORD` is long and random, and only Safaricom and this service have it
- [ ] The wallet service is reachable from this one, and the copy of the accounts is not empty (`GET /api/v1/admin/status`)

## <img src="docs/assets/icons/bug.svg" width="22" height="22" alt="">&nbsp;Troubleshooting

| Problem | What to check |
|---|---|
| The service stops at start with a message about `HAKIKISHA_` | A required value is missing or too short. The message names it |
| Every lookup says `Invalid shortcode` | `HAKIKISHA_SHORTCODE` does not match the paybill Safaricom sends |
| A real customer gets `Invalid account number` | `GET /api/v1/admin/accounts?q=` for the number. If it is missing, the owner has not opened their wallet yet. If it is there, check that it is not frozen and that no other wallet has the same number |
| The copy of the accounts is empty | The wallet service is down, or `WALLET_SERVICE_URL` or `INTERNAL_API_KEY` is wrong. `POST /api/v1/admin/sync` shows the error |
| Lookups stopped working for everyone | The switch may be off. `GET /api/v1/admin/status` shows `enabled`, and an administrator can switch it on again |
| `401` on the token endpoint | The username or password sent by Safaricom does not match `.env` |
| `401` on every staff request | The token has expired, or `JWT_PUBLIC_KEY` does not match the key pair the auth service signs with |
| CORS error in the browser | Add the frontend origin to `ALLOWED_ORIGINS` and restart |
| Port 9110 already in use | Find the process with `lsof -i :9110`, or set `SERVER_PORT` |

## <img src="docs/assets/icons/link.svg" width="22" height="22" alt="">&nbsp;Other repositories

| Repository | Contents |
|---|---|
| [brightforth](https://github.com/peacemakerbill/brightforth) | Start here: architecture, local setup, production deployment |
| [brightforth-auth-service](https://github.com/peacemakerbill/brightforth-auth-service) | Accounts, sign-in, 2FA, passkeys, KYC, roles |
| [brightforth-wallet-service](https://github.com/peacemakerbill/brightforth-wallet-service) | Double-entry ledger, M-Pesa deposits and payouts, paybill, withdrawals |
| **brightforth-c2b-hakikisha-service** (this repository) | Name lookup that Safaricom calls before a paybill payment |
| [brightforth-funding-service](https://github.com/peacemakerbill/brightforth-funding-service) | Campaigns, contributions, milestone releases, refunds |
| [brightforth-flutter-frontend](https://github.com/peacemakerbill/brightforth-flutter-frontend) | The app, for web, Android, iOS and desktop |

---

Built in Nairobi by [Bill Graham Peacemaker](https://github.com/peacemakerbill).
