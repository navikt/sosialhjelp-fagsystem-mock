# Sosialhjelp fagsystem-mock
## Supermoney granter
Supereffektivt fagsystem for rask og korrekt behandling av sosialsøknader.

## Lokal kjøring med Docker Compose

I `digisos-docker-compose` kan du starte ferdigbygd fagsystem-mock og mock-alt-api:

```shell
docker compose up -d --pull always sosialhjelp-fagsystem-mock
```

Åpne http://localhost:3003/sosialhjelp/fagsystem-mock/.
Compose bruker imaget `sosialhjelp-fagsystem-mock-mock:latest` og konfigurerer
tilkoblingen til mock-alt-api. Det er ikke nødvendig å bygge applikasjonen lokalt.

#### Manuell deploy:
Gjøres via Github Actions, se: https://github.com/navikt/sosialhjelp-fagsystem-mock/actions/workflows/deploy_dev.yml


#### Miljøvariabler

Lag `.env.local` på rot for miljøvariabler. Eksempel:

```
NEXT_PUBLIC_RUNTIME_ENVIRONMENT=local
```