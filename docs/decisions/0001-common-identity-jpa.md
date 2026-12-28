# 0001 – Estrarre il codice JPA comune in `common-identity-jpa`

- **Stato:** accettata
- **Data:** 2026-12-28
- **Issue:** #18 (E3.2) · Epica di attuazione: #88 (E13), milestone 1.3.0

## Contesto

`common-identity-rest-jpa` e `common-identity-graphql-jpa` gestiscono gli stessi utenti e gruppi, sulle stesse tabelle, con la stessa sincronizzazione su Keycloak. Cambia solo il protocollo esposto (REST o GraphQL).

Confronto dei sorgenti `src/main` (righe non vuote, senza `package` e `import`, misurato su `develop` dopo E1, E2, E3.1, E3.3–E3.5):

| Strato | File | Somiglianza |
| --- | --- | --- |
| Model (`UserModel`, `GroupModel`) | 2 | 100% |
| `UserSpecificationUtils`, `AppConf` | 2 | 100% |
| Specification | 2 | 89–99% |
| `LoggingMdcFilter` | 1 | 91% |
| Mapper | 2 | 68–87% |
| Repository | 2 | 65–74% |
| Service (interfacce e implementazioni) | 4 | 24–69% (le interfacce REST hanno più metodi di ricerca) |
| Component (sincronizzazione con Keycloak) | 4 | 19–77% (le interfacce estendono `CrudComponent` diversi) |
| `ErrorMessage` | 1 | 37% (prefissi `error.identity.*` contro `error.adms.*`) |

In totale le due librerie hanno 22 e 30 file; 20 hanno lo stesso percorso e circa 615 righe coincidono.

Il costo della duplicazione si è già visto:

- in E1 ed E2 ogni correzione (compensazione in create, delete prima sul DB poi su Keycloak, update dell'utente esistente) è stata scritta e testata due volte;
- i difetti non erano gli stessi nelle due copie: `hasRole` era sbagliato solo in graphql-jpa, l'update che inseriva un utente nuovo solo in rest-jpa, `UserSpecifications` non era un bean solo in graphql-jpa;
- i codici d'errore dello stesso caso sono diversi tra le due librerie.

Vincoli:

- `identity-service` usa solo `common-identity-rest-jpa`; `common-identity-graphql-jpa` non ha ancora consumatori;
- non c'è ancora nessun tag di release: la 1.3.0 sarà la prima release delle librerie identity complete.

## Alternative considerate

1. **Lasciare la duplicazione** e allinearla con test uguali nelle due librerie (come fatto in E2.3).
   - Pro: nessun lavoro strutturale.
   - Contro: ogni correzione resta doppia; i test uguali rilevano le differenze solo se qualcuno li scrive in entrambe.
2. **Una sola libreria con REST e GraphQL opzionali** (attivati dal classpath).
   - Pro: un solo modulo.
   - Contro: porta le dipendenze di entrambi gli stack web in ogni servizio, oppure richiede molte dipendenze `optional` e autoconfigurazioni condizionali; più difficile da capire e da testare.
3. **Estrarre un modulo `common-identity-jpa`** con il dominio comune; le due librerie restano adattatori del protocollo. **(Scelta)**
   - Pro: una sola copia di persistenza, regole e sincronizzazione con Keycloak; ogni correzione si fa e si testa una volta; i servizi scelgono ancora il protocollo con una sola dipendenza.
   - Contro: un modulo in più; spostamento di codice e test in più task; cambia il prefisso dei codici d'errore di graphql-jpa.

## Decisione

Estrarre `libs/common-identity-jpa`. Le due librerie dipendono da lui e tengono solo ciò che riguarda il protocollo.

**In `common-identity-jpa`:**

- model, repository, specification, `UserSpecificationUtils`, script SQL;
- service: interfacce (unione dei metodi oggi presenti) e implementazioni;
- sincronizzazione con Keycloak: create con compensazione, update, delete (DB poi Keycloak in transazione), che lavorano sui model e restituiscono model;
- `ErrorMessage` del dominio, con un solo prefisso: `error.identity.*`;
- autoconfigurazione con `@EntityScan` ed `@EnableJpaRepositories`: le autoconfigurazioni di REST e GraphQL non li dichiarano più.

**Restano in `common-identity-rest-jpa` e `common-identity-graphql-jpa`:**

- controller REST e resolver GraphQL;
- component che implementano i `CrudComponent` di `common-rest` e `common-graphql`: chiamano il dominio e mappano i model nei DTO e nelle pagine del protocollo (`Page` per REST, `OutputPage` per GraphQL);
- gestione degli errori del protocollo (`GraphQlExceptionResolver`, handler REST), configurazione web e sicurezza (`AppConf`, `WebMvcConfiguration`, `LoggingMdcFilter`);
- la propria autoconfigurazione, che importa quella di `common-identity-jpa`.

**Codici d'errore:** i codici `error.adms.*` di graphql-jpa diventano `error.identity.*`. È un cambio di contratto, accettabile ora perché graphql-jpa non ha consumatori e non è mai stata rilasciata.

## Conseguenze

- Ogni regola di dominio e la sincronizzazione con Keycloak si correggono e si testano in un solo posto; i test dei component di protocollo si riducono al mapping.
- Un modulo in più da versionare e pubblicare, sempre insieme agli altri (stessa versione del parent).
- Le prove di integrazione su PostgreSQL e Keycloak reali (E7) si scrivono una volta, su `common-identity-jpa`.
- Il lavoro si fa nell'epica E13 (#88), milestone 1.3.0, a piccoli passi, con la build verde a ogni task: prima persistenza, poi service, poi sincronizzazione, poi codici d'errore e documentazione.

## Milestone

E13 è nella 1.3.0: graphql-jpa esce alla prima release già con la struttura finale, senza un cambio di contratto nella 1.4.0.
