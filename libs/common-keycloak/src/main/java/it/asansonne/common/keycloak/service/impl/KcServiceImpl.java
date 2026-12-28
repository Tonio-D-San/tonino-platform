package it.asansonne.common.keycloak.service.impl;

import static it.asansonne.common.core.enums.ErrorMessage.URL_NOT_FOUND;
import static it.asansonne.common.keycloak.enums.ErrorMessage.KEYCLOAK_CALL_ERROR;
import static it.asansonne.common.keycloak.enums.KcUserPayloadKey.EMAIL;
import static it.asansonne.common.keycloak.utils.RestCall.buildPayload;

import it.asansonne.common.core.exception.custom.NotFoundException;
import it.asansonne.common.keycloak.config.KeycloakClientProperties;
import it.asansonne.common.keycloak.dto.input.CreateKcGroup;
import it.asansonne.common.keycloak.dto.input.CreateKcUser;
import it.asansonne.common.keycloak.dto.input.UpdateKcGroup;
import it.asansonne.common.keycloak.dto.input.UpdateKcUser;
import it.asansonne.common.keycloak.dto.output.KcGroup;
import it.asansonne.common.keycloak.dto.output.KcUser;
import it.asansonne.common.keycloak.exception.KeycloakCallException;
import it.asansonne.common.keycloak.service.KcService;
import it.asansonne.common.keycloak.utils.AdminRestHeadersProvider;
import it.asansonne.common.rest.exception.handler.RestErrorHandler;
import it.asansonne.common.rest.executor.RestClientExecutor;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * The type Keycloak service.
 */
@Slf4j
@Service
public class KcServiceImpl implements KcService {

  private final KeycloakClientProperties properties;
  public static final String KEYCLOAK = "KEYCLOAK";
  private final AdminRestHeadersProvider headersProvider;
  @Qualifier("keycloakRestErrorHandler")
  private final RestErrorHandler errorHandler;
  private final RestClientExecutor restClient;

  public KcServiceImpl(
      KeycloakClientProperties properties,
      AdminRestHeadersProvider headersProvider,
      @Qualifier("keycloakRestErrorHandler") RestErrorHandler errorHandler,
      RestClientExecutor restClient
  ) {
    this.properties = properties;
    this.headersProvider = headersProvider;
    this.errorHandler = errorHandler;
    this.restClient = restClient;
  }

  @Override
  public KcUser findUserByUuid(UUID uuid) {
    ResponseEntity<KcUser> response = restClient.exchange(
        KEYCLOAK,
        userUrl(uuid),
        HttpMethod.GET,
        new HttpEntity<>(headersProvider.build()),
        KcUser.class, errorHandler
    );
    if (response.getStatusCode() == HttpStatus.OK) {
      return response.getBody();
    }
    throw new KeycloakCallException(KEYCLOAK_CALL_ERROR.getCode(), properties.usersUrl(), response.getBody());
  }

  @Override
  public KcGroup findGroupByUuid(UUID uuid) {
    String url = groupUrl(uuid);
    ResponseEntity<KcGroup> response = restClient.exchange(
        KEYCLOAK,
        url,
        HttpMethod.GET,
        new HttpEntity<>(headersProvider.build()),
        KcGroup.class, errorHandler
    );
    if (response.getStatusCode() == HttpStatus.OK) {
      return response.getBody();
    }
    throw new KeycloakCallException(KEYCLOAK_CALL_ERROR.getCode(), url, response.getBody());
  }

  @Override
  public KcUser findByEmail(String email) {
    ResponseEntity<KcUser[]> response = restClient.exchange(
        KEYCLOAK,
        UriComponentsBuilder.fromUriString(properties.usersUrl())
            .queryParam(EMAIL.getKey(), email)
            .queryParam("exact", true)
            .toUriString(),
        HttpMethod.GET,
        new HttpEntity<>(headersProvider.build()),
        KcUser[].class, errorHandler
    );
    if (response.getStatusCode() == HttpStatus.OK) {
      KcUser[] users = response.getBody();
      if (users != null && users.length > 0) {
        return users[0];
      }
      throw new NotFoundException(URL_NOT_FOUND.getCode(), email);
    }
    throw new KeycloakCallException(KEYCLOAK_CALL_ERROR.getCode(), properties.usersUrl(), response.getBody());
  }

