# sosialhjelp-fagsystem-backend

Kotlin/Ktor-backend for `fagsystem-fiks`. Integrerer mot KS Fiks Digisos API, Fiks Dokumentlager og Fiks IO, og lagrer saksmetadata, klager, ettersendelsesmetadata og lokal kopi av innsynsfilen i PostgreSQL.

## Forutsetninger

- Java 21
- Docker (for lokal PostgreSQL og Testcontainers i testene)

## Kom i gang lokalt

Start en lokal PostgreSQL-database som matcher standardoppsettet i `AppConfig.kt`:

```shell
docker run --name fagsystem-pg \
  -e POSTGRES_DB=fagsystem \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=postgres \
  -p 5432:5432 -d postgres:17
```

Bygg, test og start applikasjonen fra `backend/`:

```shell
./gradlew test
./gradlew run
```

Applikasjonen lytter på port `8080` og kjører Flyway-migreringer automatisk ved oppstart.

## Miljøvariabler

| Variabel | Standard | Beskrivelse |
|---|---|---|
| `DB_JDBC_URL` | `jdbc:postgresql://localhost:5432/fagsystem?user=postgres&password=postgres` | JDBC-tilkobling til PostgreSQL. |
| `DB_USERNAME` | *(valgfri)* | Databasebruker (overstyrer bruker i JDBC-URL). |
| `DB_PASSWORD` | *(valgfri)* | Databasepassord. |
| `AZURE_APP_CLIENT_ID` | *(av lokalt)* | Entra ID-klient-ID. Validering på `/api/v1/*` krever også begge `NAIS_TOKEN_*`-endepunktene. |
| `AZURE_APP_PRE_AUTHORIZED_APPS` | `[]` | JSON-liste over tillatte `azp`-klienter. |
| `NAIS_TOKEN_ENDPOINT` | - | Texas token-endepunkt (Maskinporten og Azure-validering). |
| `NAIS_TOKEN_INTROSPECTION_ENDPOINT` | - | Texas introspeksjonsendepunkt (Azure-validering). |
| `FIKS_BASE_URL` | `https://api.fiks.test.ks.no` | Base-URL for Fiks Digisos API. |
| `FIKS_ORG_ID` | - | Fiks organisasjons-ID (UUID). |
| `FIKS_INTEGRASJON_ID` | - | Integrasjons-ID (UUID) fra Nais-secret `fs-fiks-integrasjon-id`. |
| `FIKS_INTEGRASJON_PASSORD` | - | Integrasjonspassord fra Nais-secret `fs-fiks-integrasjon-id`. |
| `FIKS_MASKINPORTEN_SCOPE` | `ks:fiks` | Maskinporten-scope for utgående Fiks-kall. |
| `FIKS_IO_KONTO_ID` | - | Fiks IO konto-ID (UUID) fra Nais-secret `fs-fiks-io`. |
| `FIKS_IO_PRIVATE_KEY` | - | RSA-privatnøkkel (PKCS#8 PEM) fra Nais-secret `fs-fiks-io`. |
| `VIRKSOMHETSSERTIFIKAT_*` | - | GCP Secret Manager-referanser (`PROJECT_ID`, `SECRET_ID`, `VERSION_ID` samt tilsvarende `PASSWORD_*`) for JCEKS-virksomhetssertifikat. |

## Endepunkter

- `GET /internal/isAlive`, `GET /internal/isReady`, `GET /internal/prometheus`
- `GET /api/v1/saker`
- `GET /api/v1/digisosapi/{fiksDigisosId}/innsynsfil`
- `POST /api/v1/digisosapi/oppdaterDigisosSak?fiksDigisosId=...&fnr=...`
- `POST /api/v1/digisosapi/{fiksDigisosId}/filOpplasting`
- `GET /api/v1/digisosapi/{fiksDigisosId}/klager`

## Deploy

Nais-manifest ligger i `backend/nais/dev.yaml`.
