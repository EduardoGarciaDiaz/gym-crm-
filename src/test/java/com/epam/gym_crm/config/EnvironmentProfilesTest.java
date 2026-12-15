package com.epam.gym_crm.config;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;

import java.io.IOException;
import java.util.List;
import java.util.Properties;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Comprueba la configuración por entorno leyendo los archivos de propiedades, sin levantar Spring ni la base de datos. */
class EnvironmentProfilesTest {

    private static final List<String> PROFILES = List.of("local", "dev", "stg", "prod");

    private static Properties load(String file) throws IOException {
        return PropertiesLoaderUtils.loadProperties(new ClassPathResource(file));
    }

    @Test
    void everyEnvironmentHasItsOwnPropertiesFileWithDatabaseSettings() throws IOException {
        for (String profile : PROFILES) {
            Properties p = load("application-" + profile + ".properties");

            assertThat(p.getProperty("spring.datasource.url")).as(profile + " url").isNotBlank();
            assertThat(p.getProperty("spring.datasource.username")).as(profile + " username").isNotBlank();
            assertThat(p.getProperty("spring.datasource.password")).as(profile + " password").isNotBlank();
        }
    }

    @Test
    void databaseUrlsAreDifferentPerEnvironment() throws IOException {
        List<String> urls = PROFILES.stream().map(profile -> {
            try {
                return load("application-" + profile + ".properties").getProperty("spring.datasource.url");
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }).collect(Collectors.toList());

        assertThat(urls).doesNotHaveDuplicates();
    }

    @Test
    void passwordsAreNeverWrittenInTheFiles() throws IOException {
        for (String profile : PROFILES) {
            assertThat(load("application-" + profile + ".properties").getProperty("spring.datasource.password"))
                    .as(profile).isEqualTo("${DB_PASSWORD}");
        }
    }

    @Test
    void productionHasNoDefaultsAndDoesNotChangeTheSchema() throws IOException {
        Properties prod = load("application-prod.properties");

        assertThat(prod.getProperty("spring.datasource.url")).isEqualTo("${DB_URL}");
        assertThat(prod.getProperty("spring.datasource.username")).isEqualTo("${DB_USERNAME}");
        assertThat(prod.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
        assertThat(prod.getProperty("spring.jpa.show-sql")).isEqualTo("false");
        assertThat(prod.getProperty("springdoc.swagger-ui.enabled")).isEqualTo("false");
        assertThat(prod.getProperty("management.endpoint.health.show-details")).isEqualTo("never");
    }

    @Test
    void localDefaultsToTheDeveloperMachine() throws IOException {
        Properties common = load("application.properties");
        Properties local = load("application-local.properties");

        assertThat(common.getProperty("spring.profiles.default")).isEqualTo("local");
        assertThat(local.getProperty("spring.datasource.url")).contains("localhost");
        assertThat(local.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("update");
    }

    @Test
    void commonFileExposesPrometheusAndHealth() throws IOException {
        Properties common = load("application.properties");

        assertThat(common.getProperty("management.endpoints.web.exposure.include"))
                .contains("health").contains("prometheus");
    }

    @Test
    void jwtSecretsHaveNoDefaultOutsideLocalAndDev() throws IOException {
        assertThat(load("application-stg.properties").getProperty("app.security.jwt.secret")).isEqualTo("${JWT_SECRET}");
        assertThat(load("application-prod.properties").getProperty("app.security.jwt.secret")).isEqualTo("${JWT_SECRET}");
        assertThat(load("application-local.properties").getProperty("app.security.jwt.secret")).startsWith("${JWT_SECRET:");
        assertThat(load("application-dev.properties").getProperty("app.security.jwt.secret")).startsWith("${JWT_SECRET:");
    }

    @Test
    void corsOriginsComeFromTheEnvironmentInStagingAndProduction() throws IOException {
        assertThat(load("application-stg.properties").getProperty("app.security.cors.allowed-origins"))
                .isEqualTo("${CORS_ALLOWED_ORIGINS}");
        assertThat(load("application-prod.properties").getProperty("app.security.cors.allowed-origins"))
                .isEqualTo("${CORS_ALLOWED_ORIGINS}");
        assertThat(load("application.properties").getProperty("app.security.cors.allowed-origins")).isEmpty();
    }

    @Test
    void bruteForceAndTokenSettingsMatchTheAssignment() throws IOException {
        Properties common = load("application.properties");

        assertThat(common.getProperty("app.security.brute-force.max-attempts")).isEqualTo("3");
        assertThat(common.getProperty("app.security.brute-force.lock-minutes")).isEqualTo("5");
        assertThat(common.getProperty("app.security.jwt.ttl-minutes")).isEqualTo("30");
    }
}