  @Override
  public Page<KcUser> findAll(Pageable pageable) {
    ResponseEntity<KcUser[]> response = restClient.exchange(
        KEYCLOAK,
        UriComponentsBuilder.fromUriString(properties.usersUrl())
            .queryParam("first", pageable.getOffset())
            .queryParam("max", pageable.getPageSize())
            .toUriString(),
        HttpMethod.GET,
        new HttpEntity<>(headersProvider.build()),
        KcUser[].class, errorHandler
    );
    if (response.getStatusCode() == HttpStatus.NO_CONTENT || response.getBody() == null) {
      log.info("Nessun utente trovato su Keycloak");
      return Page.empty(pageable);
    }
    return new PageImpl<>(
        Arrays.asList(response.getBody()),
        pageable,
        countUsers()
    );
  }

  @Override
  public List<KcGroup> findAllGroups() {
    ResponseEntity<KcGroup[]> response = restClient.exchange(
        KEYCLOAK,
        UriComponentsBuilder.fromUriString(properties.adminUrl())
            .pathSegment("groups")
            .queryParam("briefRepresentation", false)
            .toUriString(),
        HttpMethod.GET,
        new HttpEntity<>(headersProvider.build()),
        KcGroup[].class, errorHandler
    );
    if (response.getStatusCode() == HttpStatus.NO_CONTENT || response.getBody() == null) {
      log.info("Nessun gruppo trovato su Keycloak");
      return List.of();
    }
    List<KcGroup> groups = Arrays.asList(response.getBody());
    log.info("Trovati {} gruppi su Keycloak", groups.size());
    return groups;
  }

  @Override
  public KcUser createKcUser(CreateKcUser request) {
    String url = UriComponentsBuilder.fromUriString(properties.usersUrl()).toUriString();
    ResponseEntity<Void> response = restClient.exchange(
        KEYCLOAK,
        url,
        HttpMethod.POST,
        new HttpEntity<>(buildPayload(request), headersProvider.build()),
        Void.class, errorHandler
    );
    if (response.getStatusCode() == HttpStatus.CREATED) {
      log.info("Utente creato con successo su keycloak");
      return this.findUserByUuid(extractUuidFromLocation(response.getHeaders().getLocation(), url));
    }
    throw new KeycloakCallException(KEYCLOAK_CALL_ERROR.getCode(), properties.usersUrl(), response.getBody());
  }

  @Override
  public KcGroup createKcGroup(CreateKcGroup request) {
    String url = request.parentId() == null
        ? properties.groupsUrl()
        : UriComponentsBuilder.fromUriString(properties.groupsUrl())
        .pathSegment(request.parentId().toString(), "children").toUriString();
    ResponseEntity<Void> response = restClient.exchange(
        KEYCLOAK,
        url,
        HttpMethod.POST,
        new HttpEntity<>(buildPayload(request), headersProvider.build()),
        Void.class, errorHandler
    );
    if (response.getStatusCode() == HttpStatus.CREATED) {
      log.info("Gruppo creato con successo su keycloak");
      return this.findGroupByUuid(extractUuidFromLocation(response.getHeaders().getLocation(), url));
    }
    throw new KeycloakCallException(KEYCLOAK_CALL_ERROR.getCode(), url, response.getBody());
  }

  @Override
  public KcUser updateKcUser(UUID uuid, UpdateKcUser request) {
    ResponseEntity<Void> response = restClient.exchange(
        KEYCLOAK,
        userUrl(uuid),
        HttpMethod.PUT,
        new HttpEntity<>(buildPayload(request), headersProvider.build()),
        Void.class, errorHandler
    );
    if (response.getStatusCode() == HttpStatus.NO_CONTENT) {
      log.info("Utente aggiornato con successo su keycloak");
      return this.findUserByUuid(uuid);
    }
    throw new KeycloakCallException(KEYCLOAK_CALL_ERROR.getCode(), properties.usersUrl(), response.getBody());
  }

  @Override
  public KcGroup updateKcGroup(UUID uuid, UpdateKcGroup request) {
    String url = groupUrl(uuid);
    KcGroup existing = findGroupByUuid(uuid);
    ResponseEntity<Void> response = restClient.exchange(
        KEYCLOAK,
        url,
        HttpMethod.PUT,
        new HttpEntity<>(buildPayload(existing, request), headersProvider.build()),
        Void.class, errorHandler
    );
    if (response.getStatusCode() == HttpStatus.NO_CONTENT) {
      log.info("Gruppo aggiornato con successo su keycloak");
      return findGroupByUuid(uuid);
    }
    throw new KeycloakCallException(KEYCLOAK_CALL_ERROR.getCode(), url, response.getBody());
  }

