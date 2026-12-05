# Browser build host (#454)

`serve.mjs` is the host for the browser build. It uses the Node standard library and has no dependencies.

`release.mjs` publishes and rolls back releases. A release is a copy of `dist/` in `<releases>/<build id>/`. The file `<releases>/current` names the live release. Going live rewrites that file atomically. Rollback rewrites it with the previous build. Every published release stays on disk.

```sh
npm run build                                   # LUNA_BUILD=<id> to choose the build id
LUNA_RELEASES=/srv/luna/releases node deploy/release.mjs publish dist
LUNA_RELEASES=/srv/luna/releases LUNA_API=http://service:8080 PORT=18096 node deploy/serve.mjs
LUNA_RELEASES=/srv/luna/releases node deploy/release.mjs rollback   # previous build, no restart
LUNA_RELEASES=/srv/luna/releases node deploy/release.mjs list
```

| Path                                                                    | Served as                                                                                                                                                                                                                        |
| ----------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `/assets/*-<hash>.*`, `/generated/*.<hash>.*`                           | `public, max-age=31536000, immutable`. When the live release lacks a hashed file, an earlier release's copy is served, so a tab still on the old build can load its own lazy chunks.                                             |
| `/`, any navigation, `version.json`, `sw.js`, `generated/manifest.json` | `no-cache` (revalidated on every load)                                                                                                                                                                                           |
| a missing file with an extension                                        | `404`, never the app page                                                                                                                                                                                                        |
| audio                                                                   | supports range requests (`206`). The service worker never pins it.                                                                                                                                                               |
| `/api/*`                                                                | Proxied to `LUNA_API` on the same origin. Adds `X-Request-Id` and defaults to `Cache-Control: no-store` when Java sets none.                                                                                                     |
| `/healthz`                                                              | `{frontend}`: `200` when a release is live, `503` when it is not.                                                                                                                                                                |
| `/readyz`                                                               | `{frontend, api, chain}`: API `up`/`down`/`unreachable` from Java's `/actuator/health`. Chain is taken from its `chain` component: `up`, `degraded`, `out_of_service`, or `not_configured` on a service without a chain adapter. |
| `POST /client-log`                                                      | The page's error beacon (`src/app/main.ts`): build, kind, route and a message of at most 300 characters.                                                                                                                         |

**Logs.** The host writes one JSON line per request:

- time, live build, method, path without the query, status, ms and the request id;
- for a client report, the client's build, kind, route and message.

Headers, bodies, tokens and account ids are never logged. `tools/e2e-deploy.mjs` asserts this.

**Production front.** Put TLS in front of this host, for example the platform's proxy or Caddy, on one origin. The CSP is in `index.html`; a platform-level header must not loosen it. A static host such as Render Static Site can replace `serve.mjs` if it serves the same headers and the same `/api` rewrite, and keeps earlier releases' hashed files.
