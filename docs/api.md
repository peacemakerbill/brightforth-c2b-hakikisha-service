# C2B Hakikisha Service: all routes

Generated from the controllers. Request and response bodies are in the Postman collection and the source.

## AdminController

Staff only. `POST /api/v1/admin/lookup` switches lookups on or off and is for administrators.

| Method | Path |
|---|---|
| `GET` | `/api/v1/admin/status` |
| `POST` | `/api/v1/admin/lookup` |
| `POST` | `/api/v1/admin/sync` |
| `GET` | `/api/v1/admin/lookups` |
| `GET` | `/api/v1/admin/accounts` |

## ConsoleController

| Method | Path |
|---|---|
| `GET` | `/console` |
| `GET` | `/console/` |
| `GET` | `/console/{name}` |

## ConsoleSessionController

| Method | Path |
|---|---|
| `GET` | `/console/v1/session` |

## NameLookupController

Called by Safaricom with the token from the token endpoint.

| Method | Path |
|---|---|
| `POST` | `/api/v1/c2b/hakikisha/name-lookup` |

## TokenController

Called by Safaricom with Basic authentication.

| Method | Path |
|---|---|
| `POST` | `/oauth2/v1/generate` |

## WebConfig

| Method | Path |
|---|---|
| `GET` | `/health` |
