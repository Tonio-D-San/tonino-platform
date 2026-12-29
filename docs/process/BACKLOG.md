# Backlog iniziale

Da inserire a mano su GitHub, in quest'ordine: label, milestone, Project, issue. Le epiche vanno create prima dei loro task, poi i task si collegano come **sub-issue** dell'epica.

I riferimenti `E1`, `E1.1`… servono solo qui: su GitHub ogni issue avrà il suo numero, da usare nel nome del branch.

## 1. Label

| Nome | Colore | Descrizione |
| --- | --- | --- |
| `type:epic` | `#5319e7` | Epica con sub-issue |
| `type:task` | `#0e8a16` | Task di sviluppo |
| `type:bug` | `#d73a4a` | Difetto |
| `blocker` | `#b60205` | Blocca gli sviluppi |
| `hotfix` | `#e99695` | Difetto in una versione pubblicata |
| `area:common-core` | `#c5def5` | |
| `area:common-rest` | `#c5def5` | |
| `area:common-graphql` | `#c5def5` | |
| `area:common-jpa` | `#c5def5` | |
| `area:common-keycloak` | `#c5def5` | |
| `area:common-identity` | `#c5def5` | Moduli `common-identity-*` |
| `area:identity-service` | `#bfdadc` | |
| `area:console` | `#bfdadc` | `apps/identity-console` |
| `area:infra` | `#fef2c0` | CI, Docker, deploy sul NAS |
| `area:process` | `#fef2c0` | Processo e documentazione |

## 2. Milestone

| Titolo | Descrizione |
| --- | --- |
| `1.3.0 – Identity libs complete` | Vedi ROADMAP.md |
| `1.4.0 – Qualità e CI` | Vedi ROADMAP.md |
| `1.5.0 – Identity deployabile` | Vedi ROADMAP.md |
| `1.6.0 – Deploy sul NAS` | Vedi ROADMAP.md |

## 3. Project

Project "tonino-platform", vista Board, campo Status con: `Backlog`, `Ready`, `In progress`, `Blocked`, `In review`, `Done`. Aggiungi le issue di tutti i repository (platform, identity-service, nas-control).

## 4. Issue

### E0 – Avvio del processo
Label: `type:epic`, `area:process` · Milestone: 1.3.0

Mettere ordine nel repository prima di applicare il flusso.

- **E0.1 – Chiudere le modifiche aperte su develop** (`type:task`)
  Le modifiche non committate (GroupComponentImpl, GroupMapper, test nuovi, `pom.xml`, `.gitignore`, `README.md`, `graphify.ps1`) vanno in micro-commit coerenti o su un branch di task.
  Accettazione: `git status` pulito su `develop`, `mvn clean verify` verde.
- **E0.2 – Triage dei branch esistenti** (`type:task`)
  `feature/create-user`, `feature/create/group`, `feature/add-dev-proxy`, `origin/feature/add-traefik`: per ognuno, merge, chiusura o conversione in issue.
  Accettazione: restano solo `main`, `develop` e i branch legati a issue aperte.
- **E0.3 – Documenti di processo e template** (`type:task`)
  `docs/process/*` e `.github/` (template di issue e PR).
  Accettazione: documenti su `develop`, template visibili alla creazione di una issue.
- **E0.4 – Rinominare `infr/` in `infra/`** (`type:task`, `area:infra`)
  `infr/proxy/compose.yml` oggi è vuoto. Aggiornare anche i riferimenti in `.claude/CLAUDE.md`, `README.md` e `docs/process/INFRASTRUCTURE.md`.
  Accettazione: nessun riferimento a `infr/` nel repository.
- **E0.5 – Eliminare i branch del proxy non integrati** (`type:task`)
  Dopo aver aperto E10.4, che recupera Mailpit (il resto non serve più: si usa Caddy), cancellare i branch remoti `feature/add-dev-proxy` e `feature/add-traefik` nella platform e in identity-service, e il branch locale `feature/add-dev-proxy`.
  Accettazione: in entrambi i repository restano solo `main`, `develop` e branch legati a issue aperte.

### E1 – CRUD gruppi nelle librerie identity
Label: `type:epic`, `area:common-identity` · Milestone: 1.3.0

- **E1.1 – Test e completamento GroupComponent/GroupService in common-identity-rest-jpa** (`type:task`)
  Accettazione: create, read, update, delete e ricerca con `Specification` testati; sincronizzazione con Keycloak verificata con mock di `KcService`.
