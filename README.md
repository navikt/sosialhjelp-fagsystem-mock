# sosialhjelp-fagsystem-mock

Mock-fagsystem for manuell testing av kommunal saksbehandling i Digisos. Repoet inneholder Next.js-frontenden (`src/`) og en egen Kotlin/Ktor-backend for Fiks-integrasjon (`backend/`).

## To kjøremoduser: `mock-alt` og `fiks`

Samme frontend deployes i to varianter styrt av `FAGSYSTEM_TARGET`:

| Modus | `FAGSYSTEM_TARGET` | Backend | Auth | Dev-URL |
|---|---|---|---|---|
| Mock | `mock-alt` (standard) | `sosialhjelp-mock-alt-api` | Ingen | `https://digisos.ekstern.dev.nav.no/sosialhjelp/fagsystem-mock` |
| Fiks | `fiks` | `sosialhjelp-fagsystem-backend` (i `backend/`) | Entra ID (OBO via proxy) | `https://digisos.ansatt.dev.nav.no/sosialhjelp/fagsystem-fiks` |

For oppsett og kjøring av Fiks-backenden, se [`backend/README.md`](backend/README.md).

## Kom i gang lokalt

### Alternativ 1: Docker Compose (kun `mock-alt`)

I `digisos-docker-compose` kan du starte ferdigbygd frontend og `mock-alt-api` uten å bygge lokalt:

```shell
docker-compose up -d sosialhjelp-fagsystem-mock
```

Åpne `http://localhost:3003/sosialhjelp/fagsystem-mock/`.

### Alternativ 2: Kjøre frontend lokalt med `pnpm`

Forutsetninger: Node 24 (se `mise.toml`) og `pnpm`.

```shell
pnpm install
pnpm dev
```

Opprett `.env.local` på rot før oppstart.

#### Eksempel på `.env.local` mot lokal `mock-alt-api`

```dotenv
NEXT_PUBLIC_RUNTIME_ENVIRONMENT=local
FAGSYSTEM_TARGET=mock-alt
FAGSYSTEM_BACKEND_HOST=localhost
FAGSYSTEM_BACKEND_PORT=8989
FAGSYSTEM_BACKEND_BASE_PATH=/sosialhjelp/mock-alt-api
FAGSYSTEM_BACKEND_HTTPS=false
```
Åpne `http://localhost:3000/sosialhjelp/fagsystem-mock/`

#### Om lokal kjøring mot `fiks`

Når `FAGSYSTEM_TARGET=fiks`, krever Next.js-proxyen (`src/app/api/proxy/[...path]/route.ts`) et gyldig Entra ID-token og OBO-veksling via Oasis/Texas (`FAGSYSTEM_BACKEND_SCOPE`). Lokal frontend i `fiks`-modus fungerer derfor ikke uten lokal tokenveksling. For å teste Fiks-integrasjonen lokalt, kjør backenden direkte (se [`backend/README.md`](backend/README.md)) eller bruk dev-miljøet (`fagsystem-fiks`).

## Testing mot `sosialhjelp-mock-alt-api`

Start `sosialhjelp-mock-alt-api` på port `8989` (lokalt eller via `digisos-docker-compose`) og kjør frontenden med `FAGSYSTEM_TARGET=mock-alt` i `.env.local`.

### Enhetstester og sjekker (frontend)

```shell
pnpm test       # Vitest
pnpm typeCheck  # TypeScript
pnpm lint       # ESLint (0 warnings)
```

## Miljøvariabler (frontend)

| Variabel | Standard | Beskrivelse |
|---|---|---|
| `FAGSYSTEM_TARGET` | `mock-alt` | Velger backendmål: `mock-alt` eller `fiks`. |
| `FAGSYSTEM_BACKEND_HOST` | *(påkrevd)* | Hostnavn for backend som proxyen videresender til. |
| `FAGSYSTEM_BACKEND_PORT` | *(valgfri)* | Port for backend. |
| `FAGSYSTEM_BACKEND_BASE_PATH` | `""` | Base path hos backend (f.eks. `/sosialhjelp/mock-alt-api` for `mock-alt`). |
| `FAGSYSTEM_BACKEND_HTTPS` | `false` | Sett til `true` hvis backend bruker HTTPS. |
| `FAGSYSTEM_BACKEND_SCOPE` | *(påkrevd for `fiks`)* | Azure-scope for OBO-token mot `sosialhjelp-fagsystem-backend`. |
| `NEXT_PUBLIC_BASE_PATH` | `/sosialhjelp/fagsystem-mock` | Base path for Next.js-appen (`/sosialhjelp/fagsystem-fiks` i `fiks`-deploy). |
| `NEXT_PUBLIC_RUNTIME_ENVIRONMENT` | - | Brukes ved lokal kjøring (`local`). |

## Deploy

Manuell deploy til dev gjøres via GitHub Actions: [deploy_dev.yml](https://github.com/navikt/sosialhjelp-fagsystem-mock/actions/workflows/deploy_dev.yml).
Nais-konfigurasjon ligger i `nais.yaml`, `nais/dev/mock.json` og `nais/dev/fiks.json`.
