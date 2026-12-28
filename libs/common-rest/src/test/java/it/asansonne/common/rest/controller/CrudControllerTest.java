package it.asansonne.common.rest.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.asansonne.common.core.dto.Create;
import it.asansonne.common.core.dto.Dto;
import it.asansonne.common.core.dto.Filter;
import it.asansonne.common.core.dto.Update;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The generic REST controllers declare routes, statuses and bindings: a controller that only
 * implements {@link CrudController} gets them all.
 */
class CrudControllerTest {
  private static final UUID UUID_1 = UUID.fromString("00000000-0000-0000-0000-000000000001");

  private final SampleController controller = new SampleController();
  private final MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).build();

  @Test
  void findByUuidAnswersOk() throws Exception {
    mvc.perform(get("/samples/{uuid}", UUID_1))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("found " + UUID_1));
  }

  @Test
  void findAllBindsTheFilterAndUsesThePagingDefaults() throws Exception {
    mvc.perform(get("/samples").param("name", "ada"))
        .andExpect(status().isOk());

    assertThat(controller.calls).containsExactly("findAll name=ada page=0 size=20 direction=ASC");
  }

  @Test
  void findByIsActiveAcceptsExplicitPaging() throws Exception {
    mvc.perform(get("/samples/active")
            .param("isActive", "true")
            .param("page", "2")
            .param("size", "5")
            .param("direction", "DESC"))
        .andExpect(status().isOk());

    assertThat(controller.calls)
        .containsExactly("findByIsActive active=true page=2 size=5 direction=DESC");
  }

  @Test
  void createAnswersCreated() throws Exception {
    mvc.perform(post("/samples/create")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"ada\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.name").value("created ada"));
  }

  @Test
  void updateAnswersOk() throws Exception {
    mvc.perform(patch("/samples/{uuid}", UUID_1)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"grace\"}"))
        .andExpect(status().isOk());

    assertThat(controller.calls).containsExactly("update " + UUID_1 + " name=grace");
  }

  @Test
  void deleteAnswersNoContent() throws Exception {
    mvc.perform(delete("/samples/{uuid}", UUID_1))
        .andExpect(status().isNoContent());

    assertThat(controller.calls).containsExactly("delete " + UUID_1);
  }

  record SampleCreate(String name) implements Create {
  }

  record SampleUpdate(String name) implements Update {
  }

  record SampleFilter(String name) implements Filter {
  }

  record SampleResponse(String name) implements Dto {
  }

  @RestController
  @RequestMapping("/samples")
  static class SampleController
      implements CrudController<SampleCreate, SampleUpdate, SampleFilter, SampleResponse> {

    private final List<String> calls = new ArrayList<>();

    @Override
    public SampleResponse findByUuid(Principal principal, UUID uuid) {
      return new SampleResponse("found " + uuid);
    }

    @Override
    public Page<SampleResponse> findByIsActive(Principal principal, Boolean isActive,
                                               Integer page, Integer size, String direction) {
      calls.add("findByIsActive active=" + isActive + " page=" + page + " size=" + size
          + " direction=" + direction);
      return Page.empty(PageRequest.of(page, size));
    }

    @Override
    public Page<SampleResponse> findAll(Principal principal, SampleFilter filter, Integer page,
                                        Integer size, String direction) {
      calls.add("findAll name=" + filter.name() + " page=" + page + " size=" + size
          + " direction=" + direction);
      return Page.empty(PageRequest.of(page, size));
    }

    @Override
    public SampleResponse create(Principal principal, SampleCreate request) {
      return new SampleResponse("created " + request.name());
    }

    @Override
    public void updateByUuid(Principal principal, UUID uuid, SampleUpdate request) {
      calls.add("update " + uuid + " name=" + request.name());
    }

    @Override
    public void deleteByUuid(Principal principal, UUID uuid) {
      calls.add("delete " + uuid);
    }
  }
}
