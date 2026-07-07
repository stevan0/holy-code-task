package org.stevan.holycodetask;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.stevan.holycodetask.dao.ReleaseDao;
import org.stevan.holycodetask.dto.ReleaseRequest;
import org.stevan.holycodetask.model.Release;
import org.stevan.holycodetask.model.Status;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Full-stack integration tests for the releases API.
 *
 * <p>Unlike {@code ReleaseControllerTest} (a mocked web-layer slice), these tests
 * boot the entire application on a random port and drive it over real HTTP with a
 * {@link TestRestTemplate}. Requests flow through the controller, service and
 * repository into a genuine PostgreSQL database started by Testcontainers, whose
 * schema is created by the Liquibase migrations on startup.
 *
 * <p>Requires a running Docker daemon.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class ReleaseApiIntegrationTest {

    /**
     * A single PostgreSQL container is shared by all tests in this class. The
     * matching version to production (16) keeps the SQL behaviour realistic.
     * {@link ServiceConnection} hands the container's JDBC url/credentials to
     * Spring Boot, overriding the defaults in application.properties.
     */
    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private ReleaseDao dao;

    @BeforeEach
    void cleanDatabase() {
        dao.deleteAll();
    }

    private ReleaseRequest sampleRequest() {
        return new ReleaseRequest(
                "Spring 1.0", "First public release", Status.IN_DEVELOPMENT, LocalDate.of(2026, 7, 1));
    }

    // POST /api/releases

    @Test
    void createPersistsReleaseAndPopulatesDatabaseFields() {
        ResponseEntity<Release> response =
                rest.postForEntity("/api/releases", sampleRequest(), Release.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getHeaders().getLocation()).isNotNull();

        Release created = response.getBody();
        assertThat(created).isNotNull();
        assertThat(created.id()).isNotNull();
        assertThat(created.name()).isEqualTo("Spring 1.0");
        assertThat(created.status()).isEqualTo(Status.IN_DEVELOPMENT);
        assertThat(created.createdAt()).isNotNull();
        assertThat(created.lastUpdatedAt()).isNotNull();

        assertThat(response.getHeaders().getLocation().getPath())
                .isEqualTo("/api/releases/" + created.id());
    }

    @Test
    void createReturns400WhenNameIsBlank() {
        ReleaseRequest invalid = new ReleaseRequest("", "some description", Status.CREATED, null);

        ResponseEntity<String> response =
                rest.postForEntity("/api/releases", invalid, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(dao.count()).isZero();
    }

    @Test
    void createReturns400AndReportsEveryViolationWhenNameAndDescriptionAreInvalid() {
        ReleaseRequest invalid = new ReleaseRequest("spring", "too short", Status.CREATED, null);

        ResponseEntity<String> response =
                rest.postForEntity("/api/releases", invalid, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody())
                .contains("Release name must start with a capital letter")
                .contains("Release name must end with a number")
                .contains("Release description must be at least 15 characters when provided");
        assertThat(dao.count()).isZero();
    }

    @Test
    void createReturns400WhenNameDoesNotEndWithNumber() {
        ReleaseRequest invalid = new ReleaseRequest("Spring", "First public release", Status.CREATED, null);

        ResponseEntity<String> response =
                rest.postForEntity("/api/releases", invalid, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).contains("Release name must end with a number");
        assertThat(dao.count()).isZero();
    }

    @Test
    void createAcceptsNullDescription() {
        ReleaseRequest valid = new ReleaseRequest("Release 1", null, Status.CREATED, null);

        ResponseEntity<Release> response =
                rest.postForEntity("/api/releases", valid, Release.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().description()).isNull();
    }

    @Test
    void createReturns400WhenStatusIsMissing() {
        ReleaseRequest invalid = new ReleaseRequest(
                "Release 1", "First public release", null, LocalDate.of(2026, 7, 1));

        ResponseEntity<String> response =
                rest.postForEntity("/api/releases", invalid, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).contains("Release status must be one of");
        assertThat(dao.count()).isZero();
    }

    @Test
    void createReturns400AndReportsNameAndStatusViolationsTogether() {
        ReleaseRequest invalid = new ReleaseRequest("spring", "First public release", null, null);

        ResponseEntity<String> response =
                rest.postForEntity("/api/releases", invalid, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody())
                .contains("Release name must start with a capital letter")
                .contains("Release name must end with a number")
                .contains("Release status must be one of");
        assertThat(dao.count()).isZero();
    }

    @Test
    void createReturns400WithAllowedValuesWhenStatusIsInvalid() {
        org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String json = "{\"name\":\"Release 1\",\"description\":\"First public release\","
                + "\"status\":\"BANANA\",\"releaseDate\":\"2026-07-01\"}";

        ResponseEntity<String> response = rest.exchange(
                "/api/releases",
                org.springframework.http.HttpMethod.POST,
                new org.springframework.http.HttpEntity<>(json, headers),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).contains("Release status must be one of");
        assertThat(dao.count()).isZero();
    }

    // GET /api/releases/{id}

    @Test
    void getByIdReturnsPreviouslyCreatedRelease() {
        Long id = createSample().id();

        ResponseEntity<Release> response =
                rest.getForEntity("/api/releases/{id}", Release.class, id);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().id()).isEqualTo(id);
        assertThat(response.getBody().name()).isEqualTo("Spring 1.0");
    }

    @Test
    void getByIdReturns404WhenMissing() {
        ResponseEntity<String> response =
                rest.getForEntity("/api/releases/{id}", String.class, 9999);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    // GET /api/releases (list + filters)

    @Test
    void listReturnsAllReleasesOrderedById() {
        create("Alpha 1", Status.CREATED);
        create("Beta 2", Status.ON_PROD);

        ResponseEntity<Release[]> response =
                rest.getForEntity("/api/releases", Release[].class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(2);
        assertThat(response.getBody()[0].name()).isEqualTo("Alpha 1");
        assertThat(response.getBody()[1].name()).isEqualTo("Beta 2");
    }

    @Test
    void listFiltersByStatus() {
        create("Alpha 1", Status.CREATED);
        create("Beta 2", Status.ON_PROD);

        ResponseEntity<Release[]> response =
                rest.getForEntity("/api/releases?status={status}", Release[].class, Status.ON_PROD.name());

        assertThat(response.getBody()).hasSize(1);
        assertThat(response.getBody()[0].name()).isEqualTo("Beta 2");
    }

    @Test
    void listFiltersByCaseInsensitiveNameFragment() {
        create("Spring Boot 3", Status.CREATED);
        create("Hibernate 6", Status.CREATED);

        ResponseEntity<Release[]> response =
                rest.getForEntity("/api/releases?name={name}", Release[].class, "SPRING");

        assertThat(response.getBody()).hasSize(1);
        assertThat(response.getBody()[0].name()).isEqualTo("Spring Boot 3");
    }

    // PUT /api/releases/{id}

    @Test
    void updateChangesFieldsAndRefreshesTimestamps() {
        Release original = createSample();

        ReleaseRequest update = new ReleaseRequest(
                "Spring 1.1", "Updated release notes", Status.ON_STAGING, LocalDate.of(2026, 8, 1));
        ResponseEntity<Release> response = rest.exchange(
                "/api/releases/{id}",
                org.springframework.http.HttpMethod.PUT,
                new org.springframework.http.HttpEntity<>(update),
                Release.class,
                original.id());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        Release updated = response.getBody();
        assertThat(updated).isNotNull();
        assertThat(updated.name()).isEqualTo("Spring 1.1");
        assertThat(updated.status()).isEqualTo(Status.ON_STAGING);
        assertThat(updated.createdAt()).isEqualTo(original.createdAt());
        assertThat(updated.lastUpdatedAt()).isAfterOrEqualTo(original.lastUpdatedAt());
    }

    @Test
    void updateReturns400WhenNameIsInvalid() {
        Long id = createSample().id();

        ReleaseRequest invalid = new ReleaseRequest(
                "lowercase name", "Updated release notes", Status.ON_STAGING, LocalDate.of(2026, 8, 1));
        ResponseEntity<String> response = rest.exchange(
                "/api/releases/{id}",
                org.springframework.http.HttpMethod.PUT,
                new org.springframework.http.HttpEntity<>(invalid),
                String.class,
                id);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody())
                .contains("Release name must start with a capital letter")
                .contains("Release name must end with a number");
    }

    @Test
    void updateReturns404WhenMissing() {
        ResponseEntity<String> response = rest.exchange(
                "/api/releases/{id}",
                org.springframework.http.HttpMethod.PUT,
                new org.springframework.http.HttpEntity<>(sampleRequest()),
                String.class,
                9999);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).contains("Release with id 9999 not found!");
    }

    @Test
    void updateReturns404WhenMissingEvenWithInvalidBody() {
        ReleaseRequest invalid = new ReleaseRequest("spring", "too short", null, null);

        ResponseEntity<String> response = rest.exchange(
                "/api/releases/{id}",
                org.springframework.http.HttpMethod.PUT,
                new org.springframework.http.HttpEntity<>(invalid),
                String.class,
                9999);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).contains("Release with id 9999 not found!");
    }

    // DELETE /api/releases/{id}

    @Test
    void deleteRemovesRelease() {
        Long id = createSample().id();

        ResponseEntity<Void> response = rest.exchange(
                "/api/releases/{id}",
                org.springframework.http.HttpMethod.DELETE,
                null,
                Void.class,
                id);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(dao.existsById(id)).isFalse();
    }

    @Test
    void deleteReturns404WhenMissing() {
        ResponseEntity<String> response = rest.exchange(
                "/api/releases/{id}",
                org.springframework.http.HttpMethod.DELETE,
                null,
                String.class,
                9999);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    // OpenAPI docs

    @Test
    void openApiDocsAreServed() {
        ResponseEntity<String> response = rest.getForEntity("/v3/api-docs", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("Release Management API");
    }

    // Utility helpers

    private Release createSample() {
        return rest.postForEntity("/api/releases", sampleRequest(), Release.class).getBody();
    }

    private void create(String name, Status status) {
        ReleaseRequest request = new ReleaseRequest(name, "Sample description", status, LocalDate.of(2026, 7, 1));
        rest.postForEntity("/api/releases", request, Release.class);
    }
}
