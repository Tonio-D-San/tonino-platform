package it.asansonne.common.keycloak.dto.input;

/**
 * Mai usata: il ruolo di un utente su Keycloak è l'appartenenza ai gruppi.
 *
 * @deprecated da rimuovere insieme a {@link UpdateKcUser#role()}.
 */
@Deprecated(since = "1.4.0", forRemoval = true)
public interface UserRole {
}
