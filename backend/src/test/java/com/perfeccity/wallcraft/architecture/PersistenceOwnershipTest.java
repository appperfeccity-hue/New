package com.perfeccity.wallcraft.architecture;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/** DR-02, DR-36, DR-37, L3 §10.1: every migration touches only its owning module's schema. */
class PersistenceOwnershipTest {

    private static final Map<String, String> OWNER = Map.of(
            "V1__", "security", "V2__", "product", "V3__", "design", "V4__", "project", "V5__", "tps", "V6__", "tps",
            "V7__", "design", "V8__", "product", "V100__", "product", "V101__", "product");
    private static final Pattern SCHEMA_REF = Pattern.compile("\\b(security|product|design|project|tps|bomcalculation|infrastructure)\\.[a-z_]+");

    @Test
    void migrationsTouchOnlyTheirOwnSchema() throws Exception {
        Resource[] files = new PathMatchingResourcePatternResolver()
                .getResources("classpath*:db/{migration,sampledata}/*.sql");
        assertThat(files).hasSizeGreaterThanOrEqualTo(7);
        for (Resource f : files) {
            String name = f.getFilename();
            String owner = OWNER.entrySet().stream().filter(e -> name.startsWith(e.getKey())).map(Map.Entry::getValue)
                    .findFirst().orElseThrow(() -> new AssertionError("Migration without a declared owner: " + name));
            String sql = new String(f.getContentAsByteArray(), StandardCharsets.UTF_8).replaceAll("--[^\\n]*", "");
            Set<String> schemas = new TreeSet<>();
            Matcher m = SCHEMA_REF.matcher(sql);
            while (m.find()) {
                schemas.add(m.group(1));
            }
            assertThat(schemas).as(name).containsOnly(owner);
        }
    }

    @Test
    void bomCalculationAndInfrastructureOwnNoSchema() throws Exception {
        for (Resource f : new PathMatchingResourcePatternResolver().getResources("classpath*:db/**/*.sql")) {
            String sql = new String(f.getContentAsByteArray(), StandardCharsets.UTF_8).toLowerCase();
            assertThat(sql).doesNotContain("schema if not exists bomcalculation", "schema bomcalculation",
                    "schema infrastructure");
        }
    }
}
