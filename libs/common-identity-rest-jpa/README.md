# common-identity-rest-jpa

Gestione di utenti e gruppi per servizi REST. Il dominio (persistenza, service, sincronizzazione con Keycloak, codici d'errore) viene da `common-identity-jpa`; questa libreria aggiunge i component che implementano i `CrudComponent` di `common-rest` e il mapping verso i DTO e le `Page` di Spring.

## Attivazione

Basta la dipendenza: `CommonIdentityRestJpaAutoConfiguration` attiva i componenti della libreria, e `CommonIdentityJpaAutoConfiguration` (da `common-identity-jpa`) entità e repository.

## Cosa offre al servizio

- `UserComponent` e `GroupComponent`: letture (anche `me`, ricerca per nome, cognome, email), ricerca paginata con filtri, create, update e delete. Le modifiche passano da `UserManager` e `GroupManager`.
- `AppConf`: abilita Spring Security (`@EnableWebSecurity`, `@EnableMethodSecurity`).
- `LoggingMdcFilter`: mette nel MDC dei log `serviceName`, `requestPath` e `correlationId` (header `x-correlation-id`, generato se manca).

I controller REST non sono nella libreria: li scrive il servizio (es. `identity-service`), implementando le interfacce di `common-rest` e delegando ai component.

## Errori

I codici del dominio sono `error.identity.*` (elenco nel README di `common-identity-jpa`); li traduce in risposte HTTP `ApiExceptionHandler` di `common-rest`.
