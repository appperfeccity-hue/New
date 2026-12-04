package com.perfeccity.wallcraft.product.internal.parameters;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.io.InputStream;

@Configuration(proxyBeanMethods = false)
class ParameterRegistryConfiguration {

    @Bean
    ParameterRegistry parameterRegistry(@Value("${wallcraft.cpd.location}") Resource location, ObjectMapper mapper)
            throws IOException {
        try (InputStream in = location.getInputStream()) {
            return ParameterRegistry.load(in, mapper);
        }
    }
}
