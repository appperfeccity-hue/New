package com.perfeccity.wallcraft.product.internal.parameters;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.perfeccity.wallcraft.product.api.ProductQueryApi.ParameterDefinition;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Central Canonical Parameter Dictionary registry (CPD-07). Holds definitions only; parameter values are
 * persisted by each parameter's {@code persistenceOwner} in its own schema (CPD-04, §13.2).
 *
 * <p>A definition missing a mandatory property is rejected at load (CPD-08, AC-22).
 */
public final class ParameterRegistry {

    static final Set<String> PARAMETER_TYPES = Set.of("input", "derived", "control");
    static final Set<String> OWNERS = Set.of("product", "design", "project");

    private final String version;
    private final Map<String, ParameterDefinition> definitions;

    private ParameterRegistry(String version, Map<String, ParameterDefinition> definitions) {
        this.version = version;
        this.definitions = Collections.unmodifiableMap(definitions);
    }

    public static ParameterRegistry load(InputStream json, ObjectMapper mapper) {
        try {
            JsonNode root = mapper.readTree(json);
            String version = root.path("version").asText("unknown");
            Map<String, ParameterDefinition> defs = new LinkedHashMap<>();
            List<String> errors = new ArrayList<>();
            JsonNode params = root.path("parameters");
            if (!params.isArray()) {
                throw new InvalidParameterDefinitionException(List.of("'parameters' array is missing"));
            }
            for (JsonNode p : params) {
                String code = text(p, "code");
                String where = code == null ? "parameter #" + (defs.size() + errors.size() + 1) : code;
                if (code == null) {
                    errors.add(where + ": missing 'code'");
                    continue;
                }
                String type = text(p, "parameterType");
                if (type == null || !PARAMETER_TYPES.contains(type)) {
                    errors.add(where + ": 'parameterType' must be one of " + PARAMETER_TYPES);
                }
                if (!p.hasNonNull("required") || !p.get("required").isBoolean()) {
                    errors.add(where + ": 'required' (boolean) is mandatory");
                }
                if (!p.hasNonNull("nullable") || !p.get("nullable").isBoolean()) {
                    errors.add(where + ": 'nullable' (boolean) is mandatory and independent of 'required'");
                }
                String owner = text(p, "persistenceOwner");
                if (owner == null || !OWNERS.contains(owner)) {
                    errors.add(where + ": 'persistenceOwner' is mandatory and must be one of " + OWNERS);
                }
                if (defs.containsKey(code)) {
                    errors.add(where + ": duplicate parameter code");
                }
                if (errors.isEmpty()) {
                    defs.put(code, new ParameterDefinition(code, text(p, "label"), type, text(p, "dataType"),
                            text(p, "unit"), p.get("required").asBoolean(), p.get("nullable").asBoolean(), owner,
                            text(p, "scope")));
                }
            }
            if (!errors.isEmpty()) {
                throw new InvalidParameterDefinitionException(errors);
            }
            return new ParameterRegistry(version, defs);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode v = node.get(field);
        return v == null || v.isNull() ? null : v.asText();
    }

    public String version() {
        return version;
    }

    public List<ParameterDefinition> all() {
        return List.copyOf(definitions.values());
    }

    public Optional<ParameterDefinition> find(String code) {
        return Optional.ofNullable(definitions.get(code));
    }

    public List<ParameterDefinition> ownedBy(String owner, String scope) {
        return definitions.values().stream()
                .filter(d -> d.persistenceOwner().equals(owner) && (scope == null || scope.equals(d.scope())))
                .toList();
    }

    public static final class InvalidParameterDefinitionException extends IllegalStateException {
        private final List<String> errors;

        public InvalidParameterDefinitionException(List<String> errors) {
            super("Invalid CPD parameter definitions: " + errors);
            this.errors = List.copyOf(errors);
        }

        public List<String> errors() {
            return errors;
        }
    }
}