  @Override
  public Boolean deleteKcUser(UUID uuid) {
    ResponseEntity<Void> response = restClient.exchange(
        KEYCLOAK,
        userUrl(uuid),
        HttpMethod.DELETE,
        new HttpEntity<>(headersProvider.build()),
        Void.class, errorHandler
    );
    if (response.getStatusCode() == HttpStatus.NO_CONTENT) {
      log.info("Utente eliminato con successo su keycloak");
      return true;
    }
    throw new KeycloakCallException(KEYCLOAK_CALL_ERROR.getCode(), properties.usersUrl(), response.getBody());
  }

  @Override
  public Boolean deleteKcGroup(UUID uuid) {
    String url = groupUrl(uuid);
    ResponseEntity<Void> response;
    try {
      response = restClient.exchange(
          KEYCLOAK,
          url,
          HttpMethod.DELETE,
          new HttpEntity<>(headersProvider.build()),
          Void.class, errorHandler
      );
    } catch (KeycloakCallException e) {
      if (e.getStatus() == HttpStatus.NOT_FOUND) {
        log.warn("Gruppo {} già assente su keycloak: cancellazione considerata riuscita", uuid);
        return true;
      }
      throw e;
    }
    if (response.getStatusCode() == HttpStatus.NO_CONTENT) {
      log.info("Gruppo eliminato con successo su keycloak");
      return true;
    }
    throw new KeycloakCallException(KEYCLOAK_CALL_ERROR.getCode(), url, response.getBody());
  }

  @Override
  public Boolean disableKcUser(UUID uuid, Boolean isEnabled) {
    ResponseEntity<Void> response = restClient.exchange(
        KEYCLOAK,
        userUrl(uuid),
        HttpMethod.PUT,
        new HttpEntity<>(buildPayload(isEnabled), headersProvider.build()),
        Void.class, errorHandler
    );
    if (response.getStatusCode() == HttpStatus.NO_CONTENT) {
      log.info("Stato utente aggiornato con successo su keycloak");
      return true;
    }
    throw new KeycloakCallException(KEYCLOAK_CALL_ERROR.getCode(), properties.usersUrl(), response.getBody());
  }

  @Override
  public void addUserToGroup(UUID userUuid, UUID groupUuid) {
    ResponseEntity<Void> response = restClient.exchange(
        KEYCLOAK,
        UriComponentsBuilder.fromUriString(properties.usersUrl())
            .pathSegment(userUuid.toString(), "groups", groupUuid.toString()).build()
            .toUriString(),
        HttpMethod.PUT,
        new HttpEntity<>(headersProvider.build()),
        Void.class, errorHandler
    );
    if (response.getStatusCode() == HttpStatus.NO_CONTENT) {
      log.info("Utente aggiunto al gruppo con successo su keycloak");
      return;
    }
    throw new KeycloakCallException(KEYCLOAK_CALL_ERROR.getCode(), properties.usersUrl(), response.getBody());
  }

  private long countUsers() {
    ResponseEntity<Integer> response = restClient.exchange(
        KEYCLOAK,
        UriComponentsBuilder.fromUriString(properties.usersUrl()).pathSegment("count").build().toUriString(),
        HttpMethod.GET,
        new HttpEntity<>(headersProvider.build()),
        Integer.class, errorHandler
    );
    return response.getBody() != null ? response.getBody() : 0L;
  }

  private String groupUrl(UUID uuid) {
    return UriComponentsBuilder.fromUriString(properties.groupsUrl())
        .pathSegment(uuid.toString())
        .build()
        .toUriString();
  }

  private String userUrl(UUID uuid) {
    return UriComponentsBuilder.fromUriString(properties.usersUrl())
        .pathSegment(uuid.toString())
        .build()
        .toUriString();
  }

  private UUID extractUuidFromLocation(URI location, String url) {
    if (location == null || location.getPath() == null || location.getPath().isBlank()) {
      throw new KeycloakCallException(
          KEYCLOAK_CALL_ERROR.getCode(),
          url,
          "Missing Location header"
      );
    }
    String path = location.getPath();
    return UUID.fromString(path.substring(path.lastIndexOf('/') + 1));
  }
}
