# Roadmap

Ogni milestone corrisponde a una versione minor ([SemVer](https://semver.org/lang/it/)). `2.0.0` è riservata a cambi incompatibili. Le patch `X.Y.Z` nascono solo da hotfix.

Su `main` si pubblica `X.Y.0-SNAPSHOT` durante la milestone. La release `X.Y.0` esce quando tutte le issue della milestone sono chiuse e i criteri di uscita sono soddisfatti.

## 1.3.0 – Identity libs complete

Le librerie di identità coprono la gestione di utenti e gruppi e sono testate.

Criteri di uscita:
- CRUD utenti e gruppi completo in `common-identity-rest-jpa` e `common-identity-graphql-jpa`, con sincronizzazione Keycloak.
- `common-identity-graphql-jpa` ha un'autoconfigurazione come `common-identity-rest-jpa`.
- Il dominio comune di utenti e gruppi è in `common-identity-jpa`; REST e GraphQL sono adattatori del protocollo (decisione `docs/decisions/0001-common-identity-jpa.md`).
- Test unitari su componenti, servizi e mapper di tutte le `libs/*`.
- `mvn clean verify` verde sull'intero reactor.

## 1.4.0 – Qualità e CI

Ogni modifica passa per controlli automatici.

Criteri di uscita:
- GitHub Actions: build e test su ogni PR, pubblicazione SNAPSHOT su merge in `main`.
- Test di integrazione con Testcontainers (PostgreSQL, Keycloak) per le librerie identity e keycloak.
- SonarCloud e OWASP dependency-check in CI.
- Branch protection su `main` e `develop` con check obbligatori.
- Creazione di issue, label e milestone automatizzata con `gh`.

## 1.5.0 – Identity deployabile

`identity-service` gira in locale con lo stack completo e i test di rilascio sono automatici.

Criteri di uscita:
- `identity-service` su platform `1.5.x`, immagine Docker pubblicata su GHCR.
- Compose dello stack completo: PostgreSQL, Keycloak, identity-service, identity-console, proxy.
- Smoke, e2e (Newman, Playwright) e carico (k6) eseguiti in CI sulla release PR.
- Trivy sulle immagini.

## 1.6.0 – Deploy sul NAS

Lo stack gira sul NAS di casa, gestito da [nas-control](https://github.com/Tonio-D-San/nas-control) (architettura in `docs/home-platform.md` di quel repository).

Criteri di uscita:
- identity-service e identity-console sono app del catalogo di nas-control (`ops/apps/<app>`), con immagini GHCR a tag fisso.
- Login sul realm `tonino` del Keycloak condiviso del NAS.
- Aggiornamenti con il flusso pull: nuova immagine su GHCR, PR del tag in nas-control, deploy dal pannello.
- Demo pubblica raggiungibile tramite Tailscale Funnel; il resto solo in LAN o VPN.
