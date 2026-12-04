package com.perfeccity.wallcraft;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.modulith.Modulithic;

/**
 * Perfeccity WallCraft OS — one integrated Contract-Driven Modular Monolith.
 *
 * <p>Three business authorities (product, design, project), two shared capability modules
 * (bomcalculation, tps) and two technical modules (security, infrastructure). Module boundaries
 * are declared in each module's {@code package-info.java} and verified by Spring Modulith.
 */
@Modulithic(systemName = "Perfeccity WallCraft OS")
@SpringBootApplication
@ConfigurationPropertiesScan
public class WallcraftApplication {

    public static void main(String[] args) {
        SpringApplication.run(WallcraftApplication.class, args);
    }
}
