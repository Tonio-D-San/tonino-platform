package it.asansonne.common.graphql.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;

import graphql.GraphQL;
import graphql.schema.idl.RuntimeWiring;
import graphql.schema.idl.SchemaGenerator;
import graphql.schema.idl.SchemaParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

/**
 * The common schema declares {@code scalar Long}: {@link CommonGraphQlAutoConfiguration} must
 * wire it so that a service schema importing the common one can be built and serve 64-bit
 * timestamps.
 */
class CommonSchemaTest {

  @Test
  void commonSchemaBuildsWithTheLongScalarAndKeeps64BitValues() throws IOException {
    var registry = new SchemaParser().parse(schema("graphql/common/common-schema.graphql"));
    registry.merge(new SchemaParser().parse("""
        type Item implements BaseOutput {
          uuid: ID!
          createdAt: Long
          updatedAt: Long
          isActive: Boolean
        }
        type Query { item: Item }
        """));
    var wiring = RuntimeWiring.newRuntimeWiring();
    new CommonGraphQlAutoConfiguration().commonScalarsRuntimeWiringConfigurer().configure(wiring);
    wiring.type("Query", type -> type.dataFetcher("item", env -> Map.of(
        "uuid", "1", "createdAt", 4_102_444_800_000L, "isActive", true)));
    wiring.type("BaseOutput", type -> type.typeResolver(env ->
        env.getSchema().getObjectType("Item")));
    wiring.type("Page", type -> type.typeResolver(env -> null));

    var graphQl = GraphQL.newGraphQL(
        new SchemaGenerator().makeExecutableSchema(registry, wiring.build())).build();
    var result = graphQl.execute("{ item { createdAt isActive } }");

    assertThat(result.getErrors()).isEmpty();
    Map<String, Map<String, Object>> data = result.getData();
    assertThat(data.get("item")).containsEntry("createdAt", 4_102_444_800_000L);
  }

  private String schema(String path) throws IOException {
    return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
  }
}