- **E1.2 – Test e completamento GroupComponent/GroupService in common-identity-graphql-jpa** (`type:task`)
  Accettazione: come E1.1. Le query e mutation GraphQL sono in E1.5.
- **E1.3 – Test dei GroupMapper** (`type:task`)
  Accettazione: mapping request → model → response coperto in entrambe le librerie. In graphql-jpa `GroupMapper.toModel(CreateGroup)` non è più usato dalla create (path vuoto, TODO): decidere se toglierlo.
- **E1.4 – updateKcGroup e cancellazione idempotente in common-keycloak** (`type:task`)
  Accettazione: `KcService`/`KcComponent` espongono `updateKcGroup` (con `UpdateKcGroup`); `deleteKcGroup` tratta il 404 come successo; l'update del gruppo nelle librerie identity aggiorna anche la descrizione su Keycloak.
- **E1.5 – Query e mutation GraphQL dei gruppi in common-identity-graphql-jpa** (`type:task`)
  Accettazione: lo schema espone le query (per uuid, per role, paginata con `FilterGroup`, per stato attivo) e le mutation (create, update, delete) dei gruppi; i resolver chiamano solo `GroupComponent`; test dei resolver con `@GraphQlTest`.

### E2 – CRUD utenti nelle librerie identity
Label: `type:epic`, `area:common-identity` · Milestone: 1.3.0

- **E2.1 – Test e completamento UserComponent/UserService in common-identity-rest-jpa** (`type:task`)
  Nota (da E2.2): `updateByUuid` ignora l'uuid (`mapper.updateToModel` crea un model nuovo, che `saveAndFlush` inserisce come utente nuovo); la delete va prima su Keycloak e poi nel DB; la create compensa solo gli errori di integrità. Allineare a graphql-jpa: update dell'utente esistente con email su Keycloak, delete DB poi Keycloak in transazione, compensazione su ogni errore.
- **E2.2 – Test e completamento UserComponent/UserService in common-identity-graphql-jpa** (`type:task`)
  Nota: `UserSpecifications` non è un bean Spring (classe `final`, costruttore privato, niente `@Component`), quindi `UserServiceImpl` non si avvia; va corretto come `GroupSpecifications` in E1.2. Anche delete, findByUuid e le ricerche di `UserComponentImpl` sono vuoti (restituiscono `false`/`null`).
- **E2.3 – Test di UserMapper e UserSpecificationUtils** (`type:task`)
  Accettazione per tutti: operazioni e filtri di `FilterUser` testati, errori di Keycloak gestiti (`KeycloakCallException`).
- **E2.4 – Query e mutation GraphQL degli utenti in common-identity-graphql-jpa** (`type:task`)
  Accettazione: come E1.5 per i gruppi: `UserGraphQlController` che delega a `UserComponent`, query e mutation nello schema, test con `@GraphQlTest`. Dipende da E2.2.
- **E2.5 – Richieste GraphQL non autenticate come UNAUTHORIZED** (`type:task`)
  Accettazione: una richiesta senza utente autenticato risponde con `ErrorType.UNAUTHORIZED` invece di un errore interno ("No Authentication"); test con `@GraphQlTest`.

### E3 – Allineamento delle librerie identity
Label: `type:epic`, `area:common-identity` · Milestone: 1.3.0

- **E3.1 – Autoconfigurazione per common-identity-graphql-jpa** (`type:task`)
  `common-identity-rest-jpa` ha `CommonIdentityRestJpaAutoConfiguration`, la variante GraphQL no.
  Accettazione: la libreria si attiva con la sola dipendenza, test con `ApplicationContextRunner`.
- **E3.2 – Valutare l'estrazione del codice JPA comune** (`type:task`)
  Repository, specification, model e servizi sono duplicati tra le varianti REST e GraphQL. Valutare un modulo comune (es. `common-identity-jpa`).
  Accettazione: decisione documentata; se positiva, nuova epica.
- **E3.3 – ForbiddenException come FORBIDDEN negli errori GraphQL** (`type:task`)
  Oggi `GraphQlExceptionResolver` la traduce in `BAD_REQUEST`. Accettazione: `FORBIDDEN` in GraphQL e `403` in REST, con test.
- **E3.4 – Errore GraphQL di fallback senza dettagli interni** (`type:task`)
  Oggi il fallback risponde con `Uncaught exception: <messaggio>` e la classe. Accettazione: codice generico senza dettagli, GraphQL e REST; il dettaglio resta nel log.
