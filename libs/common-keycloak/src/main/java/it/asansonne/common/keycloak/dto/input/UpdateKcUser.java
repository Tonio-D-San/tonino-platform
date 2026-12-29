package it.asansonne.common.keycloak.dto.input;

import it.asansonne.common.core.dto.Dto;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Builder;

/**
 * Dati anagrafici da modificare su un utente Keycloak: i campi {@code null} restano invariati.
 * {@code name} e {@code surname} diventano {@code firstName} e {@code lastName}.
 *
 * @param role deprecato: Keycloak non modifica ruoli o gruppi con l'aggiornamento dei dati
 *             dell'utente, quindi il campo viene ignorato. Il ruolo si cambia con l'appartenenza
 *             ai gruppi.
 */
// Il record dichiara il campo deprecato: l'avviso deve arrivare solo a chi lo usa.
@SuppressWarnings("removal")
@Builder
public record UpdateKcUser(
    @Size(max = 255, message = "name troppo lungo")
    String name,

    @Size(max = 255, message = "surname troppo lungo")
    String surname,

    @Email(message = "email non valida")
    String email,

    @Deprecated(since = "1.4.0", forRemoval = true)
    UserRole role
) implements Dto {
}
