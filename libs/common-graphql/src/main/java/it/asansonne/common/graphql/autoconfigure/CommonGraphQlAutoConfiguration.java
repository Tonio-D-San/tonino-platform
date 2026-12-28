package it.asansonne.common.graphql.autoconfigure;

import graphql.scalars.ExtendedScalars;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;

/**
 * Wires the scalars declared by the common schema ({@code graphql/common/common-schema.graphql}),
 * so that every application using the library can build its schema. It is also included in
 * {@code @GraphQlTest} slices.
 */
@AutoConfiguration
@ConditionalOnClass(RuntimeWiringConfigurer.class)
public class CommonGraphQlAutoConfiguration {

  @Bean
  public RuntimeWiringConfigurer commonScalarsRuntimeWiringConfigurer() {
    return wiringBuilder -> wiringBuilder.scalar(ExtendedScalars.GraphQLLong);
  }
}
