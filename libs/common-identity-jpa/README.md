# common-identity-jpa

Dominio comune di utenti e gruppi: persistenza JPA (PostgreSQL), service, sincronizzazione con Keycloak e codici d'errore. Lo usano `common-identity-rest-jpa` e `common-identity-graphql-jpa`, che aggiungono solo il protocollo (REST o GraphQL).

Un servizio non dipende direttamente da questo modulo: sceglie la libreria del protocollo, che lo porta con sé.

## Attivazione

`CommonIdentityJpaAutoConfiguration` (registrata in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`) registra entità e repository (`@EntityScan`, `@EnableJpaRepositories`) e fa la scansione dei componenti del modulo. Le librerie di protocollo non dichiarano entità né repository.

## Contenuto

| Package | Contenuto |
| --- | --- |
| `model` | `UserModel` (tabella `users`) e `GroupModel` (tabella `groups`) |
| `repository` | `UserRepository`, `GroupRepository` |
| `repository.specification` | `UserSpecifications`, `GroupSpecifications`: ricerche con filtri opzionali (Criteria API) |
| `service` | `UserService`, `GroupService`: letture e scritture sul database |
| `component` | `UserManager`, `GroupManager`: create, update e delete sincronizzati con Keycloak |
| `enums` | `ErrorMessage`: codici d'errore `error.identity.*` |

Lo script `src/main/resources/sql/identity_dump.sql` crea lo schema del database.

## Sincronizzazione con Keycloak

- **Create**: prima su Keycloak, che assegna l'uuid, poi nel database con flush. Se il database fallisce, l'utente o il gruppo appena creato viene rimosso da Keycloak; se anche la rimozione fallisce, l'errore è allegato (`addSuppressed`) a quello originale, che viene rilanciato.
- **Update e delete**: prima il database, poi Keycloak, in una transazione. Se Keycloak fallisce, la modifica sul database va in rollback. L'utente cambia su Keycloak solo se cambia l'email; il gruppo solo se cambia la descrizione.
- Un gruppo con utenti non si cancella (`error.identity.group.not.empty`).
- La cancellazione su Keycloak di un elemento che non esiste più conta come riuscita.

## Codici d'errore

| Codice | Quando |
| --- | --- |
| `error.identity.user.not.found` / `group.not.found` | utente o gruppo inesistente; l'argomento è il valore cercato |
| `error.identity.email.duplicate` | email già usata |
| `error.identity.user.phone.required` | telefono mancante |
| `error.identity.group.role.duplicate` | ruolo del gruppo già usato |
| `error.identity.user.data.integrity` / `group.data.integrity` | altro errore di integrità del database |
| `error.identity.group.not.empty` | cancellazione di un gruppo con utenti |
| `error.identity.keycloak.delete.user` / `delete.group` | Keycloak non conferma la cancellazione |
