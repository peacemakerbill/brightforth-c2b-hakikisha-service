# C2B Hakikisha Service: all routes

9 routes, read from the controllers of this service. The same list is in the Postman collection in [`postman/`](../postman/) and, with a request form for each route, in the **All endpoints** tab of the console at `http://localhost:9110/console`.

How to read the tables:

- **Access** says who may call the route. *Public* needs no sign-in. *Signed in* needs a bearer token from the auth service. A role name (for example `ADMIN` or `MODERATOR`) needs a token that carries it. *Internal* is for other Brightforth services and needs the `X-Internal-Api-Key` header.
- **Body** lists the top-level fields of a JSON request. Routes that take a file use `multipart/form-data` and say so.
- A path part in braces, such as `{userId}`, is replaced by an id. A query parameter shows its default in brackets, and optional ones say so.

## Contents

- [Admin accounts](#admin-accounts) (1)
- [Admin lookup](#admin-lookup) (1)
- [Admin lookups](#admin-lookups) (1)
- [Admin status](#admin-status) (1)
- [Admin sync](#admin-sync) (1)
- [Hakikisha](#hakikisha) (1)
- [Health](#health) (1)
- [Oauth2](#oauth2) (1)
- [Privacy](#privacy) (1)

## Admin accounts

| Method | Path | Access | What it does | Body |
|---|---|---|---|---|
| `GET` | `/api/v1/admin/accounts` | ADMIN | Accounts. Query `q`. |  |

## Admin lookup

| Method | Path | Access | What it does | Body |
|---|---|---|---|---|
| `POST` | `/api/v1/admin/lookup` | ADMIN | Toggle. | `enabled` |

## Admin lookups

| Method | Path | Access | What it does | Body |
|---|---|---|---|---|
| `GET` | `/api/v1/admin/lookups` | ADMIN | Lookups. Query `limit` [50] (optional). |  |

## Admin status

| Method | Path | Access | What it does | Body |
|---|---|---|---|---|
| `GET` | `/api/v1/admin/status` | ADMIN | Status. |  |

## Admin sync

| Method | Path | Access | What it does | Body |
|---|---|---|---|---|
| `POST` | `/api/v1/admin/sync` | ADMIN | Sync now. |  |

## Hakikisha

| Method | Path | Access | What it does | Body |
|---|---|---|---|---|
| `POST` | `/api/v1/c2b/hakikisha/name-lookup` | Safaricom (Basic or bearer token) | Lookup. |  |

## Health

| Method | Path | Access | What it does | Body |
|---|---|---|---|---|
| `GET` | `/health` | public | Health. |  |

## Oauth2

| Method | Path | Access | What it does | Body |
|---|---|---|---|---|
| `POST` | `/oauth2/v1/generate` | Safaricom (Basic or bearer token) | Generate. Query `grant_type` (optional). |  |

## Privacy

| Method | Path | Access | What it does | Body |
|---|---|---|---|---|
| `GET` | `/api/v1/privacy/export` | signed in | Export. |  |
