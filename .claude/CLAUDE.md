# tonino-platform — istruzioni per Claude Code

## 1. Scopo

Platform di **librerie riutilizzabili** (Spring Boot) con interfacce comuni, logiche e tecniche da riusare in più progetti. Le librerie vivono in questo repository. I **servizi sono repository a sé stanti** (microservizi "drag and drop") e non vanno copiati dentro la platform.

## 2. Lingua e stile

- Rispondi, commenta e documenta **in italiano**. I nomi di codice, classi, metodi e termini tecnici restano in inglese.
- Piccole modifiche mirate. Segui le convenzioni del codice esistente prima di introdurre pattern nuovi.
- Non introdurre dipendenze senza spiegarne il motivo.
- Per modifiche significative spiega l'approccio prima di implementare.
- Quando cambi un comportamento, proponi i test da aggiungere o aggiornare.

## 3. Stack

- Java 25, Spring Boot 4.0.7 (parent `spring-boot-starter-parent`), Spring Framework 7.0.9.
- Maven multi-modulo, parent `it.asansonne:platform`, versione `1.3.0-SNAPSHOT`.
- Lombok e MapStruct (annotation processor centralizzati nel parent).
- Springdoc per la documentazione OpenAPI, BouncyCastle per la crittografia.
- Test: JUnit 5, Mockito, AssertJ (da `spring-boot-starter-test`).

## 4. Struttura

| Percorso | Contenuto |
| --- | --- |
| `libs/common-core` | Interfacce e tipi comuni |
| `libs/common-rest` | Interfacce REST e Swagger |
| `libs/common-graphql` | Interfacce GraphQL |
| `libs/common-jpa` | Gestione persistenza |
| `libs/common-keycloak` | Client REST e chiamate a Keycloak |
| `libs/common-identity-core` | Modello e logica comune di identità |
| `libs/common-identity-jpa` | Dominio comune di utenti e gruppi: JPA, service, sincronizzazione Keycloak, codici d'errore |
| `libs/common-identity-graphql-jpa` | Gestione utenti: GraphQL + JPA + Keycloak + PostgreSQL |
| `libs/common-identity-rest-jpa` | Gestione utenti: REST + JPA + Keycloak + PostgreSQL |
| `services/identity-service` | Submodule: servizio Identity, repository separata |
| `services/db`, `services/keycloak` | Script e configurazione di database e Keycloak |
| `apps/identity-console` | Frontend Next.js (pnpm) |
| `infra/proxy` | Configurazione del proxy (compose) |

Le librerie di identità (`common-identity-*`) sono ancora in sviluppo: non tutte sono complete.

## 5. Regole sui servizi

- Un servizio non va mai copiato dentro `libs/` né nel parent. Le modifiche al servizio si fanno nella sua repository.
- Un servizio consuma le librerie come dipendenze Maven pubblicate, non come sorgenti.

## 6. Build e rilascio

- Build locale: `mvn verify` dalla root (oppure `mvnw`).
- Pubblicazione: vedi `RELEASING.md`. Per il rilascio usa la skill `deploy-libs`, che wrappa `mvn-version.ps1` e `mvn-deploy.cmd` con conferme esplicite a ogni passo.
- Non riutilizzare una versione già pubblicata, nemmeno parzialmente. Per sviluppo ripetuto usa `-SNAPSHOT`.
- Non eseguire `deploy`, né modificare versioni, senza una richiesta esplicita.

## 7. Git

- Non fare commit, push, merge o tag senza approvazione esplicita.
- Formato dei commit: `[#<issue>] Short descriptive message` (es. `[#58] Plan deployment on home NAS`), con il numero della issue GitHub del task. Il placeholder `TASK` delle regole globali qui diventa `#<issue>`. Niente `Closes`/`Fixes` nei commit: la issue si chiude con la PR.
- Non fare `git add .` o `git add -A`: aggiungi solo i file del task.
- Non committare `.env`, segreti o credenziali.

## 8. Grafo del codice (Graphify)

- Per generare o aggiornare il grafo di una libreria o di un servizio usa la skill `graphify-aggiorna`.
- Usa sempre `--code-only`. Non usare `extract` senza questo flag, né `label`, né `cluster-only`, senza autorizzazione: possono inviare codice a un LLM esterno.
- Gli output `graphify-out/` non sono versionati.

## 9. Documentazione

- Tutta la documentazione è in Markdown (`.md`).
- Guide per gli strumenti AI: `.claude/docs/tools/`.

## 10. Verifica prima di dichiarare completato

- Build e test passano (`mvn verify` sul modulo toccato).
- Il diff contiene solo i file del task.
- Nessun segreto è stato aggiunto.

## 11. Test-Driven Development (TDD)

Il TDD è obbligatorio per cambi di comportamento, bug fix, logica di business e funzionalità testabili.

- **RED**: scrivi o aggiorna il test prima del codice di produzione ed eseguilo. Deve fallire per il motivo atteso.
- **GREEN**: scrivi il minimo codice che fa passare il test. Niente astrazioni o modifiche non richieste.
- **REFACTOR**: migliora leggibilità e struttura mantenendo il comportamento, poi riesegui i test.
- **Bug fix**: prima un test di regressione che riproduce il difetto, poi la correzione.
- **Non modificare o cancellare un test esistente** solo per farlo passare.
- Test unitari per la logica isolata; test di integrazione quando si verificano interazioni tra componenti o infrastruttura (database, Keycloak, Kafka, HTTP).
- Modifiche solo di documentazione o configurazione non richiedono test artificiali: usa la validazione appropriata (build, lint, avvio).
- Se il TDD non è applicabile, spiegane il motivo e chiedi approvazione esplicita prima di procedere.
- Esegui i test rilevanti prima di proporre un commit. Il comando di riferimento è `mvn clean verify` sul modulo toccato, con `clean` sempre incluso.