- **E3.5 – Errori Keycloak in GraphQL senza URL e risposta interni** (`type:task`)
  Le `extensions` degli errori riportano gli argomenti di `KeycloakCallException`: URL di amministrazione e corpo della risposta di Keycloak. Accettazione: nessun dettaglio interno nella risposta, con test.

### E4 – Test delle librerie di base (#19)
Label: `type:epic` · Milestone: 1.3.0

- **E4.1 – Test di common-keycloak** (#20, `type:task`, `area:common-keycloak`): `KcServiceImpl`, `KcComponentImpl`, `KeycloakRestErrorHandler`, `RestCall`.
- **E4.2 – Test di common-rest e common-graphql** (#21, `type:task`): controller generici ed exception handler, compreso `ForbiddenException` → 403.
- **E4.3 – Test di common-core e common-jpa** (#22, `type:task`).
- **E4.4 – Test dell'autoconfigurazione di common-identity-rest-jpa** (#102, `type:task`, `area:common-identity`).

### E5 – Release 1.3.0
Label: `type:epic`, `area:process` · Milestone: 1.3.0

- **E5.1 – Release PR develop → main e SNAPSHOT** (`type:task`)
- **E5.2 – Release 1.3.0, tag e GitHub Release** (`type:task`)

### E6 – Pipeline CI (#26)
Label: `type:epic`, `area:infra` · Milestone: 1.4.0

- **E6.1 – Workflow build e test su PR** (#27, `type:task`): `mvn clean verify` con JDK 25 su ogni PR verso `epic/*`, `develop`, `main`.
- **E6.2 – Pubblicazione SNAPSHOT su merge in main** (#28, `type:task`): deploy su GitHub Packages con `GITHUB_TOKEN`.
- **E6.3 – Release da tag** (#29, `type:task`): un tag `vX.Y.Z` pubblica la release e crea la GitHub Release.
- **E6.4 – Branch protection su main e develop** (#30, `type:task`): check obbligatori, niente push diretti.
- **E6.5 – Controllo del collegamento PR → issue** (#31, `type:task`)
  Un workflow su `pull_request` (eventi `opened`, `edited`, `synchronize`) fallisce se il testo della PR non contiene `Closes #<numero>`. Nato dalla PR #7, rimasta con `Closes #` senza numero e quindi non collegata alla #5.
  Accettazione: una PR senza `Closes #<numero>` ha il check rosso; con il numero è verde. Il check è tra quelli obbligatori di E6.4.
- **E6.6 – Chiudere in automatico le issue dei task al merge sull'epica** (#78, `type:task`, milestone 1.3.0)
  Workflow su `pull_request` `closed` (merged) verso `epic/**` e `main`: chiude le issue citate con `Closes|Fixes|Resolves #n`. Solo `GITHUB_TOKEN` con `issues: write`, nessun checkout.
  Accettazione: al merge di una PR task → `epic/*` la issue citata si chiude da sola; le PR verso `develop` restano alla chiusura nativa di GitHub.

### E7 – Test di integrazione (#32)
Label: `type:epic`, `area:infra` · Milestone: 1.4.0

- **E7.1 – Testcontainers PostgreSQL per le librerie identity** (#33, `type:task`)
  Accettazione: su PostgreSQL reale verificati `GroupRepository.existsByUuidAndUsersIsNotEmpty` e il rollback di `GroupManagerImpl.deleteByUuid` quando Keycloak fallisce (oggi coperti solo da mock).
- **E7.2 – Testcontainers Keycloak per common-keycloak** (#34, `type:task`), con il realm di `services/keycloak`.

### E8 – Qualità e sicurezza
Label: `type:epic`, `area:infra` · Milestone: 1.4.0

- **E8.1 – SonarCloud in CI** (`type:task`)
  SonarCloud è un servizio online: niente compose né server locale. Setup su sonarcloud.io (organizzazione `Tonio-D-San`, progetto `tonino-platform`), token nel secret `SONAR_TOKEN`, passo `mvn clean verify sonar:sonar` con `sonar.host.url=https://sonarcloud.io`, `sonar.organization` e `sonar.projectKey`.
  `mvn-sonar.cmd` oggi punta a `http://localhost:9000` e usa `${SONAR_USER_TOKEN}`, sintassi bash non valida in `.cmd`: aggiornarlo per SonarCloud oppure eliminarlo se basta la CI.
  Accettazione: analisi visibile su sonarcloud.io e nelle PR.
- **E8.2 – OWASP dependency-check in CI** (`type:task`): profilo `security-scan`, soglia di fallimento concordata.

### E9 – Automazione del tracking
Label: `type:epic`, `area:process` · Milestone: 1.4.0

- **E9.1 – Script gh per label, milestone e issue** (`type:task`)
  Script idempotente che crea label e milestone da questo file e le issue mancanti.
  Accettazione: due esecuzioni consecutive non creano duplicati.
- **E9.2 – Template di issue e PR in identity-service** (`type:task`)

### E10 – Stack completo in locale
Label: `type:epic`, `area:identity-service` · Milestone: 1.5.0

- **E10.1 – identity-service su platform 1.5.x** (`type:task`)
- **E10.2 – Immagini Docker su GHCR** (`type:task`): identity-service e identity-console.
- **E10.3 – Compose dello stack completo** (`type:task`): PostgreSQL, Keycloak, identity-service, console, proxy, con health check.
- **E10.4 – Caddy e Mailpit per lo sviluppo locale** (`type:task`, `area:infra`)
  Proxy di sviluppo con **Caddy**, lo stesso del NAS: `infra/proxy/compose.yml` e un `Caddyfile` per servizio, come il catalogo di nas-control. Dal branch `feature/add-dev-proxy` si recupera **solo Mailpit** (commit `a5cfc60`, `infra/dev-tools/compose.dev.yml`); Traefik e SonarQube non si riportano (Caddy è la scelta unica, SonarCloud per la qualità).
  Accettazione: `docker compose up` avvia Caddy e Mailpit, il servizio risponde tramite Caddy, le email di Keycloak arrivano su Mailpit; porte di sviluppo solo su `127.0.0.1`.

### E11 – Test di rilascio
Label: `type:epic`, `area:infra` · Milestone: 1.5.0

- **E11.1 – Smoke test** (`type:task`): health check dopo `compose up`.
- **E11.2 – e2e API con Postman e Newman** (`type:task`)
- **E11.3 – e2e console con Playwright** (`type:task`, `area:console`)
- **E11.4 – Test di carico con k6** (`type:task`): soglie su p95 ed error rate.
- **E11.5 – Trivy sulle immagini** (`type:task`)

### E12 – Deploy sul NAS
Label: `type:epic`, `area:infra` · Milestone: 1.6.0

Le app girano sul NAS come app del catalogo di nas-control. Il lavoro sul NAS si fa nel repository nas-control (epiche N4 e N8); qui restano le parti che riguardano questo repository.

- **E12.1 – Immagini pronte per il NAS** (`type:task`)
  Immagini di identity-service e console su GHCR con tag di versione (mai solo `latest`); JVM con `-XX:MaxRAMPercentage`; health check esposto (`/actuator/health`).
  Accettazione: le immagini partono con `mem_limit` di 512m (service) e 256m (console) senza errori di memoria.
- **E12.2 – Realm `tonino` per il Keycloak condiviso** (`type:task`)
  Export del realm da `services/keycloak` pronto per l'import nel Keycloak del NAS (nas-control N4.1); URL e client configurabili per ambiente.
  Accettazione: il realm si importa senza modifiche manuali e il login funziona.
- **E12.3 – App nel catalogo di nas-control** (`type:task`)
  Collegato a nas-control N8.1 e N8.2: compose, `Caddyfile` e `app.yaml` per identity-service e console.
  Accettazione: deploy dal pannello di nas-control riuscito.
- **E12.4 – Flusso di aggiornamento** (`type:task`)
  La release (E6.3) pubblica le immagini su GHCR; Renovate (nas-control N3.5) o una PR manuale aggiorna il tag nel catalogo.
  Accettazione: una nuova versione arriva sul NAS senza accessi manuali al server, salvo il click di deploy.
- **E12.5 – Demo pubblica** (`type:task`)
  Collegato a nas-control N8.3: le app scelte per la demo raggiungibili da internet tramite sidecar Tailscale Funnel; con il dominio proprio, Cloudflare Tunnel.
  Accettazione: demo raggiungibile da internet; pannello, admin Keycloak e servizi di casa non raggiungibili.

### E13 – Modulo `common-identity-jpa` (#88)
Label: `type:epic`, `area:common-identity` · Milestone: 1.3.0

Decisione: [`docs/decisions/0001-common-identity-jpa.md`](../decisions/0001-common-identity-jpa.md). Il dominio comune di utenti e gruppi si sposta in `libs/common-identity-jpa`; `common-identity-rest-jpa` e `common-identity-graphql-jpa` restano adattatori del protocollo. Ogni task lascia la build verde.

- **E13.1 – Persistenza in `common-identity-jpa`** (`type:task`)
  Nuovo modulo con model, repository, specification, `UserSpecificationUtils`, script SQL e autoconfigurazione (`@EntityScan`, `@EnableJpaRepositories`); test di specification e utils spostati; le due librerie dipendono dal modulo e perdono le copie.
  Accettazione: una sola copia della persistenza; `mvn clean verify` verde.
- **E13.2 – Service in `common-identity-jpa`** (`type:task`)
  Interfacce (unione dei metodi di oggi) e implementazioni di `UserService` e `GroupService`, con i loro test.
  Accettazione: una sola copia dei service; le due librerie li usano.
- **E13.3 – Sincronizzazione con Keycloak in `common-identity-jpa`** (`type:task`)
  Create con compensazione, update e delete (DB poi Keycloak in transazione) di utenti e gruppi, su model; i component di protocollo chiamano il dominio e fanno solo il mapping nei DTO e nelle pagine.
  Accettazione: una sola copia della sincronizzazione e dei suoi test; i test dei component di protocollo coprono il mapping.
- **E13.4 – Codici d'errore unici `error.identity.*`** (`type:task`)
  I codici del dominio (not found, integrità, Keycloak) sono già in `common-identity-jpa` con prefisso `error.identity.*`: spostati con i service (E13.2) e con la sincronizzazione (E13.3). Resta da togliere dagli `ErrorMessage` delle librerie i codici non usati (`error.adms.*` di graphql-jpa, `FISCAL_CODE_DUPLICATE` di rest-jpa) e riepilogare il cambio di contratto.
  Accettazione: lo stesso caso ha lo stesso codice in REST e GraphQL; nessun codice inutilizzato nelle librerie; cambio di contratto riepilogato nella PR.
- **E13.5 – Documentazione dei moduli identity** (`type:task`)
  README di `common-identity-jpa` e delle due librerie, tabella del `README.md` di root e di `.claude/CLAUDE.md`.
  Accettazione: chi legge sa quale dipendenza usare e cosa contiene ogni modulo.

### E14 – Correzioni emerse da test e CI (#123)
Label: `type:epic`, `area:process` · Milestone: 1.4.0

Difetti e pulizie trovati con i test di integrazione (E7) e la CI (E6).

- **E14.1 – Password in chiaro dell'utente tonino nel template del realm** (#124, `type:bug`, `area:infra`)
  Tolto l'utente demo dal template; `services/keycloak/README.md` spiega come creare un utente di sviluppo.
- **E14.2 – UpdateKcUser: name, surname e role non arrivano a Keycloak** (#125, `type:bug`, `area:common-keycloak`)
  `name` e `surname` inviati come `firstName` e `lastName`; `role` deprecato (forRemoval), i ruoli passano a E15.
- **E14.3 – Rimuovere @EnableScheduling da CommonIdentityRestJpaAutoConfiguration** (#126, `type:task`, `area:common-identity`)
- **E14.4 – Formato del campo status in ExceptionMessage** (#127, `type:task`, `area:common-core`)
  In JSON `status` è il codice HTTP numerico (`403`), come in RFC 9457.
- **E14.5 – Numeri delle issue di E6, E7 ed E14 in BACKLOG.md** (#128, `type:task`, `area:process`)
- **Rimuovere JacksonConfig (ObjectMapper Jackson 2) da common-core** (#106, `type:task`, `area:common-core`)

### E15 – Ruoli degli utenti e autorizzazioni (#130)
Label: `type:epic`, `area:common-identity` · Milestone: 1.5.0

Ruolo = gruppo Keycloak dell'utente; i ruoli client di `identity-api` legati ai gruppi diventano le authority `ROLE_*`.

- **E15.1 – Cambio del gruppo (ruolo) di un utente** (#131, `type:task`, `area:common-identity`)
- **E15.2 – Ruoli client di identity-api associati ai gruppi del realm** (#132, `type:task`, `area:infra`)
- **E15.3 – Autorizzazione per ruolo in identity-service** (#133, `type:task`, `area:identity-service`)
