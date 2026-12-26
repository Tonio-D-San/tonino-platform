# Roadmap

Ogni milestone corrisponde a una versione minor ([SemVer](https://semver.org/lang/it/)). `2.0.0` è riservata a cambi incompatibili. Le patch `X.Y.Z` nascono solo da hotfix.

Su `main` si pubblica `X.Y.0-SNAPSHOT` durante la milestone. La release `X.Y.0` esce quando tutte le issue della milestone sono chiuse e i criteri di uscita sono soddisfatti.

## 1.3.0 – Identity libs complete

Le librerie di identità coprono la gestione di utenti e gruppi e sono testate.

Criteri di uscita:
- CRUD utenti e gruppi completo in `common-identity-rest-jpa` e `common-identity-graphql-jpa`, con sincronizzazione Keycloak.
- `common-identity-graphql-jpa` ha un'autoconfigurazione come `common-identity-rest-jpa`.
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

## 1.6.0 – Kubernetes e hosting

Lo stack gira su Kubernetes e ha un hosting pubblico gratuito.

Criteri di uscita:
- Manifest Kubernetes (Helm o Kustomize) testati in locale con k3d.
- Hosting free scelto e documentato in [INFRASTRUCTURE.md](INFRASTRUCTURE.md).
- Deploy dalla CI verso l'ambiente ospitato.
