# common-identity-graphql-jpa

Gestione di utenti e gruppi via GraphQL, con persistenza JPA (PostgreSQL) e sincronizzazione su Keycloak.

## Attivazione

Basta la dipendenza: `CommonIdentityGraphQlJpaAutoConfiguration` (registrata in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`) attiva componenti, entità e repository di utenti e gruppi, resolver GraphQL compresi. Il servizio non deve fare la scansione dei package della libreria.

## API dei gruppi

La libreria espone già schema e resolver (`GroupGraphQlController`), che delegano a `GroupComponent`.

| Operazione | Tipo | Note |
| --- | --- | --- |
| `groupByUuid(uuid)` | query | `NOT_FOUND` se non esiste |
| `groupByRole(role)` | query | `NOT_FOUND` se non esiste |
| `groups(filter, page, size, direction)` | query | ricerca paginata, ordinata per `updatedAt` (default 0, 20, `ASC`) |
| `groupsByIsActive(isActive, page, size, direction)` | query | come sopra |
| `createGroup(input)` | mutation | crea su Keycloak, poi nel database |
| `updateGroup(uuid, input)` | mutation | aggiorna database e descrizione su Keycloak |
| `deleteGroup(uuid, delete)` | mutation | solo con `delete: true` e solo se il gruppo non ha utenti |

## API degli utenti

Resolver in `UserGraphQlController`, che delega a `UserComponent`.

| Operazione | Tipo | Note |
| --- | --- | --- |
| `userByUuid(uuid)` | query | `NOT_FOUND` se non esiste |
| `userByEmail(email)` | query | `NOT_FOUND` se non esiste |
| `users(filter, page, size, direction)` | query | ricerca paginata, stessi default dei gruppi; `role` filtra sul gruppo dell'utente |
| `usersByIsActive(isActive, page, size, direction)` | query | come sopra |
| `createUser(input)` | mutation | crea su Keycloak nel gruppo del ruolo, poi nel database; `BAD_REQUEST` se l'email esiste già |
| `updateUser(uuid, input)` | mutation | aggiorna email e telefono; l'email cambiata anche su Keycloak |
| `deleteUser(uuid, delete)` | mutation | solo con `delete: true`; database, poi Keycloak |

Lo schema è in `src/main/resources/graphql/` (`identity-schema.graphql`, `identity-query.graphql`).

## Configurazione richiesta al servizio

Gli schemi stanno in più jar (`common-graphql` e questa libreria) e usano l'estensione `.graphql`. I default di Spring Boot non li trovano, quindi il servizio deve configurare:

```properties
spring.graphql.schema.locations=classpath*:graphql/**/
spring.graphql.schema.file-extensions=.graphql
```

## Sicurezza

I resolver ricevono il `Principal` da Spring Security. Una richiesta senza utente autenticato risponde con `UNAUTHORIZED` (`error.common.auth.authentication.failed`); un accesso negato (`AccessDeniedException`) con `FORBIDDEN` (`error.common.forbidden.access`). Anche la `ForbiddenException` applicativa risponde con `FORBIDDEN`, con il suo codice d'errore. L'autenticazione (resource server JWT su Keycloak) la configura il servizio.

## Errori

`GraphQlExceptionResolver` traduce le eccezioni applicative in errori GraphQL: il codice d'errore (es. `error.identity.group.not.found`) è il `message`, e le `extensions` contengono anche argomenti e tipo dell'eccezione. Le eccezioni non previste rispondono con `INTERNAL_ERROR` e il codice generico `error.common.uncaught`, senza dettagli: il dettaglio resta nel log. Anche gli errori di Keycloak (`KeycloakCallException`) arrivano senza argomenti, cioè senza URL né risposta di Keycloak, e le `IllegalArgumentException` rispondono con `BAD_REQUEST` e il codice generico `error.common.bad.request`.
