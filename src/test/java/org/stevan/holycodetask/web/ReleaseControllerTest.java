package org.stevan.holycodetask.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.stevan.holycodetask.dto.ReleaseRequest;
import org.stevan.holycodetask.model.Release;
import org.stevan.holycodetask.model.Status;
import org.stevan.holycodetask.service.ReleaseNotFoundException;
import org.stevan.holycodetask.service.ReleaseService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReleaseController.class)
class ReleaseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ReleaseService service;

    /** Convenience factory for a fully-populated release. */
    private Release sampleRelease(Long id) {
        return new Release(
                id,
                "Spring 1.0",
                "First public release",
                Status.IN_DEVELOPMENT,
                LocalDate.of(2026, 7, 1),
                LocalDateTime.of(2026, 6, 1, 10, 0),
                LocalDateTime.of(2026, 6, 15, 12, 0)
        );
    }

    // GET /api/releases

    @Test
    void listReturnsAllReleases() throws Exception {
        given(service.list(null, null)).willReturn(List.of(sampleRelease(1L), sampleRelease(2L)));

        mockMvc.perform(get("/api/releases"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].status").value("IN_DEVELOPMENT"));
    }

    @Test
    void listAppliesStatusAndNameFilters() throws Exception {
        given(service.list(Status.ON_PROD, "spring")).willReturn(List.of(sampleRelease(3L)));

        mockMvc.perform(get("/api/releases").param("status", "ON_PROD").param("name", "spring"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        verify(service).list(Status.ON_PROD, "spring");
    }

    // GET /api/releases/{id}

    @Test
    void getByIdReturnsRelease() throws Exception {
        given(service.getById(1L)).willReturn(sampleRelease(1L));

        mockMvc.perform(get("/api/releases/{id}", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Spring 1.0"));
    }

    @Test
    void getByIdReturns404WhenMissing() throws Exception {
        given(service.getById(99L)).willThrow(new ReleaseNotFoundException(99L));

        mockMvc.perform(get("/api/releases/{id}", 99))
                .andExpect(status().isNotFound());
    }

    // POST /api/releases

    @Test
    void createReturns201WithLocationHeader() throws Exception {
        ReleaseRequest request = new ReleaseRequest(
                "Spring 1.0", "First public release", Status.CREATED, LocalDate.of(2026, 7, 1));
        given(service.create(any(ReleaseRequest.class))).willReturn(sampleRelease(1L));

        mockMvc.perform(post("/api/releases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/releases/1"))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createReturns400WhenNameIsBlank() throws Exception {
        ReleaseRequest invalid = new ReleaseRequest("", "desc", Status.CREATED, null);

        mockMvc.perform(post("/api/releases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createReturns400WithAllowedValuesWhenStatusIsInvalid() throws Exception {
        String json = """
                {"name":"Release 1","description":"First public release","status":"BANANA","releaseDate":"2026-07-01"}
                """;

        mockMvc.perform(post("/api/releases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("Release status must be one of")));
    }

    // PUT /api/releases/{id}

    @Test
    void updateReturnsUpdatedRelease() throws Exception {
        ReleaseRequest request = new ReleaseRequest(
                "Spring 1.1", "Updated", Status.ON_STAGING, LocalDate.of(2026, 8, 1));
        given(service.update(eq(1L), any(ReleaseRequest.class))).willReturn(sampleRelease(1L));

        mockMvc.perform(put("/api/releases/{id}", 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(service).update(eq(1L), any(ReleaseRequest.class));
    }

    // DELETE /api/releases/{id}

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/releases/{id}", 1))
                .andExpect(status().isNoContent());

        verify(service).delete(1L);
    }

    @Test
    void deleteReturns404WhenMissing() throws Exception {
        doThrow(new ReleaseNotFoundException(99L)).when(service).delete(99L);

        mockMvc.perform(delete("/api/releases/{id}", 99))
                .andExpect(status().isNotFound());
    }
}
