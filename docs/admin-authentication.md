# Administrative API authentication

This is a single-administrator demonstration design, not a multi-user identity service.
Public GET endpoints remain unchanged. All other `/api/**` requests require a token with
scope `admin`, except login and CORS preflights. No HTTP Basic or cookie authentication.

## Backend-only environment variables

- `APP_ADMIN_USERNAME` (defaults to `admin`)
- `APP_ADMIN_PASSWORD` (unique, 16+ characters and at most 72 UTF-8 bytes)
- `APP_JWT_SECRET` (Base64 encoding of 32 cryptographically random bytes; generate with `openssl rand -base64 32`)
- `APP_CORS_ORIGINS` (existing comma-separated allowlist)

Do not commit secrets or place them in Vite environment variables. If both password and key
are absent, public reads work and admin login is disabled (503). Partial configuration fails startup.

## Contract for the frontend

POST `/api/auth/login` (relative to the server; `/auth/login` relative to the `/api` base URL)
with JSON `{"username":"admin","password":"<entered by administrator>"}`.

200 response: `{"accessToken":"<JWT>","tokenType":"Bearer","expiresIn":900}`.
The server checks signature, issuer, audience, expiry and admin scope. Keep the token in React
memory; clear it on logout, expiration or 401; do not put it in the URL or log it. Reload may
require login again. No refresh token. Send `Authorization: Bearer <accessToken>` on POST, PUT,
DELETE and other protected methods; never send credentials to a different API host.
401 = unauthenticated/invalid credentials or expired token; 403 = insufficient scope; 503 = login disabled.
Use the existing API error handling for business failures. Security filter errors may have no JSON body.
Swagger: execute login, copy accessToken, click Authorize, paste raw JWT.

## Existing scripts and tests

The old Postman collection and seeding scripts need bearer authentication for writes after this change.
For Postman set collection-level Bearer Token in a local variable (do not export the token) and rerun
against a local database. To seed, use the authenticated v3 script. Do not run Maven tests against AWS RDS.

## Before public release

Require HTTPS, login rate limiting at the reverse proxy/gateway, restricted RDS ingress,
external secret management and verified PR checks. Do not expose direct unencrypted backend ports.
This design has no server-side token revocation before expiry; rotate the signing key to invalidate all tokens.
