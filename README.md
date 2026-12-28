# tonino-platform

Platform di **librerie Java riutilizzabili** (Spring Boot) con interfacce comuni, logiche e tecniche da riusare in più progetti. Le librerie sono in questo repository. I **servizi** sono repository separate e si collegano alla platform come dipendenze Maven pubblicate.

## Struttura

| Percorso                           | Contenuto                                                   |
|------------------------------------|-------------------------------------------------------------|
| `libs/common-core`                 | Interfacce e tipi comuni                                    |
| `libs/common-rest`                 | Interfacce REST e documentazione Swagger                    |
| `libs/common-graphql`              | Interfacce GraphQL                                          |
| `libs/common-jpa`                  | Gestione della persistenza                                  |
| `libs/common-keycloak`             | Client REST e chiamate a Keycloak                           |
| `libs/common-identity-core`        | Modello e logica comune per la gestione di utenti e gruppi  |
| `libs/common-identity-jpa`         | Dominio comune di utenti e gruppi: JPA, service, Keycloak   |
| `libs/common-identity-graphql-jpa` | Gestione utenti tramite GraphQL, JPA, Keycloak e PostgreSQL |
| `libs/common-identity-rest-jpa`    | Gestione utenti tramite REST, JPA, Keycloak e PostgreSQL    |
| `services/identity-service`        | Servizio Identity (submodule, repository separata)          |
| `services/db`, `services/keycloak` | Script e configurazione di database e Keycloak              |
| `apps/identity-console`            | Frontend Next.js (pnpm)                                     |
| `infra/proxy`                      | Configurazione del proxy (Docker Compose)                   |

Non tutte le librerie di identità sono complete: lo stato di avanzamento è nei singoli moduli.

## Prerequisiti

- **JDK 25**
- Maven non è richiesto: il progetto include il wrapper `mvnw` (Linux/macOS) e `mvnw.cmd` (Windows).
- Per pubblicare le librerie: credenziali GitHub Packages nel file `settings.xml` di Maven, con `id` **`asansonne`**.
- Per il frontend: Node.js e pnpm (solo `apps/identity-console`).

## Build

Dalla root del repository:

```bash
./mvnw verify          # Windows: mvnw.cmd verify
```

Compila tutti i moduli ed esegue i test, senza pubblicare nulla.

## Pubblicazione

La procedura completa è in [RELEASING.md](RELEASING.md). In breve:

```powershell
./mvn-version.ps1 -Version 1.2.0 -WhatIf   # anteprima del cambio di versione
./mvn-version.ps1 -Version 1.2.0
./mvn-deploy.cmd verify
./mvn-deploy.cmd deploy
```

Ogni release richiede una versione nuova: non si ripubblica una versione già caricata. Per lo sviluppo ripetuto si usano versioni `-SNAPSHOT`.

## Servizi

I servizi non vivono dentro la platform. Ogni servizio è una repository a sé stante, che consuma le librerie pubblicate. Per aggiungere o aggiornare un servizio si lavora nella sua repository.

Per clonare la platform con il servizio Identity:

```bash
git clone --recurse-submodules https://github.com/Tonio-D-San/tonino-platform.git
```

Se il repository è già clonato senza submodule:

```bash
git submodule update --init --recursive
```

## Strumenti per lo sviluppo assistito da AI

- Le istruzioni per Claude Code sono in `.claude/CLAUDE.md`.
- Il grafo delle dipendenze di ogni modulo si genera con Graphify (`--code-only`, senza LLM). Le istruzioni sono in `.claude/docs/tools/GRAPHIFY_GUIDA.md`. Gli output `graphify-out/` non sono versionati.

## Contribuire

- Modifiche piccole e mirate, con i test che coprono il cambiamento.
- Le modifiche ai servizi vanno nella repository del servizio.
- Non committare segreti, file `.env` o credenziali.
