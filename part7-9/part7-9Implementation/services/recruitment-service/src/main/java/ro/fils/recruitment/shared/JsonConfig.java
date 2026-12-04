package ro.fils.recruitment.shared;

import com.fasterxml.jackson.databind.cfg.*;
import com.fasterxml.jackson.databind.type.LogicalType;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.*;

@Configuration
public class JsonConfig {

  @Bean
  Jackson2ObjectMapperBuilderCustomizer strictStrings() {
    return builder ->
      builder.postConfigurer(mapper -> {
        for (var shape : new CoercionInputShape[] {
          CoercionInputShape.Integer,
          CoercionInputShape.Float,
          CoercionInputShape.Boolean,
        })
          mapper
            .coercionConfigFor(LogicalType.Textual)
            .setCoercion(shape, CoercionAction.Fail);
      });
  }
}
